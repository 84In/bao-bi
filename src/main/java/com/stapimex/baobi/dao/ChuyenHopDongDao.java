package com.stapimex.baobi.dao;

import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.dao.NhapVatTuHopDongDao.ContractOption;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO xử lý nghiệp vụ Chuyển Hợp đồng (từ 1 HĐ nguồn rải ra 1 hoặc nhiều HĐ đích):
 * - Loại 1 (CHUYEN_NHAP_DU): HĐ đã sản xuất, nhập về dư vật tư -> chỉ chuyển số lượng Nhập dư thừa sang HĐ đích.
 * - Loại 2 (CHUYEN_NHAP_XUAT): HĐ nghỉ sử dụng vật tư đó -> chuyển đúng số lượng Nhập và Xuất người dùng nhập sang HĐ đích.
 */
public class ChuyenHopDongDao extends AbstractDao {

    public enum TransferType {
        CHUYEN_NHAP_DU("Chuyển NHẬP dư thừa (HĐ nguồn đã sản xuất)"),
        CHUYEN_NHAP_XUAT("Chuyển NHẬP & XUẤT (HĐ nguồn nghỉ sử dụng VT)");

        private final String label;

        TransferType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public record SourceMaterialOption(
            long idVatTu,
            String maVatTu,
            String tenVatTu,
            String dvt,
            BigDecimal dinhMuc,
            BigDecimal slLanhHd,
            BigDecimal tonRaKiem,
            BigDecimal tongNhap,
            int tongXuat
    ) {
        /**
         * Vật tư dư = Tổng Nhập - Số lượng lãnh theo HĐ (không âm).
         */
        public BigDecimal nhapDu() {
            BigDecimal nhap = tongNhap != null ? tongNhap : BigDecimal.ZERO;
            BigDecimal lanh = slLanhHd != null ? slLanhHd : BigDecimal.ZERO;
            BigDecimal du = nhap.subtract(lanh);
            return du.compareTo(BigDecimal.ZERO) > 0 ? du : BigDecimal.ZERO;
        }
    }

    public record TargetContractCandidate(
            long idDonHang,
            String hopDong,
            String tenHang,
            String size,
            String quiCach,
            String hieuBaoBi,
            String khachHang,
            BigDecimal tlsx,
            String trangThai,
            boolean sameMaterial,
            BigDecimal slLanhHd,
            BigDecimal daNhap,
            int daXuat
    ) {
        public String displayLabel() {
            StringBuilder sb = new StringBuilder(safe(hopDong));
            if (!safe(hieuBaoBi).isEmpty()) sb.append(" [").append(hieuBaoBi.trim()).append("]");
            if (!safe(tenHang).isEmpty()) sb.append(" | ").append(tenHang.trim());
            if (!safe(size).isEmpty()) sb.append(" | ").append(size.trim());
            if (!safe(quiCach).isEmpty()) sb.append(" | ").append(quiCach.trim());
            if (!safe(khachHang).isEmpty()) sb.append(" — ").append(khachHang.trim());
            return sb.toString();
        }

        public BigDecimal conThieu() {
            BigDecimal lanh = slLanhHd != null ? slLanhHd : BigDecimal.ZERO;
            BigDecimal nhap = daNhap != null ? daNhap : BigDecimal.ZERO;
            BigDecimal thieu = lanh.subtract(nhap);
            return thieu.compareTo(BigDecimal.ZERO) > 0 ? thieu : BigDecimal.ZERO;
        }
    }

    public record TransferTargetRequest(
            TargetContractCandidate target,
            BigDecimal slNhapChuyen,
            int slXuatChuyen,
            String ghiChu
    ) {}

    public record TransferSummary(
            int targetCount,
            BigDecimal totalNhapMoved,
            int totalXuatMoved,
            int historyRowsInserted
    ) {}

    public record TransferHistoryRow(
            long idChuyen,
            Timestamp thoiGianChuyen,
            String soPhieu,
            String hopDongNguon,
            String tenHangNguon,
            String sizeNguon,
            String hopDongDich,
            String tenHangDich,
            String sizeDich,
            String maVatTu,
            BigDecimal soLuongChuyen,
            String nguoiThucHien,
            String ghiChu
    ) {}

    private static final class SourceNhapSlot {
        final long idGiaoDich;
        final String soPhieu;
        final String size;
        final Date ngayNhan;
        final String nguoiNhan;
        final String khoXuat;
        final String khoNhan;
        BigDecimal availNhan;
        BigDecimal availXuat;

        SourceNhapSlot(long idGiaoDich, String soPhieu, String size, Date ngayNhan,
                       String nguoiNhan, String khoXuat, String khoNhan,
                       BigDecimal availNhan, BigDecimal availXuat) {
            this.idGiaoDich = idGiaoDich;
            this.soPhieu = soPhieu;
            this.size = size;
            this.ngayNhan = ngayNhan;
            this.nguoiNhan = nguoiNhan;
            this.khoXuat = khoXuat;
            this.khoNhan = khoNhan;
            this.availNhan = availNhan != null ? availNhan : BigDecimal.ZERO;
            this.availXuat = availXuat != null ? availXuat : BigDecimal.ZERO;
        }
    }

    private static final class SourceXuatSlot {
        final long idCapPhat;
        final Date ngayDoiChieu;
        final String caLamViec;
        final String nguoiNhap;
        final String ngayHaccp;
        final String truyXuat;
        final String nguonSheet;
        int availThung;

        SourceXuatSlot(long idCapPhat, Date ngayDoiChieu, String caLamViec, String nguoiNhap,
                       String ngayHaccp, String truyXuat, String nguonSheet, int availThung) {
            this.idCapPhat = idCapPhat;
            this.ngayDoiChieu = ngayDoiChieu;
            this.caLamViec = caLamViec;
            this.nguoiNhap = nguoiNhap;
            this.ngayHaccp = ngayHaccp;
            this.truyXuat = truyXuat;
            this.nguonSheet = nguonSheet;
            this.availThung = availThung;
        }
    }

    /**
     * Tải danh sách vật tư của HĐ nguồn kèm số liệu Nhập / Xuất / Lãnh HĐ hiện tại.
     * Tính SL lãnh theo HĐ đồng bộ với công thức bảng Theo dõi (TLSX * Định mức, quy đổi bọc PE nếu ĐVT = kg).
     */
    public List<SourceMaterialOption> findSourceMaterials(long idDonHang) {
        Map<String, BigDecimal> peMap = new TheoDoiBaoBiFullDao().findQuyDoiBocPeMap();
        String sql = """
                SELECT
                    vt.id_vat_tu,
                    vt.ma_vat_tu,
                    vt.ten_vat_tu,
                    vt.dvt,
                    COALESCE(o.tlsx, 0) AS tlsx,
                    COALESCE(pb.so_luong_theo_dinh_muc, 1.0000) AS dinh_muc,
                    COALESCE(pb.so_luong_lanh_theo_hd, 0) AS sl_lanh_hd,
                    COALESCE(pb.ton_ra_kiem, 0) AS ton_ra_kiem,
                    COALESCE(tn.tong_nhap, 0) AS tong_nhap,
                    COALESCE(xp.tong_xuat, 0) AS tong_xuat
                FROM (
                    SELECT id_don_hang, id_vat_tu FROM phan_bo_vat_tu_chi_tiet WHERE id_don_hang = ?
                    UNION
                    SELECT id_don_hang, id_vat_tu FROM nhat_ky_chuyen_kho_bao_bi WHERE id_don_hang = ?
                    UNION
                    SELECT id_don_hang, id_vat_tu FROM nhat_ky_cap_phat_bb WHERE id_don_hang = ? AND id_vat_tu IS NOT NULL
                ) u
                JOIN don_hang_hop_dong o ON o.id_don_hang = u.id_don_hang
                JOIN danh_muc_vat_tu vt ON vt.id_vat_tu = u.id_vat_tu
                LEFT JOIN phan_bo_vat_tu_chi_tiet pb
                  ON pb.id_don_hang = u.id_don_hang AND pb.id_vat_tu = u.id_vat_tu
                LEFT JOIN (
                    SELECT id_vat_tu, SUM(so_luong_thuc_nhan) AS tong_nhap
                    FROM nhat_ky_chuyen_kho_bao_bi
                    WHERE id_don_hang = ?
                    GROUP BY id_vat_tu
                ) tn ON tn.id_vat_tu = u.id_vat_tu
                LEFT JOIN (
                    SELECT id_vat_tu, SUM(so_luong_thung) AS tong_xuat
                    FROM nhat_ky_cap_phat_bb
                    WHERE id_don_hang = ?
                    GROUP BY id_vat_tu
                ) xp ON xp.id_vat_tu = u.id_vat_tu
                ORDER BY (COALESCE(tn.tong_nhap, 0) + COALESCE(xp.tong_xuat, 0)) DESC, vt.ma_vat_tu ASC
                """;
        return queryList(sql, rs -> {
            String maVt = rs.getString("ma_vat_tu");
            String dvt = rs.getString("dvt");
            BigDecimal tlsx = rs.getBigDecimal("tlsx");
            BigDecimal dinhMuc = rs.getBigDecimal("dinh_muc");
            BigDecimal pbLanh = rs.getBigDecimal("sl_lanh_hd");
            BigDecimal slLanh = computeSlLanhHd(tlsx, dinhMuc, pbLanh, maVt, dvt, peMap);
            return new SourceMaterialOption(
                    rs.getLong("id_vat_tu"),
                    maVt,
                    rs.getString("ten_vat_tu"),
                    dvt,
                    dinhMuc,
                    slLanh,
                    rs.getBigDecimal("ton_ra_kiem"),
                    rs.getBigDecimal("tong_nhap"),
                    rs.getInt("tong_xuat")
            );
        }, idDonHang, idDonHang, idDonHang, idDonHang, idDonHang);
    }

    private static BigDecimal computeSlLanhHd(
            BigDecimal tlsx,
            BigDecimal dinhMuc,
            BigDecimal pbLanh,
            String maVt,
            String dvt,
            Map<String, BigDecimal> peMap
    ) {
        if (tlsx == null || tlsx.compareTo(BigDecimal.ZERO) <= 0) {
            return pbLanh != null ? pbLanh.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal dm = (dinhMuc != null && dinhMuc.compareTo(BigDecimal.ZERO) > 0) ? dinhMuc : BigDecimal.ONE;
        BigDecimal raw = tlsx.multiply(dm);
        if ("kg".equalsIgnoreCase(safe(dvt)) && peMap != null) {
            BigDecimal heSo = peMap.get(safe(maVt).toUpperCase(java.util.Locale.ROOT));
            if (heSo != null && heSo.compareTo(BigDecimal.ZERO) > 0) {
                return raw.divide(heSo, 2, RoundingMode.HALF_UP);
            }
        }
        return raw.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Tải danh sách hợp đồng đích có thể nhận chuyển cho cùng mã vật tư `idVatTu`
     * (loại trừ chính HĐ nguồn theo cả id_don_hang và mã hop_dong).
     * Nếu onlySameMaterial = true: chỉ lấy các HĐ đang cùng sử dụng `idVatTu`.
     * Nếu onlySameMaterial = false: lấy tất cả HĐ khác (ưu tiên HĐ cùng sử dụng lên đầu).
     */
    public List<TargetContractCandidate> findTargetCandidates(
            long sourceIdDonHang,
            long idVatTu,
            boolean onlySameMaterial
    ) {
        return findTargetCandidates(sourceIdDonHang, null, idVatTu, onlySameMaterial);
    }

    public List<TargetContractCandidate> findTargetCandidates(
            long sourceIdDonHang,
            String sourceHopDong,
            long idVatTu,
            boolean onlySameMaterial
    ) {
        String joinType = onlySameMaterial ? "JOIN" : "LEFT JOIN";
        String cleanSourceHd = safe(sourceHopDong);
        boolean filterByHopDong = !cleanSourceHd.isEmpty();

        StringBuilder sql = new StringBuilder()
                .append("SELECT ")
                .append(" o.id_don_hang, o.hop_dong, o.ten_hang, o.size, o.qui_cach, o.hieu_bao_bi,")
                .append(" o.khach_hang, COALESCE(o.tlsx, 0) AS tlsx, o.trang_thai,")
                .append(" (pb.id_phan_bo IS NOT NULL) AS same_material,")
                .append(" COALESCE(pb.so_luong_lanh_theo_hd, 0) AS sl_lanh_hd,")
                .append(" COALESCE(tn.da_nhap, 0) AS da_nhap,")
                .append(" COALESCE(xp.da_xuat, 0) AS da_xuat ")
                .append("FROM don_hang_hop_dong o ")
                .append(joinType).append(" phan_bo_vat_tu_chi_tiet pb")
                .append("  ON pb.id_don_hang = o.id_don_hang AND pb.id_vat_tu = ? ")
                .append("LEFT JOIN (")
                .append("  SELECT id_don_hang, SUM(so_luong_thuc_nhan) AS da_nhap")
                .append("  FROM nhat_ky_chuyen_kho_bao_bi")
                .append("  WHERE id_vat_tu = ?")
                .append("  GROUP BY id_don_hang")
                .append(") tn ON tn.id_don_hang = o.id_don_hang ")
                .append("LEFT JOIN (")
                .append("  SELECT id_don_hang, SUM(so_luong_thung) AS da_xuat")
                .append("  FROM nhat_ky_cap_phat_bb")
                .append("  WHERE id_vat_tu = ?")
                .append("  GROUP BY id_don_hang")
                .append(") xp ON xp.id_don_hang = o.id_don_hang ")
                .append("WHERE o.id_don_hang <> ? ");

        if (filterByHopDong) {
            sql.append("AND UPPER(TRIM(COALESCE(o.hop_dong, ''))) <> UPPER(TRIM(?)) ");
        } else {
            sql.append("AND (TRIM(COALESCE(o.hop_dong, '')) = '' OR UPPER(TRIM(o.hop_dong)) <> COALESCE((")
               .append("SELECT NULLIF(UPPER(TRIM(s.hop_dong)), '') FROM don_hang_hop_dong s WHERE s.id_don_hang = ?")
               .append("), '')) ");
        }

        sql.append("ORDER BY")
           .append(" (pb.id_phan_bo IS NOT NULL) DESC,")
           .append(" CASE WHEN o.trang_thai = 'dang_xu_ly' THEN 0 WHEN o.trang_thai = 'tam_ngung' THEN 1 ELSE 2 END,")
           .append(" o.id_don_hang DESC");

        Object extraParam = filterByHopDong ? cleanSourceHd : sourceIdDonHang;
        return queryList(sql.toString(), rs -> new TargetContractCandidate(
                rs.getLong("id_don_hang"),
                rs.getString("hop_dong"),
                rs.getString("ten_hang"),
                rs.getString("size"),
                rs.getString("qui_cach"),
                rs.getString("hieu_bao_bi"),
                rs.getString("khach_hang"),
                rs.getBigDecimal("tlsx"),
                rs.getString("trang_thai"),
                rs.getBoolean("same_material"),
                rs.getBigDecimal("sl_lanh_hd"),
                rs.getBigDecimal("da_nhap"),
                rs.getInt("da_xuat")
        ), idVatTu, idVatTu, idVatTu, sourceIdDonHang, extraParam);
    }

    /**
     * Tải lịch sử chuyển hợp đồng mới nhất từ lich_su_chuyen_hop_dong_bb.
     */
    public List<TransferHistoryRow> findRecentHistory(int limit) {
        int safeLimit = limit > 0 ? limit : 100;
        String sql = """
                SELECT id_chuyen, thoi_gian_chuyen, so_phieu,
                       hop_dong_nguon, ten_hang_nguon, size_nguon,
                       hop_dong_dich, ten_hang_dich, size_dich,
                       ma_vat_tu, so_luong_chuyen, nguoi_thuc_hien, ghi_chu
                FROM lich_su_chuyen_hop_dong_bb
                ORDER BY id_chuyen DESC
                LIMIT ?
                """;
        return queryList(sql, rs -> new TransferHistoryRow(
                rs.getLong("id_chuyen"),
                rs.getTimestamp("thoi_gian_chuyen"),
                rs.getString("so_phieu"),
                rs.getString("hop_dong_nguon"),
                rs.getString("ten_hang_nguon"),
                rs.getString("size_nguon"),
                rs.getString("hop_dong_dich"),
                rs.getString("ten_hang_dich"),
                rs.getString("size_dich"),
                rs.getString("ma_vat_tu"),
                rs.getBigDecimal("so_luong_chuyen"),
                rs.getString("nguoi_thuc_hien"),
                rs.getString("ghi_chu")
        ), safeLimit);
    }

    /**
     * Thực hiện chuyển vật tư từ 1 HĐ nguồn sang 1 hoặc nhiều HĐ đích trong 1 transaction duy nhất:
     * - Khóa FOR UPDATE trên các dòng Nhập / Xuất của HĐ nguồn để đảm bảo không vượt tồn khi nhiều người thao tác.
     * - Rải đúng số lượng người dùng nhập cho từng HĐ đích (1, 2, 3... N hợp đồng).
     * - Ghi lịch sử vào lich_su_chuyen_hop_dong_bb và audit_logs.
     */
    public TransferSummary executeTransfer(
            ContractOption sourceContract,
            SourceMaterialOption sourceMat,
            TransferType transferType,
            List<TransferTargetRequest> targets,
            String actor
    ) {
        if (sourceContract == null || sourceContract.idDonHang() <= 0) {
            throw new IllegalArgumentException("Chưa chọn hợp đồng nguồn.");
        }
        if (sourceMat == null || sourceMat.idVatTu() <= 0) {
            throw new IllegalArgumentException("Chưa chọn vật tư cần chuyển.");
        }
        if (targets == null || targets.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng thêm ít nhất 1 hợp đồng đích nhận chuyển.");
        }

        BigDecimal totalReqNhap = BigDecimal.ZERO;
        int totalReqXuat = 0;
        for (TransferTargetRequest req : targets) {
            if (req.target() == null || req.target().idDonHang() <= 0) {
                throw new IllegalArgumentException("Có dòng hợp đồng đích không hợp lệ.");
            }
            boolean sameId = req.target().idDonHang() == sourceContract.idDonHang();
            String srcHd = safe(sourceContract.hopDong());
            boolean sameHd = !srcHd.isEmpty() && srcHd.equalsIgnoreCase(safe(req.target().hopDong()));
            if (sameId || sameHd) {
                throw new IllegalArgumentException("Hợp đồng đích không được trùng với hợp đồng nguồn.");
            }
            BigDecimal nhap = req.slNhapChuyen() != null ? req.slNhapChuyen() : BigDecimal.ZERO;
            int xuat = (transferType == TransferType.CHUYEN_NHAP_XUAT) ? Math.max(0, req.slXuatChuyen()) : 0;
            if (nhap.compareTo(BigDecimal.ZERO) < 0 || xuat < 0) {
                throw new IllegalArgumentException("Số lượng chuyển không được nhỏ hơn 0.");
            }
            if (nhap.compareTo(BigDecimal.ZERO) == 0 && xuat == 0) {
                throw new IllegalArgumentException("HĐ đích " + safe(req.target().hopDong()) + " phải có số lượng chuyển lớn hơn 0.");
            }
            totalReqNhap = totalReqNhap.add(nhap);
            totalReqXuat += xuat;
        }

        if (totalReqNhap.compareTo(BigDecimal.ZERO) <= 0 && totalReqXuat <= 0) {
            throw new IllegalArgumentException("Tổng số lượng chuyển phải lớn hơn 0.");
        }

        final BigDecimal finalTotalNhap = totalReqNhap;
        final int finalTotalXuat = totalReqXuat;
        final String safeActor = (actor == null || actor.isBlank()) ? "system" : actor.trim();
        final Date today = Date.valueOf(LocalDate.now());

        return executeInTransaction(conn -> {
            // 1. Khóa và kiểm tra tồn Nhập của HĐ nguồn
            List<SourceNhapSlot> nhapSlots = new ArrayList<>();
            BigDecimal availNhapTotal = BigDecimal.ZERO;
            if (finalTotalNhap.compareTo(BigDecimal.ZERO) > 0) {
                nhapSlots = lockSourceNhapSlots(conn, sourceContract.idDonHang(), sourceMat.idVatTu());
                for (SourceNhapSlot s : nhapSlots) {
                    availNhapTotal = availNhapTotal.add(s.availNhan);
                }
                if (availNhapTotal.compareTo(finalTotalNhap) < 0) {
                    throw new IllegalStateException(
                            "Số lượng Nhập khả dụng trên HĐ nguồn hiện chỉ còn " + availNhapTotal.stripTrailingZeros().toPlainString()
                                    + ", không đủ để chuyển " + finalTotalNhap.stripTrailingZeros().toPlainString() + ".");
                }
            }

            // 2. Khóa và kiểm tra tồn Xuất của HĐ nguồn (nếu Loại 2)
            List<SourceXuatSlot> xuatSlots = new ArrayList<>();
            int availXuatTotal = 0;
            if (transferType == TransferType.CHUYEN_NHAP_XUAT && finalTotalXuat > 0) {
                xuatSlots = lockSourceXuatSlots(conn, sourceContract.idDonHang(), sourceMat.idVatTu());
                for (SourceXuatSlot s : xuatSlots) {
                    availXuatTotal += s.availThung;
                }
                if (availXuatTotal < finalTotalXuat) {
                    throw new IllegalStateException(
                            "Số lượng Xuất khả dụng trên HĐ nguồn hiện chỉ còn " + availXuatTotal
                                    + ", không đủ để chuyển " + finalTotalXuat + ".");
                }
            }

            int historyInserted = 0;
            int nhapIdx = 0;
            int xuatIdx = 0;
            Map<Long, BigDecimal> deductedNhapBySlot = new HashMap<>();
            Map<Long, BigDecimal> deductedXuatColBySlot = new HashMap<>();

            // 3. Phân bổ cho từng HĐ đích
            for (TransferTargetRequest req : targets) {
                TargetContractCandidate dst = req.target();
                BigDecimal reqNhap = req.slNhapChuyen() != null ? req.slNhapChuyen() : BigDecimal.ZERO;
                int reqXuat = (transferType == TransferType.CHUYEN_NHAP_XUAT) ? Math.max(0, req.slXuatChuyen()) : 0;
                String userNote = safe(req.ghiChu());

                // Đảm bảo HĐ đích có dòng phân bổ vật tư nếu chưa có (để hiện lên bảng Theo dõi Full ngay)
                ensureTargetPhanBoExists(conn, dst, sourceMat);

                // 3a. Chuyển NHẬP (nhat_ky_chuyen_kho_bao_bi) + ghi lịch sử lich_su_chuyen_hop_dong_bb
                BigDecimal remNhap = reqNhap;
                while (remNhap.compareTo(BigDecimal.ZERO) > 0 && nhapIdx < nhapSlots.size()) {
                    SourceNhapSlot slot = nhapSlots.get(nhapIdx);
                    if (slot.availNhan.compareTo(BigDecimal.ZERO) <= 0) {
                        nhapIdx++;
                        continue;
                    }
                    BigDecimal take = remNhap.min(slot.availNhan);
                    BigDecimal takeXuatCol = BigDecimal.ZERO;
                    if (transferType == TransferType.CHUYEN_NHAP_XUAT && slot.availXuat.compareTo(BigDecimal.ZERO) > 0) {
                        takeXuatCol = take.min(slot.availXuat);
                        slot.availXuat = slot.availXuat.subtract(takeXuatCol);
                    }
                    slot.availNhan = slot.availNhan.subtract(take);
                    remNhap = remNhap.subtract(take);

                    deductedNhapBySlot.merge(slot.idGiaoDich, take, BigDecimal::add);
                    if (takeXuatCol.compareTo(BigDecimal.ZERO) > 0) {
                        deductedXuatColBySlot.merge(slot.idGiaoDich, takeXuatCol, BigDecimal::add);
                    }

                    String note = buildTransferNote(transferType, sourceContract, dst, sourceMat, slot.soPhieu, take, reqXuat, userNote);
                    long destNkId = insertDestChuyenKho(
                            conn, dst, sourceMat.idVatTu(), slot, today, take, takeXuatCol, safeActor, note
                    );
                    insertHistoryRow(
                            conn, slot.soPhieu, slot.idGiaoDich, destNkId,
                            sourceContract, dst, sourceMat, take, safeActor, note
                    );
                    historyInserted++;
                }

                // 3b. Chuyển XUẤT (nhat_ky_cap_phat_bb) ở Loại 2
                if (transferType == TransferType.CHUYEN_NHAP_XUAT && reqXuat > 0) {
                    int remXuat = reqXuat;
                    Date firstNgay = today;
                    String firstCa = "CHUYEN_HD";
                    String firstHaccp = null;
                    String firstTruyXuat = null;

                    while (remXuat > 0 && xuatIdx < xuatSlots.size()) {
                        SourceXuatSlot xSlot = xuatSlots.get(xuatIdx);
                        if (xSlot.availThung <= 0) {
                            xuatIdx++;
                            continue;
                        }
                        int takeX = Math.min(remXuat, xSlot.availThung);
                        if (remXuat == reqXuat) {
                            if (xSlot.ngayDoiChieu != null) firstNgay = xSlot.ngayDoiChieu;
                            if (!safe(xSlot.caLamViec).isEmpty()) firstCa = xSlot.caLamViec;
                            firstHaccp = xSlot.ngayHaccp;
                            firstTruyXuat = xSlot.truyXuat;
                        }
                        xSlot.availThung -= takeX;
                        remXuat -= takeX;

                        if (xSlot.availThung == 0) {
                            executeUpdate(conn, "DELETE FROM nhat_ky_cap_phat_bb WHERE id_cap_phat = ?", xSlot.idCapPhat);
                        } else {
                            executeUpdate(conn, "UPDATE nhat_ky_cap_phat_bb SET so_luong_thung = ? WHERE id_cap_phat = ?",
                                    xSlot.availThung, xSlot.idCapPhat);
                        }
                    }

                    // Ghi 1 dòng xuất gom sạch cho HĐ đích
                    insertDestCapPhat(conn, dst.idDonHang(), sourceMat.idVatTu(), firstNgay, firstCa,
                            safeActor, reqXuat, firstHaccp, firstTruyXuat);

                    // Nếu HĐ đích chỉ nhận Xuất (không nhận Nhập), vẫn ghi 1 dòng lịch sử để truy vết
                    if (reqNhap.compareTo(BigDecimal.ZERO) == 0) {
                        String note = buildTransferNote(transferType, sourceContract, dst, sourceMat, "CHUYEN_XUAT",
                                BigDecimal.ZERO, reqXuat, userNote);
                        insertHistoryRow(
                                conn, "CHUYEN_XUAT", null, null,
                                sourceContract, dst, sourceMat, BigDecimal.valueOf(reqXuat), safeActor, note
                        );
                        historyInserted++;
                    }
                }
            }

            // 4. Cập nhật trừ số lượng trên các dòng nguồn nhat_ky_chuyen_kho_bao_bi
            for (Map.Entry<Long, BigDecimal> entry : deductedNhapBySlot.entrySet()) {
                long srcId = entry.getKey();
                BigDecimal subNhan = entry.getValue();
                BigDecimal subXuat = deductedXuatColBySlot.getOrDefault(srcId, BigDecimal.ZERO);
                executeUpdate(
                        conn,
                        """
                        UPDATE nhat_ky_chuyen_kho_bao_bi
                        SET so_luong_thuc_nhan = GREATEST(0, COALESCE(so_luong_thuc_nhan, 0) - ?),
                            so_luong_thuc_xuat = GREATEST(0, COALESCE(so_luong_thuc_xuat, 0) - ?)
                        WHERE id_giao_dich = ?
                        """,
                        subNhan, subXuat, srcId
                );
            }

            // 5. Ghi audit_logs
            insertAuditSafe(conn, sourceContract, sourceMat, transferType, targets.size(),
                    finalTotalNhap, finalTotalXuat, safeActor);

            return new TransferSummary(targets.size(), finalTotalNhap, finalTotalXuat, historyInserted);
        });
    }

    private List<SourceNhapSlot> lockSourceNhapSlots(Connection conn, long idDonHang, long idVatTu)
            throws SQLException {
        String sql = """
                SELECT id_giao_dich, so_phieu, size, ngay_nhan, nguoi_nhan, kho_xuat, kho_nhan,
                       COALESCE(so_luong_thuc_nhan, 0) AS sl_nhan,
                       COALESCE(so_luong_thuc_xuat, 0) AS sl_xuat
                FROM nhat_ky_chuyen_kho_bao_bi
                WHERE id_don_hang = ? AND id_vat_tu = ? AND COALESCE(so_luong_thuc_nhan, 0) > 0
                ORDER BY id_giao_dich ASC
                FOR UPDATE
                """;
        List<SourceNhapSlot> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, idVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new SourceNhapSlot(
                            rs.getLong("id_giao_dich"),
                            rs.getString("so_phieu"),
                            rs.getString("size"),
                            rs.getDate("ngay_nhan"),
                            rs.getString("nguoi_nhan"),
                            rs.getString("kho_xuat"),
                            rs.getString("kho_nhan"),
                            rs.getBigDecimal("sl_nhan"),
                            rs.getBigDecimal("sl_xuat")
                    ));
                }
            }
        }
        return list;
    }

    private List<SourceXuatSlot> lockSourceXuatSlots(Connection conn, long idDonHang, long idVatTu)
            throws SQLException {
        String sql = """
                SELECT id_cap_phat, ngay_doi_chieu, ca_lam_viec, nguoi_nhap,
                       ngay_haccp, truy_xuat, nguon_sheet, COALESCE(so_luong_thung, 0) AS sl_thung
                FROM nhat_ky_cap_phat_bb
                WHERE id_don_hang = ? AND id_vat_tu = ? AND COALESCE(so_luong_thung, 0) > 0
                ORDER BY id_cap_phat ASC
                FOR UPDATE
                """;
        List<SourceXuatSlot> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, idVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new SourceXuatSlot(
                            rs.getLong("id_cap_phat"),
                            rs.getDate("ngay_doi_chieu"),
                            rs.getString("ca_lam_viec"),
                            rs.getString("nguoi_nhap"),
                            rs.getString("ngay_haccp"),
                            rs.getString("truy_xuat"),
                            rs.getString("nguon_sheet"),
                            rs.getInt("sl_thung")
                    ));
                }
            }
        }
        return list;
    }

    private void ensureTargetPhanBoExists(
            Connection conn,
            TargetContractCandidate dst,
            SourceMaterialOption sourceMat
    ) throws SQLException {
        try (PreparedStatement check = conn.prepareStatement(
                "SELECT 1 FROM phan_bo_vat_tu_chi_tiet WHERE id_don_hang = ? AND id_vat_tu = ? LIMIT 1")) {
            check.setLong(1, dst.idDonHang());
            check.setLong(2, sourceMat.idVatTu());
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next()) return;
            }
        }
        BigDecimal dm = (sourceMat.dinhMuc() != null && sourceMat.dinhMuc().compareTo(BigDecimal.ZERO) > 0)
                ? sourceMat.dinhMuc() : BigDecimal.ONE;
        BigDecimal slLanh = (dst.tlsx() != null ? dst.tlsx() : BigDecimal.ZERO).multiply(dm);
        executeUpdate(
                conn,
                """
                INSERT IGNORE INTO phan_bo_vat_tu_chi_tiet
                    (id_don_hang, id_vat_tu, so_luong_lanh_theo_hd, so_luong_theo_dinh_muc, ton_ra_kiem, ghi_chu)
                VALUES (?, ?, ?, ?, 0, '')
                """,
                dst.idDonHang(), sourceMat.idVatTu(), slLanh, dm
        );
    }

    private long insertDestChuyenKho(
            Connection conn,
            TargetContractCandidate dst,
            long idVatTu,
            SourceNhapSlot slot,
            Date ngayNhan,
            BigDecimal slNhan,
            BigDecimal slXuat,
            String actor,
            String ghiChu
    ) throws SQLException {
        String sql = """
                INSERT INTO nhat_ky_chuyen_kho_bao_bi
                    (so_phieu, id_don_hang, id_vat_tu, size, so_luong_thuc_xuat, so_luong_thuc_nhan,
                     ngay_nhan, nguoi_nhan, ghi_chu, kho_xuat, kho_nhan)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, safe(slot.soPhieu).isEmpty() ? "CHUYEN_HD" : slot.soPhieu);
            ps.setLong(2, dst.idDonHang());
            ps.setLong(3, idVatTu);
            ps.setString(4, !safe(dst.size()).isEmpty() ? dst.size() : slot.size);
            ps.setBigDecimal(5, slXuat != null ? slXuat : BigDecimal.ZERO);
            ps.setBigDecimal(6, slNhan);
            ps.setDate(7, ngayNhan);
            ps.setString(8, !safe(slot.nguoiNhan).isEmpty() ? slot.nguoiNhan : actor);
            ps.setString(9, truncate(ghiChu, 500));
            ps.setString(10, slot.khoXuat);
            ps.setString(11, slot.khoNhan);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : 0L;
            }
        }
    }

    private void insertDestCapPhat(
            Connection conn,
            long idDonHangDich,
            long idVatTu,
            Date ngayDoiChieu,
            String caLamViec,
            String actor,
            int soLuongThung,
            String ngayHaccp,
            String truyXuat
    ) throws SQLException {
        String sql = """
                INSERT INTO nhat_ky_cap_phat_bb
                    (id_don_hang, id_vat_tu, ngay_doi_chieu, ca_lam_viec, nguoi_nhap,
                     so_luong_thung, ngay_haccp, truy_xuat, nguon_sheet)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'CHUYEN_HD')
                """;
        executeUpdate(conn, sql, idDonHangDich, idVatTu, ngayDoiChieu, caLamViec, actor,
                soLuongThung, ngayHaccp, truyXuat);
    }

    private void insertHistoryRow(
            Connection conn,
            String soPhieu,
            Long idNhatKyNguon,
            Long idNhatKyDich,
            ContractOption src,
            TargetContractCandidate dst,
            SourceMaterialOption mat,
            BigDecimal soLuongChuyen,
            String actor,
            String ghiChu
    ) throws SQLException {
        String sql = """
                INSERT INTO lich_su_chuyen_hop_dong_bb
                    (so_phieu, id_nhat_ky_nguon, id_nhat_ky_dich,
                     id_don_hang_nguon, hop_dong_nguon, ten_hang_nguon, qui_cach_nguon, size_nguon,
                     id_don_hang_dich, hop_dong_dich, ten_hang_dich, qui_cach_dich, size_dich,
                     id_vat_tu, ma_vat_tu, so_luong_chuyen, nguoi_thuc_hien, ghi_chu)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        executeUpdate(conn, sql,
                truncate(safe(soPhieu).isEmpty() ? "CHUYEN_HD" : soPhieu, 50),
                idNhatKyNguon,
                idNhatKyDich,
                src.idDonHang(),
                truncate(safe(src.hopDong()), 100),
                truncate(safe(src.tenHang()), 100),
                truncate(safe(src.quiCach()), 100),
                truncate(safe(src.size()), 50),
                dst.idDonHang(),
                truncate(safe(dst.hopDong()), 100),
                truncate(safe(dst.tenHang()), 100),
                truncate(safe(dst.quiCach()), 100),
                truncate(safe(dst.size()), 50),
                mat.idVatTu(),
                truncate(safe(mat.maVatTu()), 100),
                soLuongChuyen,
                truncate(actor, 100),
                truncate(ghiChu, 500)
        );
    }

    private void insertAuditSafe(
            Connection conn,
            ContractOption src,
            SourceMaterialOption mat,
            TransferType type,
            int targetCount,
            BigDecimal totalNhap,
            int totalXuat,
            String actor
    ) {
        String sql = """
                INSERT INTO audit_logs
                    (action_time, app_user, action_type, target_table, record_ref, action_desc, ip_address, status)
                VALUES (CURRENT_TIMESTAMP, ?, ?, 'lich_su_chuyen_hop_dong_bb', ?, ?, ?, 'SUCCESS')
                """;
        String desc = "Chuyển HĐ nguồn=" + safe(src.hopDong())
                + " | MaVT=" + safe(mat.maVatTu())
                + " | Loại=" + type.name()
                + " | Số HĐ đích=" + targetCount
                + " | Tổng Nhập=" + totalNhap.stripTrailingZeros().toPlainString()
                + (type == TransferType.CHUYEN_NHAP_XUAT ? " | Tổng Xuất=" + totalXuat : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, actor);
            ps.setString(2, type.name());
            ps.setString(3, src.idDonHang() + ":" + mat.idVatTu());
            ps.setString(4, desc);
            ps.setString(5, resolveLocalIp());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    private String buildTransferNote(
            TransferType type,
            ContractOption src,
            TargetContractCandidate dst,
            SourceMaterialOption mat,
            String soPhieu,
            BigDecimal slNhap,
            int slXuat,
            String userNote
    ) {
        String prefix = (type == TransferType.CHUYEN_NHAP_XUAT)
                ? "Chuyen NHAP/XUAT tu HD: "
                : "Chuyen NHAP du tu HD: ";
        StringBuilder sb = new StringBuilder();
        sb.append(prefix).append(safe(src.hopDong()));
        if (!safe(src.hieuBaoBi()).isEmpty()) sb.append(" [").append(safe(src.hieuBaoBi())).append("]");
        sb.append(" -> HD: ").append(safe(dst.hopDong()));
        sb.append(" | Hang: ").append(safe(src.tenHang()));
        sb.append(" | QC: ").append(safe(src.quiCach()));
        sb.append(" | Size: ").append(safe(src.size()));
        sb.append(" | MaVT: ").append(safe(mat.maVatTu()));
        if (!safe(soPhieu).isEmpty()) sb.append(" | Phieu: ").append(safe(soPhieu));
        if (type == TransferType.CHUYEN_NHAP_XUAT) {
            sb.append(" | Nhap: ").append(slNhap.stripTrailingZeros().toPlainString())
                    .append(", Xuat: ").append(slXuat);
        } else {
            sb.append(" | SL: ").append(slNhap.stripTrailingZeros().toPlainString());
        }
        if (!userNote.isEmpty()) {
            sb.append(" | ").append(userNote);
        }
        return sb.toString();
    }

    private static String resolveLocalIp() {
        try {
            return java.net.InetAddress.getLocalHost().getHostAddress();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
