package com.stapimex.baobi.dao;

import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.model.DonHang;
import com.stapimex.baobi.model.VatTu;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class NhapVatTuHopDongDao extends AbstractDao {

    private static final DateTimeFormatter TMP_TIME_FMT = DateTimeFormatter.ofPattern("HHmmss");
    private static final AtomicInteger TMP_SEQ = new AtomicInteger(0);
    private static final Map<String, PbSchemaMeta> SCHEMA_CACHE = new ConcurrentHashMap<>();

    private record PbSchemaMeta(boolean hasVersion, boolean hasUpdatedBy, boolean hasUpdatedAt, boolean hasAuditLogs) {}

    public record ContractOption(
            long idDonHang,
            String hopDong,
            String tenHang,
            String size,
            String quiCach,
            String hieuBaoBi,
            String khachHang,
            BigDecimal tlsx,
            String trangThai
    ) {
        public String displayLabel() {
            StringBuilder sb = new StringBuilder();
            sb.append(safe(hopDong));
            if (!safe(hieuBaoBi).isEmpty()) sb.append(" [").append(hieuBaoBi.trim()).append("]");
            if (!safe(tenHang).isEmpty()) sb.append(" | ").append(tenHang.trim());
            if (!safe(size).isEmpty()) sb.append(" | ").append(size.trim());
            if (!safe(quiCach).isEmpty()) sb.append(" | ").append(quiCach.trim());
            if (!safe(khachHang).isEmpty()) sb.append(" — ").append(khachHang.trim());
            return sb.toString();
        }

        private static String safe(String s) {
            return s == null ? "" : s.trim();
        }
    }

    public static class AllocationLine {
        private Long idVatTu;
        private String maVatTu;
        private String tenVatTu;
        private String dvt;
        private BigDecimal dinhMuc;
        private BigDecimal tonRaKiem;
        private String dot1Ngay;
        private BigDecimal dot1SoLuong;
        private String dot2Ngay;
        private BigDecimal dot2SoLuong;
        private String dot3Ngay;
        private BigDecimal dot3SoLuong;
        private String ghiChu;
        private boolean existingInContract;
        private boolean existingInCatalog;

        public Long getIdVatTu() { return idVatTu; }
        public void setIdVatTu(Long idVatTu) { this.idVatTu = idVatTu; }
        public String getMaVatTu() { return maVatTu; }
        public void setMaVatTu(String maVatTu) { this.maVatTu = maVatTu; }
        public String getTenVatTu() { return tenVatTu; }
        public void setTenVatTu(String tenVatTu) { this.tenVatTu = tenVatTu; }
        public String getDvt() { return dvt; }
        public void setDvt(String dvt) { this.dvt = dvt; }
        public BigDecimal getDinhMuc() { return dinhMuc; }
        public void setDinhMuc(BigDecimal dinhMuc) { this.dinhMuc = dinhMuc; }
        public BigDecimal getTonRaKiem() { return tonRaKiem; }
        public void setTonRaKiem(BigDecimal tonRaKiem) { this.tonRaKiem = tonRaKiem; }
        public String getDot1Ngay() { return dot1Ngay; }
        public void setDot1Ngay(String dot1Ngay) { this.dot1Ngay = dot1Ngay; }
        public BigDecimal getDot1SoLuong() { return dot1SoLuong; }
        public void setDot1SoLuong(BigDecimal dot1SoLuong) { this.dot1SoLuong = dot1SoLuong; }
        public String getDot2Ngay() { return dot2Ngay; }
        public void setDot2Ngay(String dot2Ngay) { this.dot2Ngay = dot2Ngay; }
        public BigDecimal getDot2SoLuong() { return dot2SoLuong; }
        public void setDot2SoLuong(BigDecimal dot2SoLuong) { this.dot2SoLuong = dot2SoLuong; }
        public String getDot3Ngay() { return dot3Ngay; }
        public void setDot3Ngay(String dot3Ngay) { this.dot3Ngay = dot3Ngay; }
        public BigDecimal getDot3SoLuong() { return dot3SoLuong; }
        public void setDot3SoLuong(BigDecimal dot3SoLuong) { this.dot3SoLuong = dot3SoLuong; }
        public String getGhiChu() { return ghiChu; }
        public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
        public boolean isExistingInContract() { return existingInContract; }
        public void setExistingInContract(boolean existingInContract) { this.existingInContract = existingInContract; }
        public boolean isExistingInCatalog() { return existingInCatalog; }
        public void setExistingInCatalog(boolean existingInCatalog) { this.existingInCatalog = existingInCatalog; }
    }

    public record SaveResult(int savedCount, int createdCatalogCount, int deletedCount) {}

    public record MaterialMetricsSummary(
            BigDecimal nhap,
            BigDecimal xuat,
            int soDotGiao,
            BigDecimal slChuyenAnPhu,
            BigDecimal slCanLay
    ) {}

    public record SwapResult(
            long oldIdVatTu,
            long newIdVatTu,
            String oldMaVatTu,
            String newMaVatTu,
            boolean createdCatalog,
            int movedNhapRows,
            int movedXuatRows,
            int movedDotRows,
            int movedAnPhuRows,
            int movedCanLayRows
    ) {}

    public List<ContractOption> findAllContracts() {
        String sql = """
                SELECT id_don_hang, hop_dong, ten_hang, size, qui_cach,
                       hieu_bao_bi, khach_hang, COALESCE(tlsx, 0) AS tlsx, trang_thai
                FROM don_hang_hop_dong
                ORDER BY
                    CASE WHEN trang_thai = 'dang_xu_ly' THEN 0
                         WHEN trang_thai = 'tam_ngung' THEN 1
                         ELSE 2 END,
                    id_don_hang DESC
                """;
        return queryList(sql, rs -> new ContractOption(
                rs.getLong("id_don_hang"),
                rs.getString("hop_dong"),
                rs.getString("ten_hang"),
                rs.getString("size"),
                rs.getString("qui_cach"),
                rs.getString("hieu_bao_bi"),
                rs.getString("khach_hang"),
                rs.getBigDecimal("tlsx"),
                rs.getString("trang_thai")
        ));
    }

    public List<VatTu> findAllVatTu() {
        String sql = """
                SELECT id_vat_tu, ma_vat_tu, ten_vat_tu, dvt
                FROM danh_muc_vat_tu
                WHERE ma_vat_tu IS NOT NULL AND TRIM(ma_vat_tu) <> ''
                ORDER BY ma_vat_tu ASC
                """;
        return queryList(sql, rs -> {
            VatTu v = new VatTu();
            v.setIdVatTu(rs.getLong("id_vat_tu"));
            v.setMaVT(rs.getString("ma_vat_tu"));
            v.setTenVT(rs.getString("ten_vat_tu"));
            v.setDvt(rs.getString("dvt"));
            return v;
        });
    }

    /**
     * Tải bản đồ định mức mặc định gần nhất theo id_vat_tu để gợi ý nhanh khi người dùng chọn mã vật tư.
     */
    public Map<Long, BigDecimal> findDefaultDinhMucByVatTu() {
        String sql = """
                SELECT id_vat_tu, MAX(so_luong_theo_dinh_muc) AS dm
                FROM dinh_muc_dong_goi
                WHERE id_vat_tu IS NOT NULL AND so_luong_theo_dinh_muc > 0
                GROUP BY id_vat_tu
                """;
        Map<Long, BigDecimal> map = new HashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BigDecimal dm = rs.getBigDecimal("dm");
                if (dm != null && dm.compareTo(BigDecimal.ZERO) > 0) {
                    map.put(rs.getLong("id_vat_tu"), dm);
                }
            }
        } catch (SQLException ignored) {
            // Không chặn nếu chưa có dữ liệu định mức chuẩn
        }
        return map;
    }

    public List<AllocationLine> findAllocationsByContract(long idDonHang) {
        String sql = """
                SELECT
                    vt.id_vat_tu,
                    vt.ma_vat_tu,
                    vt.ten_vat_tu,
                    vt.dvt,
                    COALESCE(pb.so_luong_theo_dinh_muc, 1.0000) AS dinh_muc,
                    COALESCE(pb.ton_ra_kiem, 0) AS ton_ra_kiem,
                    COALESCE(pb.ghi_chu, '') AS ghi_chu,
                    bb.ngay_dot_1, bb.sl_dot_1,
                    bb.ngay_dot_2, bb.sl_dot_2,
                    bb.ngay_dot_3, bb.sl_dot_3
                FROM phan_bo_vat_tu_chi_tiet pb
                JOIN danh_muc_vat_tu vt ON vt.id_vat_tu = pb.id_vat_tu
                LEFT JOIN (
                    SELECT id_don_hang, id_vat_tu,
                           MAX(CASE WHEN dot_so = 1 THEN CAST(ngay_co_bao_bi AS CHAR(50)) END) AS ngay_dot_1,
                           MAX(CASE WHEN dot_so = 1 THEN so_luong_bao_bi END) AS sl_dot_1,
                           MAX(CASE WHEN dot_so = 2 THEN CAST(ngay_co_bao_bi AS CHAR(50)) END) AS ngay_dot_2,
                           MAX(CASE WHEN dot_so = 2 THEN so_luong_bao_bi END) AS sl_dot_2,
                           MAX(CASE WHEN dot_so = 3 THEN CAST(ngay_co_bao_bi AS CHAR(50)) END) AS ngay_dot_3,
                           MAX(CASE WHEN dot_so = 3 THEN so_luong_bao_bi END) AS sl_dot_3
                    FROM ke_hoach_cap_bao_bi
                    WHERE id_don_hang = ?
                    GROUP BY id_don_hang, id_vat_tu
                ) bb ON bb.id_don_hang = pb.id_don_hang AND bb.id_vat_tu = pb.id_vat_tu
                WHERE pb.id_don_hang = ?
                ORDER BY pb.id_phan_bo ASC
                """;
        return queryList(sql, rs -> {
            AllocationLine line = new AllocationLine();
            line.setIdVatTu(rs.getLong("id_vat_tu"));
            line.setMaVatTu(rs.getString("ma_vat_tu"));
            line.setTenVatTu(rs.getString("ten_vat_tu"));
            line.setDvt(rs.getString("dvt"));
            line.setDinhMuc(rs.getBigDecimal("dinh_muc"));
            line.setTonRaKiem(rs.getBigDecimal("ton_ra_kiem"));
            line.setGhiChu(rs.getString("ghi_chu"));
            line.setDot1Ngay(rs.getString("ngay_dot_1"));
            line.setDot1SoLuong(rs.getBigDecimal("sl_dot_1"));
            line.setDot2Ngay(rs.getString("ngay_dot_2"));
            line.setDot2SoLuong(rs.getBigDecimal("sl_dot_2"));
            line.setDot3Ngay(rs.getString("ngay_dot_3"));
            line.setDot3SoLuong(rs.getBigDecimal("sl_dot_3"));
            line.setExistingInContract(true);
            line.setExistingInCatalog(true);
            return line;
        }, idDonHang, idDonHang);
    }

    /**
     * Gợi ý bộ vật tư chuẩn từ bảng dinh_muc_dong_goi theo (ten_hang, qui_cach, size).
     */
    public List<AllocationLine> findSuggestedBom(String tenHang, String quiCach, String size) {
        if (isBlank(tenHang) && isBlank(quiCach) && isBlank(size)) {
            return List.of();
        }
        String sql = """
                SELECT vt.id_vat_tu, vt.ma_vat_tu, vt.ten_vat_tu, vt.dvt,
                       COALESCE(dm.so_luong_theo_dinh_muc, 1.0000) AS dinh_muc,
                       dm.ghi_chu
                FROM dinh_muc_dong_goi dm
                JOIN danh_muc_vat_tu vt ON vt.id_vat_tu = dm.id_vat_tu
                WHERE TRIM(COALESCE(dm.ten_hang, '')) = TRIM(?)
                  AND TRIM(COALESCE(dm.qui_cach, '')) = TRIM(?)
                  AND TRIM(COALESCE(dm.size, '')) = TRIM(?)
                ORDER BY dm.id_dinh_muc_chuan ASC
                """;
        List<AllocationLine> exact = queryList(sql, rs -> mapBomRow(rs),
                safe(tenHang), safe(quiCach), safe(size));
        if (!exact.isEmpty()) {
            return exact;
        }
        // Fallback nới lỏng theo (ten_hang, qui_cach) nếu size chưa có định mức riêng
        if (!isBlank(tenHang) && !isBlank(quiCach)) {
            String fallbackSql = """
                    SELECT vt.id_vat_tu, vt.ma_vat_tu, vt.ten_vat_tu, vt.dvt,
                           MAX(COALESCE(dm.so_luong_theo_dinh_muc, 1.0000)) AS dinh_muc,
                           MAX(dm.ghi_chu) AS ghi_chu
                    FROM dinh_muc_dong_goi dm
                    JOIN danh_muc_vat_tu vt ON vt.id_vat_tu = dm.id_vat_tu
                    WHERE TRIM(COALESCE(dm.ten_hang, '')) = TRIM(?)
                      AND TRIM(COALESCE(dm.qui_cach, '')) = TRIM(?)
                    GROUP BY vt.id_vat_tu, vt.ma_vat_tu, vt.ten_vat_tu, vt.dvt
                    ORDER BY vt.ma_vat_tu ASC
                    LIMIT 30
                    """;
            return queryList(fallbackSql, this::mapBomRow, safe(tenHang), safe(quiCach));
        }
        return List.of();
    }

    private AllocationLine mapBomRow(ResultSet rs) throws SQLException {
        AllocationLine line = new AllocationLine();
        line.setIdVatTu(rs.getLong("id_vat_tu"));
        line.setMaVatTu(rs.getString("ma_vat_tu"));
        line.setTenVatTu(rs.getString("ten_vat_tu"));
        line.setDvt(rs.getString("dvt"));
        line.setDinhMuc(rs.getBigDecimal("dinh_muc"));
        line.setTonRaKiem(BigDecimal.ZERO);
        line.setGhiChu("");
        line.setExistingInContract(false);
        line.setExistingInCatalog(true);
        return line;
    }

    /**
     * Lưu toàn bộ danh sách vật tư cho hợp đồng trong 1 giao dịch duy nhất:
     * - Tự động tạo mới trong danh_muc_vat_tu nếu mã vật tư chưa tồn tại
     * - Upsert vào phan_bo_vat_tu_chi_tiet (tính sẵn so_luong_lanh_theo_hd = tlsx * dinh_muc / he_so_pe)
     * - Upsert/xóa các đợt giao 1/2/3 trong ke_hoach_cap_bao_bi
     * - Xóa các vật tư đã bị gỡ khỏi hợp đồng
     */
    public SaveResult saveContractMaterials(
            ContractOption contract,
            List<AllocationLine> lines,
            Set<Long> removedVatTuIds,
            Map<String, BigDecimal> quyDoiPeMap,
            String actor
    ) {
        if (contract == null || contract.idDonHang() <= 0) {
            throw new IllegalArgumentException("Chưa chọn hợp đồng hợp lệ.");
        }
        String safeActor = isBlank(actor) ? "system" : actor.trim();
        BigDecimal tlsx = contract.tlsx() != null ? contract.tlsx() : BigDecimal.ZERO;

        return executeInTransaction(conn -> {
            PbSchemaMeta meta = resolveSchemaMeta(conn);
            int createdCatalog = 0;
            int savedCount = 0;
            int deletedCount = 0;

            // Gom theo mã vật tư chuẩn hóa để tránh trùng trong cùng 1 lần lưu
            Map<Long, AllocationLine> finalByIdVt = new LinkedHashMap<>();

            for (AllocationLine line : lines) {
                String ma = safe(line.getMaVatTu());
                String ten = safe(line.getTenVatTu());
                if (isMissingCode(ma)) {
                    if (ten.isEmpty()) {
                        continue;
                    }
                    ma = generateTempCode(contract);
                    line.setMaVatTu(ma);
                }
                if (ten.isEmpty()) {
                    ten = ma;
                }
                String dvt = safe(line.getDvt());

                Long idVatTu = findVatTuIdByCode(conn, ma);
                if (idVatTu == null) {
                    idVatTu = insertVatTu(conn, ma, ten, dvt);
                    createdCatalog++;
                } else {
                    updateVatTuIfBlankOrChanged(conn, idVatTu, ten, dvt);
                }
                line.setIdVatTu(idVatTu);
                finalByIdVt.put(idVatTu, line);
            }

            // Xóa các dòng đã bị người dùng gỡ bỏ (trừ những mã vẫn còn trong danh sách lưu)
            if (removedVatTuIds != null && !removedVatTuIds.isEmpty()) {
                for (Long removedId : removedVatTuIds) {
                    if (removedId == null || removedId <= 0 || finalByIdVt.containsKey(removedId)) {
                        continue;
                    }
                    deletedCount += executeUpdate(
                            conn,
                            "DELETE FROM phan_bo_vat_tu_chi_tiet WHERE id_don_hang = ? AND id_vat_tu = ?",
                            contract.idDonHang(), removedId
                    );
                    executeUpdate(
                            conn,
                            "DELETE FROM ke_hoach_cap_bao_bi WHERE id_don_hang = ? AND id_vat_tu = ?",
                            contract.idDonHang(), removedId
                    );
                }
            }

            // Upsert từng dòng vật tư vào phan_bo_vat_tu_chi_tiet & ke_hoach_cap_bao_bi
            for (Map.Entry<Long, AllocationLine> entry : finalByIdVt.entrySet()) {
                long idVatTu = entry.getKey();
                AllocationLine line = entry.getValue();

                BigDecimal dinhMuc = (line.getDinhMuc() != null && line.getDinhMuc().compareTo(BigDecimal.ZERO) > 0)
                        ? line.getDinhMuc()
                        : BigDecimal.ONE;
                BigDecimal tonRaKiem = line.getTonRaKiem() != null ? line.getTonRaKiem() : BigDecimal.ZERO;
                BigDecimal slLanhHd = computeLanhTheoHd(tlsx, dinhMuc, line.getMaVatTu(), line.getDvt(), quyDoiPeMap);
                String ghiChu = safe(line.getGhiChu());

                upsertPhanBo(conn, meta, contract.idDonHang(), idVatTu, slLanhHd, dinhMuc, tonRaKiem, ghiChu, safeActor);
                syncDotGiao(conn, contract.idDonHang(), idVatTu, 1, line.getDot1Ngay(), line.getDot1SoLuong());
                syncDotGiao(conn, contract.idDonHang(), idVatTu, 2, line.getDot2Ngay(), line.getDot2SoLuong());
                syncDotGiao(conn, contract.idDonHang(), idVatTu, 3, line.getDot3Ngay(), line.getDot3SoLuong());
                savedCount++;
            }

            if (meta.hasAuditLogs()) {
                insertAuditSafe(conn, contract, savedCount, createdCatalog, deletedCount, safeActor);
            }

            return new SaveResult(savedCount, createdCatalog, deletedCount);
        });
    }

    /**
     * Liệt kê toàn bộ vật tư đang gắn với hợp đồng (cả trong phan_bo_vat_tu_chi_tiet và nhat_ky_chuyen_kho_bao_bi)
     * phục vụ chức năng Đổi / Điều chỉnh mã vật tư cho hợp đồng.
     */
    public List<AllocationLine> findAllMaterialsInContract(long idDonHang) {
        String sql = """
                SELECT
                    vt.id_vat_tu,
                    vt.ma_vat_tu,
                    vt.ten_vat_tu,
                    vt.dvt,
                    COALESCE(pb.so_luong_theo_dinh_muc, 1.0000) AS dinh_muc,
                    COALESCE(pb.ton_ra_kiem, 0) AS ton_ra_kiem,
                    COALESCE(pb.ghi_chu, '') AS ghi_chu
                FROM (
                    SELECT id_don_hang, id_vat_tu FROM phan_bo_vat_tu_chi_tiet WHERE id_don_hang = ?
                    UNION
                    SELECT id_don_hang, id_vat_tu FROM nhat_ky_chuyen_kho_bao_bi WHERE id_don_hang = ?
                ) u
                JOIN danh_muc_vat_tu vt ON vt.id_vat_tu = u.id_vat_tu
                LEFT JOIN phan_bo_vat_tu_chi_tiet pb
                  ON pb.id_don_hang = u.id_don_hang AND pb.id_vat_tu = u.id_vat_tu
                ORDER BY COALESCE(pb.id_phan_bo, 999999999) ASC, vt.ma_vat_tu ASC
                """;
        return queryList(sql, rs -> {
            AllocationLine line = new AllocationLine();
            line.setIdVatTu(rs.getLong("id_vat_tu"));
            line.setMaVatTu(rs.getString("ma_vat_tu"));
            line.setTenVatTu(rs.getString("ten_vat_tu"));
            line.setDvt(rs.getString("dvt"));
            line.setDinhMuc(rs.getBigDecimal("dinh_muc"));
            line.setTonRaKiem(rs.getBigDecimal("ton_ra_kiem"));
            line.setGhiChu(rs.getString("ghi_chu"));
            line.setExistingInContract(true);
            line.setExistingInCatalog(true);
            return line;
        }, idDonHang, idDonHang);
    }

    /**
     * Đọc nhanh tổng số liệu Nhập / Xuất / Tiến độ đợt / Chuyển An Phú / SL cần lấy của 1 dòng (HĐ, VT)
     * để người dùng xem trước khi xác nhận đổi mã.
     */
    public MaterialMetricsSummary findMetricsSummary(long idDonHang, long idVatTu, String maVatTu) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            BigDecimal nhap = queryDecimalScalar(conn,
                    "SELECT COALESCE(SUM(so_luong_thuc_nhan), 0) FROM nhat_ky_chuyen_kho_bao_bi WHERE id_don_hang = ? AND id_vat_tu = ?",
                    idDonHang, idVatTu);
            BigDecimal xuat = queryDecimalScalar(conn,
                    "SELECT COALESCE(SUM(so_luong_thung), 0) FROM nhat_ky_cap_phat_bb WHERE id_don_hang = ? AND id_vat_tu = ?",
                    idDonHang, idVatTu);
            int dots = (int) queryLongScalar(conn,
                    "SELECT COUNT(*) FROM ke_hoach_cap_bao_bi WHERE id_don_hang = ? AND id_vat_tu = ?",
                    idDonHang, idVatTu);
            BigDecimal anPhu = queryDecimalScalar(conn,
                    "SELECT COALESCE(SUM(sl_chuyen_an_phu), 0) FROM sl_chuyen_an_phu_chi_tiet WHERE id_don_hang = ? AND id_vat_tu = ?",
                    idDonHang, idVatTu);
            BigDecimal canLay = BigDecimal.ZERO;
            if (!isBlank(maVatTu)) {
                canLay = queryDecimalScalar(conn,
                        "SELECT COALESCE(MAX(so_luong_can_lay), 0) FROM so_luong_bao_bi_can_lay WHERE id_don_hang = ? AND TRIM(ma_vat_tu) = TRIM(?)",
                        idDonHang, maVatTu.trim());
            }
            return new MaterialMetricsSummary(nhap, xuat, dots, anPhu, canLay);
        } catch (SQLException e) {
            return new MaterialMetricsSummary(BigDecimal.ZERO, BigDecimal.ZERO, 0, BigDecimal.ZERO, BigDecimal.ZERO);
        }
    }

    /**
     * Đổi / Điều chỉnh mã vật tư cho 1 hợp đồng trong 1 giao dịch duy nhất:
     * - Tự động tạo mới trong danh_muc_vat_tu nếu mã VT mới chưa tồn tại
     * - Chuyển dòng trong phan_bo_vat_tu_chi_tiet sang mã VT mới (gộp an toàn nếu mã mới đã có trên HĐ)
     * - Nếu transferAllMetrics = true: chuyển luôn toàn bộ Nhập (nhat_ky_chuyen_kho_bao_bi),
     *   Xuất (nhat_ky_cap_phat_bb), Tiến độ đợt (ke_hoach_cap_bao_bi), SL Chuyển An Phú (sl_chuyen_an_phu_chi_tiet)
     *   và SL cần lấy (so_luong_bao_bi_can_lay) sang mã VT mới.
     */
    public SwapResult swapMaterialForContract(
            ContractOption contract,
            long oldIdVatTu,
            String oldMaVatTu,
            String newMaVatTuRaw,
            String newTenVatTuRaw,
            String newDvtRaw,
            boolean transferAllMetrics,
            Map<String, BigDecimal> quyDoiPeMap,
            String actor
    ) {
        if (contract == null || contract.idDonHang() <= 0) {
            throw new IllegalArgumentException("Chưa chọn hợp đồng hợp lệ.");
        }
        if (oldIdVatTu <= 0) {
            throw new IllegalArgumentException("Chưa chọn vật tư cần đổi.");
        }
        String newMa = safe(newMaVatTuRaw);
        String newTen = safe(newTenVatTuRaw);
        if (isMissingCode(newMa)) {
            if (newTen.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng nhập Mã vật tư mới hoặc Tên vật tư mới.");
            }
            newMa = generateTempCode(contract);
        }
        if (newTen.isEmpty()) {
            newTen = newMa;
        }
        String newDvt = safe(newDvtRaw).isEmpty() ? "cái" : safe(newDvtRaw);
        String safeActor = isBlank(actor) ? "system" : actor.trim();
        final String finalNewMa = newMa;
        final String finalNewTen = newTen;
        final String finalNewDvt = newDvt;
        final long idDonHang = contract.idDonHang();

        return executeInTransaction(conn -> {
            PbSchemaMeta meta = resolveSchemaMeta(conn);
            boolean createdCatalog = false;

            Long resolvedNewId = findVatTuIdByCode(conn, finalNewMa);
            if (resolvedNewId == null) {
                resolvedNewId = insertVatTu(conn, finalNewMa, finalNewTen, finalNewDvt);
                createdCatalog = true;
            } else {
                updateVatTuIfBlankOrChanged(conn, resolvedNewId, finalNewTen, finalNewDvt);
            }
            final long newIdVatTu = resolvedNewId;

            if (newIdVatTu == oldIdVatTu) {
                // Cùng 1 id_vat_tu -> chỉ cập nhật tên/ĐVT danh mục & tính lại SL lãnh HĐ
                recalcLanhTheoHdIfExists(conn, contract, newIdVatTu, finalNewMa, finalNewDvt, quyDoiPeMap);
                return new SwapResult(oldIdVatTu, newIdVatTu, safe(oldMaVatTu), finalNewMa, false, 0, 0, 0, 0, 0);
            }

            // 1. Chuyển phan_bo_vat_tu_chi_tiet (gộp an toàn nếu mã mới đã tồn tại trên HĐ)
            migratePhanBoRow(conn, meta, contract, oldIdVatTu, newIdVatTu, finalNewMa, finalNewDvt, quyDoiPeMap, safeActor);

            int movedNhap = 0;
            int movedXuat = 0;
            int movedDot = 0;
            int movedAnPhu = 0;
            int movedCanLay = 0;

            if (transferAllMetrics) {
                // 2. Chuyển Nhập (nhat_ky_chuyen_kho_bao_bi)
                movedNhap = executeUpdate(
                        conn,
                        "UPDATE nhat_ky_chuyen_kho_bao_bi SET id_vat_tu = ? WHERE id_don_hang = ? AND id_vat_tu = ?",
                        newIdVatTu, idDonHang, oldIdVatTu
                );

                // 3. Chuyển Xuất (nhat_ky_cap_phat_bb)
                movedXuat = executeUpdate(
                        conn,
                        "UPDATE nhat_ky_cap_phat_bb SET id_vat_tu = ? WHERE id_don_hang = ? AND id_vat_tu = ?",
                        newIdVatTu, idDonHang, oldIdVatTu
                );

                // 4. Chuyển Tiến độ Đợt 1/2/3 (ke_hoach_cap_bao_bi)
                movedDot = migrateKeHoachCapBaoBi(conn, idDonHang, oldIdVatTu, newIdVatTu);

                // 5. Chuyển SL Chuyển An Phú (sl_chuyen_an_phu_chi_tiet)
                movedAnPhu = migrateChuyenAnPhu(conn, idDonHang, oldIdVatTu, newIdVatTu, finalNewMa);

                // 6. Chuyển SL cần lấy / Loại phiếu (so_luong_bao_bi_can_lay)
                if (!isBlank(oldMaVatTu)) {
                    movedCanLay = migrateCanLay(conn, idDonHang, oldMaVatTu.trim(), finalNewMa, finalNewTen);
                }
            }

            if (meta.hasAuditLogs()) {
                insertSwapAuditSafe(
                        conn, contract, safe(oldMaVatTu), finalNewMa, transferAllMetrics,
                        movedNhap, movedXuat, movedDot, movedAnPhu, movedCanLay, safeActor
                );
            }

            return new SwapResult(
                    oldIdVatTu, newIdVatTu, safe(oldMaVatTu), finalNewMa, createdCatalog,
                    movedNhap, movedXuat, movedDot, movedAnPhu, movedCanLay
            );
        });
    }

    private void migratePhanBoRow(
            Connection conn,
            PbSchemaMeta meta,
            ContractOption contract,
            long oldIdVatTu,
            long newIdVatTu,
            String newMaVatTu,
            String newDvt,
            Map<String, BigDecimal> quyDoiPeMap,
            String actor
    ) throws SQLException {
        long idDonHang = contract.idDonHang();
        BigDecimal oldDm = null;
        BigDecimal oldTonRk = null;
        String oldGhiChu = null;
        boolean oldExists = false;

        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT so_luong_theo_dinh_muc, ton_ra_kiem, ghi_chu FROM phan_bo_vat_tu_chi_tiet WHERE id_don_hang = ? AND id_vat_tu = ? LIMIT 1")) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, oldIdVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    oldExists = true;
                    oldDm = rs.getBigDecimal(1);
                    oldTonRk = rs.getBigDecimal(2);
                    oldGhiChu = rs.getString(3);
                }
            }
        }

        if (!oldExists) {
            return;
        }

        boolean targetExists = queryLongScalar(conn,
                "SELECT COUNT(*) FROM phan_bo_vat_tu_chi_tiet WHERE id_don_hang = ? AND id_vat_tu = ?",
                idDonHang, newIdVatTu) > 0;

        BigDecimal dm = (oldDm != null && oldDm.compareTo(BigDecimal.ZERO) > 0) ? oldDm : BigDecimal.ONE;
        BigDecimal tonRk = oldTonRk != null ? oldTonRk : BigDecimal.ZERO;
        BigDecimal slLanh = computeLanhTheoHd(contract.tlsx(), dm, newMaVatTu, newDvt, quyDoiPeMap);

        if (targetExists) {
            // Mã mới đã có sẵn trên HĐ -> gộp tồn rà kiểm & ghi chú sang mã mới rồi xóa mã cũ
            executeUpdate(conn,
                    """
                    UPDATE phan_bo_vat_tu_chi_tiet
                    SET ton_ra_kiem = COALESCE(ton_ra_kiem, 0) + ?,
                        ghi_chu = CASE
                            WHEN COALESCE(TRIM(ghi_chu), '') = '' THEN ?
                            WHEN COALESCE(TRIM(?), '') = '' THEN ghi_chu
                            ELSE CONCAT(ghi_chu, ' | ', ?)
                        END
                    WHERE id_don_hang = ? AND id_vat_tu = ?
                    """,
                    tonRk, safe(oldGhiChu), safe(oldGhiChu), safe(oldGhiChu), idDonHang, newIdVatTu);
            executeUpdate(conn,
                    "DELETE FROM phan_bo_vat_tu_chi_tiet WHERE id_don_hang = ? AND id_vat_tu = ?",
                    idDonHang, oldIdVatTu);
        } else if (meta.hasVersion() && meta.hasUpdatedBy() && meta.hasUpdatedAt()) {
            executeUpdate(conn,
                    """
                    UPDATE phan_bo_vat_tu_chi_tiet
                    SET id_vat_tu = ?,
                        so_luong_lanh_theo_hd = ?,
                        version = version + 1,
                        updated_by = ?,
                        updated_at = CURRENT_TIMESTAMP(3)
                    WHERE id_don_hang = ? AND id_vat_tu = ?
                    """,
                    newIdVatTu, slLanh, actor, idDonHang, oldIdVatTu);
        } else {
            executeUpdate(conn,
                    """
                    UPDATE phan_bo_vat_tu_chi_tiet
                    SET id_vat_tu = ?,
                        so_luong_lanh_theo_hd = ?
                    WHERE id_don_hang = ? AND id_vat_tu = ?
                    """,
                    newIdVatTu, slLanh, idDonHang, oldIdVatTu);
        }
    }

    private void recalcLanhTheoHdIfExists(
            Connection conn,
            ContractOption contract,
            long idVatTu,
            String maVatTu,
            String dvt,
            Map<String, BigDecimal> quyDoiPeMap
    ) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT so_luong_theo_dinh_muc FROM phan_bo_vat_tu_chi_tiet WHERE id_don_hang = ? AND id_vat_tu = ? LIMIT 1")) {
            ps.setLong(1, contract.idDonHang());
            ps.setLong(2, idVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal dm = rs.getBigDecimal(1);
                    BigDecimal slLanh = computeLanhTheoHd(contract.tlsx(), dm, maVatTu, dvt, quyDoiPeMap);
                    executeUpdate(conn,
                            "UPDATE phan_bo_vat_tu_chi_tiet SET so_luong_lanh_theo_hd = ? WHERE id_don_hang = ? AND id_vat_tu = ?",
                            slLanh, contract.idDonHang(), idVatTu);
                }
            }
        }
    }

    private int migrateKeHoachCapBaoBi(Connection conn, long idDonHang, long oldIdVatTu, long newIdVatTu)
            throws SQLException {
        record DotRow(int dotSo, String ngay, BigDecimal sl) {}
        List<DotRow> oldDots = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT dot_so, ngay_co_bao_bi, so_luong_bao_bi FROM ke_hoach_cap_bao_bi WHERE id_don_hang = ? AND id_vat_tu = ?")) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, oldIdVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    oldDots.add(new DotRow(rs.getInt(1), rs.getString(2), rs.getBigDecimal(3)));
                }
            }
        }
        if (oldDots.isEmpty()) return 0;

        String upsertSql = """
                INSERT INTO ke_hoach_cap_bao_bi (id_don_hang, id_vat_tu, dot_so, ngay_co_bao_bi, so_luong_bao_bi)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    ngay_co_bao_bi = CASE
                        WHEN COALESCE(TRIM(ngay_co_bao_bi), '') = '' THEN VALUES(ngay_co_bao_bi)
                        ELSE ngay_co_bao_bi
                    END,
                    so_luong_bao_bi = COALESCE(so_luong_bao_bi, 0) + COALESCE(VALUES(so_luong_bao_bi), 0)
                """;
        for (DotRow d : oldDots) {
            executeUpdate(conn, upsertSql, idDonHang, newIdVatTu, d.dotSo(), d.ngay(),
                    d.sl() != null ? d.sl() : BigDecimal.ZERO);
        }
        executeUpdate(conn, "DELETE FROM ke_hoach_cap_bao_bi WHERE id_don_hang = ? AND id_vat_tu = ?",
                idDonHang, oldIdVatTu);
        return oldDots.size();
    }

    private int migrateChuyenAnPhu(
            Connection conn, long idDonHang, long oldIdVatTu, long newIdVatTu, String newMaVatTu
    ) throws SQLException {
        record CapRow(long idCap, String hd, String th, String qc, String sz, BigDecimal sl, String user) {}
        List<CapRow> oldRows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id_chuyen_ap, hop_dong, ten_hang, qui_cach, size, sl_chuyen_an_phu, nguoi_cap_nhat "
                        + "FROM sl_chuyen_an_phu_chi_tiet WHERE id_don_hang = ? AND id_vat_tu = ?")) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, oldIdVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    oldRows.add(new CapRow(
                            rs.getLong(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getString(5), rs.getBigDecimal(6), rs.getString(7)));
                }
            }
        }
        if (oldRows.isEmpty()) return 0;

        String upsertSql = """
                INSERT INTO sl_chuyen_an_phu_chi_tiet
                    (id_don_hang, id_vat_tu, hop_dong, ten_hang, qui_cach, size, ma_vat_tu, sl_chuyen_an_phu, nguoi_cap_nhat)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    id_vat_tu = VALUES(id_vat_tu),
                    sl_chuyen_an_phu = COALESCE(sl_chuyen_an_phu, 0) + COALESCE(VALUES(sl_chuyen_an_phu), 0)
                """;
        for (CapRow r : oldRows) {
            executeUpdate(conn, upsertSql, idDonHang, newIdVatTu, r.hd(), r.th(), r.qc(), r.sz(),
                    newMaVatTu, r.sl() != null ? r.sl() : BigDecimal.ZERO, r.user());
            executeUpdate(conn, "DELETE FROM sl_chuyen_an_phu_chi_tiet WHERE id_chuyen_ap = ?", r.idCap());
        }
        return oldRows.size();
    }

    private int migrateCanLay(
            Connection conn, long idDonHang, String oldMaVatTu, String newMaVatTu, String newTenVatTu
    ) throws SQLException {
        record ClRow(long idCanLay, String tenHang, String size, BigDecimal sl, String soPhieu) {}
        List<ClRow> oldRows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id_can_lay, ten_hang, size, so_luong_can_lay, so_phieu "
                        + "FROM so_luong_bao_bi_can_lay WHERE id_don_hang = ? AND TRIM(ma_vat_tu) = TRIM(?)")) {
            ps.setLong(1, idDonHang);
            ps.setString(2, oldMaVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    oldRows.add(new ClRow(
                            rs.getLong(1), rs.getString(2), rs.getString(3),
                            rs.getBigDecimal(4), rs.getString(5)));
                }
            }
        }
        if (oldRows.isEmpty()) return 0;

        for (ClRow r : oldRows) {
            executeUpdate(conn, "DELETE FROM so_luong_bao_bi_can_lay WHERE id_can_lay = ?", r.idCanLay());
            executeUpdate(conn,
                    """
                    INSERT INTO so_luong_bao_bi_can_lay
                        (id_don_hang, ten_hang, size, ma_vat_tu, ten_vat_tu, so_luong_can_lay, so_phieu)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                        ma_vat_tu = VALUES(ma_vat_tu),
                        so_luong_can_lay = COALESCE(so_luong_can_lay, 0) + COALESCE(VALUES(so_luong_can_lay), 0),
                        so_phieu = CASE
                            WHEN COALESCE(TRIM(so_phieu), '') = '' THEN VALUES(so_phieu)
                            ELSE so_phieu
                        END
                    """,
                    idDonHang, r.tenHang(), r.size(), newMaVatTu, newTenVatTu,
                    r.sl() != null ? r.sl() : BigDecimal.ZERO, safe(r.soPhieu()));
        }
        return oldRows.size();
    }

    private void insertSwapAuditSafe(
            Connection conn,
            ContractOption contract,
            String oldMa,
            String newMa,
            boolean transferAllMetrics,
            int movedNhap,
            int movedXuat,
            int movedDot,
            int movedAnPhu,
            int movedCanLay,
            String actor
    ) {
        String sql = """
                INSERT INTO audit_logs
                    (action_time, app_user, action_type, target_table, record_ref, action_desc, ip_address, status)
                VALUES (CURRENT_TIMESTAMP, ?, 'DOI_MA_VAT_TU_HD', 'phan_bo_vat_tu_chi_tiet', ?, ?, ?, 'SUCCESS')
                """;
        String desc = "HĐ=" + safe(contract.hopDong())
                + " | Đổi VT: " + oldMa + " -> " + newMa
                + (transferAllMetrics
                ? " | Chuyển số liệu: Nhập=" + movedNhap + ", Xuất=" + movedXuat
                + ", Đợt=" + movedDot + ", AnPhú=" + movedAnPhu + ", CầnLấy=" + movedCanLay
                : " | Không chuyển số liệu Nhập/Xuất/Tiến độ");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, actor);
            ps.setString(2, String.valueOf(contract.idDonHang()));
            ps.setString(3, desc);
            ps.setString(4, resolveLocalIp());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    private BigDecimal queryDecimalScalar(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            setParameters(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getBigDecimal(1) != null) {
                    return rs.getBigDecimal(1);
                }
                return BigDecimal.ZERO;
            }
        }
    }

    private long queryLongScalar(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            setParameters(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    public static boolean isMissingCode(String rawCode) {
        String s = safe(rawCode);
        if (s.isEmpty() || "-".equals(s)) {
            return true;
        }
        String lower = s.toLowerCase(Locale.ROOT);
        return "chưa có mã".equals(lower) || "chua co ma".equals(lower) || "chưa có".equals(lower);
    }

    public static boolean isTempCode(String rawCode) {
        String s = safe(rawCode).toUpperCase(Locale.ROOT);
        return s.startsWith("TMP_");
    }

    /**
     * Sinh mã tạm theo đúng quy ước CSDL: TMP_<HOP_DONG>_<SIZE>_<HHmmss>_<seq> (tối đa 50 ký tự).
     */
    public static String generateTempCode(ContractOption contract) {
        String hd = sanitizeCodeToken(contract != null ? contract.hopDong() : "", 18);
        if (hd.isEmpty()) {
            hd = "HD";
        }
        String size = sanitizeCodeToken(contract != null ? contract.size() : "", 10);
        String time = LocalTime.now().format(TMP_TIME_FMT);
        int seq = Math.floorMod(TMP_SEQ.incrementAndGet(), 1000);
        String suffix = "_" + time + "_" + String.format("%03d", seq);

        String prefix = size.isEmpty() ? ("TMP_" + hd) : ("TMP_" + hd + "_" + size);
        int maxPrefixLen = 50 - suffix.length();
        if (prefix.length() > maxPrefixLen) {
            prefix = prefix.substring(0, maxPrefixLen);
        }
        return prefix + suffix;
    }

    private static String sanitizeCodeToken(String raw, int maxLen) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String cleaned = raw.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        return cleaned.length() > maxLen ? cleaned.substring(0, maxLen) : cleaned;
    }

    public static BigDecimal computeLanhTheoHd(
            BigDecimal tlsx,
            BigDecimal dinhMuc,
            String maVatTu,
            String dvt,
            Map<String, BigDecimal> quyDoiPeMap
    ) {
        BigDecimal safeTlsx = tlsx != null ? tlsx : BigDecimal.ZERO;
        BigDecimal safeDm = dinhMuc != null ? dinhMuc : BigDecimal.ONE;
        BigDecimal raw = safeTlsx.multiply(safeDm);

        if ("kg".equalsIgnoreCase(safe(dvt)) && quyDoiPeMap != null && !isBlank(maVatTu)) {
            BigDecimal heSo = quyDoiPeMap.get(maVatTu.trim().toUpperCase(Locale.ROOT));
            if (heSo != null && heSo.compareTo(BigDecimal.ZERO) > 0) {
                return raw.divide(heSo, 2, RoundingMode.HALF_UP);
            }
        }
        return raw.setScale(2, RoundingMode.HALF_UP);
    }

    private Long findVatTuIdByCode(Connection conn, String maVatTu) throws SQLException {
        String sql = "SELECT id_vat_tu FROM danh_muc_vat_tu WHERE TRIM(ma_vat_tu) = TRIM(?) ORDER BY id_vat_tu ASC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }

    private long insertVatTu(Connection conn, String maVatTu, String tenVatTu, String dvt) throws SQLException {
        String sql = "INSERT INTO danh_muc_vat_tu (ma_vat_tu, ten_vat_tu, dvt) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, maVatTu);
            ps.setString(2, tenVatTu);
            ps.setString(3, dvt.isEmpty() ? "cái" : dvt);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("Không lấy được id_vat_tu sau khi thêm mới mã " + maVatTu);
    }

    private void updateVatTuIfBlankOrChanged(Connection conn, long idVatTu, String tenVatTu, String dvt)
            throws SQLException {
        if (tenVatTu.isEmpty() && dvt.isEmpty()) {
            return;
        }
        String sql = """
                UPDATE danh_muc_vat_tu
                SET ten_vat_tu = CASE WHEN ? <> '' THEN ? ELSE ten_vat_tu END,
                    dvt = CASE WHEN ? <> '' THEN ? ELSE dvt END
                WHERE id_vat_tu = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tenVatTu);
            ps.setString(2, tenVatTu);
            ps.setString(3, dvt);
            ps.setString(4, dvt);
            ps.setLong(5, idVatTu);
            ps.executeUpdate();
        }
    }

    private void upsertPhanBo(
            Connection conn,
            PbSchemaMeta meta,
            long idDonHang,
            long idVatTu,
            BigDecimal slLanhHd,
            BigDecimal dinhMuc,
            BigDecimal tonRaKiem,
            String ghiChu,
            String actor
    ) throws SQLException {
        if (meta.hasVersion() && meta.hasUpdatedBy() && meta.hasUpdatedAt()) {
            String sql = """
                    INSERT INTO phan_bo_vat_tu_chi_tiet
                        (id_don_hang, id_vat_tu, so_luong_lanh_theo_hd, so_luong_theo_dinh_muc,
                         ton_ra_kiem, ghi_chu, version, updated_by, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, 1, ?, CURRENT_TIMESTAMP(3))
                    ON DUPLICATE KEY UPDATE
                        so_luong_lanh_theo_hd = VALUES(so_luong_lanh_theo_hd),
                        so_luong_theo_dinh_muc = VALUES(so_luong_theo_dinh_muc),
                        ton_ra_kiem = VALUES(ton_ra_kiem),
                        ghi_chu = VALUES(ghi_chu),
                        version = version + 1,
                        updated_by = VALUES(updated_by),
                        updated_at = CURRENT_TIMESTAMP(3)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, idDonHang);
                ps.setLong(2, idVatTu);
                ps.setBigDecimal(3, slLanhHd);
                ps.setBigDecimal(4, dinhMuc);
                ps.setBigDecimal(5, tonRaKiem);
                ps.setString(6, ghiChu);
                ps.setString(7, actor);
                ps.executeUpdate();
            }
        } else {
            String sql = """
                    INSERT INTO phan_bo_vat_tu_chi_tiet
                        (id_don_hang, id_vat_tu, so_luong_lanh_theo_hd, so_luong_theo_dinh_muc, ton_ra_kiem, ghi_chu)
                    VALUES (?, ?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                        so_luong_lanh_theo_hd = VALUES(so_luong_lanh_theo_hd),
                        so_luong_theo_dinh_muc = VALUES(so_luong_theo_dinh_muc),
                        ton_ra_kiem = VALUES(ton_ra_kiem),
                        ghi_chu = VALUES(ghi_chu)
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, idDonHang);
                ps.setLong(2, idVatTu);
                ps.setBigDecimal(3, slLanhHd);
                ps.setBigDecimal(4, dinhMuc);
                ps.setBigDecimal(5, tonRaKiem);
                ps.setString(6, ghiChu);
                ps.executeUpdate();
            }
        }
    }

    private void syncDotGiao(
            Connection conn,
            long idDonHang,
            long idVatTu,
            int dotSo,
            String ngayCoBaoBi,
            BigDecimal soLuongBaoBi
    ) throws SQLException {
        String cleanNgay = isBlank(ngayCoBaoBi) ? null : ngayCoBaoBi.trim();
        if (cleanNgay == null && soLuongBaoBi == null) {
            executeUpdate(
                    conn,
                    "DELETE FROM ke_hoach_cap_bao_bi WHERE id_don_hang = ? AND id_vat_tu = ? AND dot_so = ?",
                    idDonHang, idVatTu, dotSo
            );
            return;
        }
        String sql = """
                INSERT INTO ke_hoach_cap_bao_bi
                    (id_don_hang, id_vat_tu, dot_so, ngay_co_bao_bi, so_luong_bao_bi)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    ngay_co_bao_bi = VALUES(ngay_co_bao_bi),
                    so_luong_bao_bi = VALUES(so_luong_bao_bi)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idDonHang);
            ps.setLong(2, idVatTu);
            ps.setInt(3, dotSo);
            ps.setString(4, cleanNgay);
            ps.setBigDecimal(5, soLuongBaoBi != null ? soLuongBaoBi : BigDecimal.ZERO);
            ps.executeUpdate();
        }
    }

    private void insertAuditSafe(
            Connection conn,
            ContractOption contract,
            int savedCount,
            int createdCatalog,
            int deletedCount,
            String actor
    ) {
        String sql = """
                INSERT INTO audit_logs
                    (action_time, app_user, action_type, target_table, record_ref, action_desc, ip_address, status)
                VALUES (CURRENT_TIMESTAMP, ?, 'NHAP_VAT_TU_HD', 'phan_bo_vat_tu_chi_tiet', ?, ?, ?, 'SUCCESS')
                """;
        String desc = "HĐ=" + safe(contract.hopDong())
                + " | TenHang=" + safe(contract.tenHang())
                + " | Size=" + safe(contract.size())
                + " | Luu=" + savedCount + " VT"
                + (createdCatalog > 0 ? " | ThemMoiDM=" + createdCatalog : "")
                + (deletedCount > 0 ? " | Xoa=" + deletedCount : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, actor);
            ps.setString(2, String.valueOf(contract.idDonHang()));
            ps.setString(3, desc);
            ps.setString(4, resolveLocalIp());
            ps.executeUpdate();
        } catch (SQLException ignored) {
            // Không chặn thao tác lưu chính nếu ghi audit lỗi
        }
    }

    private PbSchemaMeta resolveSchemaMeta(Connection conn) {
        String key;
        try {
            key = conn.getMetaData().getURL() + "|" + conn.getCatalog();
        } catch (SQLException e) {
            key = "default";
        }
        return SCHEMA_CACHE.computeIfAbsent(key, k -> probeSchemaMeta(conn));
    }

    private PbSchemaMeta probeSchemaMeta(Connection conn) {
        Set<String> pbCols = new HashSet<>();
        boolean hasAudit = false;
        String sql = """
                SELECT TABLE_NAME, COLUMN_NAME
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME IN ('phan_bo_vat_tu_chi_tiet', 'audit_logs')
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String tbl = rs.getString(1).toLowerCase(Locale.ROOT);
                String col = rs.getString(2).toLowerCase(Locale.ROOT);
                if ("phan_bo_vat_tu_chi_tiet".equals(tbl)) {
                    pbCols.add(col);
                } else if ("audit_logs".equals(tbl)) {
                    hasAudit = true;
                }
            }
        } catch (SQLException ignored) {
        }
        return new PbSchemaMeta(
                pbCols.contains("version"),
                pbCols.contains("updated_by"),
                pbCols.contains("updated_at"),
                hasAudit
        );
    }

    private static String resolveLocalIp() {
        try {
            return java.net.InetAddress.getLocalHost().getHostAddress();
        } catch (Exception ignored) {
            return null;
        }
    }

    public static ContractOption fromDonHang(DonHang dh) {
        if (dh == null || dh.getIdDonHang() == null) {
            return null;
        }
        return new ContractOption(
                dh.getIdDonHang(),
                dh.getHopDong(),
                dh.getTenHang(),
                dh.getSize(),
                dh.getQuiCach(),
                dh.getHieuBB(),
                dh.getKhachHang(),
                dh.getTlsx() != null ? BigDecimal.valueOf(dh.getTlsx()) : BigDecimal.ZERO,
                dh.getTrangThai() != null ? dh.getTrangThai().getValue() : "dang_xu_ly"
        );
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
