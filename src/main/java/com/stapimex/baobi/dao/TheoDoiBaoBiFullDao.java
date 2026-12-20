package com.stapimex.baobi.dao;

import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.model.TheoDoiBaoBiFull;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.*;

public class TheoDoiBaoBiFullDao extends AbstractDao {

    public static final String DEFAULT_VIEW_NAME = "view_bang_theo_doi_bao_bi_full";

    private final String viewName;

    public TheoDoiBaoBiFullDao() {
        this(DEFAULT_VIEW_NAME);
    }

    public TheoDoiBaoBiFullDao(String viewName) {
        this.viewName = (viewName == null || viewName.isBlank()) ? DEFAULT_VIEW_NAME : viewName.trim();
    }

    public List<TheoDoiBaoBiFull> search(
            String keyword,
            String khachHang,
            String trangThai,
            int limit
    ) {
        StringBuilder sql = new StringBuilder("SELECT * FROM `").append(viewName).append("` WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            sql.append("""
                     AND (
                        `1_ten_hang` LIKE ?
                        OR `2_hieu_bao_bi` LIKE ?
                        OR `4_hop_dong` LIKE ?
                        OR `18_ma_vat_tu` LIKE ?
                        OR `19_ten_vat_tu` LIKE ?
                    )
                    """);
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }

        if (khachHang != null && !khachHang.isBlank() && !"Tất cả".equalsIgnoreCase(khachHang)) {
            sql.append(" AND `3_khach_hang` = ?");
            params.add(khachHang.trim());
        }

        if (trangThai != null && !trangThai.isBlank() && !"Tất cả".equalsIgnoreCase(trangThai)) {
            sql.append(" AND `34_trang_thai` = ?");
            params.add(trangThai.trim());
        }

        sql.append(" ORDER BY `4_hop_dong` DESC, `1_ten_hang` ASC, `18_ma_vat_tu` ASC");
        if (limit > 0) {
            sql.append(" LIMIT ?");
            params.add(limit);
        }

        return queryList(sql.toString(), this::mapRow, params.toArray());
    }

    public Optional<TheoDoiBaoBiFull> findOneByKeys(long idDonHang, long idVatTu) {
        String sql = "SELECT * FROM `" + viewName + "` WHERE `id_don_hang` = ? AND `id_vat_tu` = ? LIMIT 1";
        List<TheoDoiBaoBiFull> rows = queryList(sql, this::mapRow, idDonHang, idVatTu);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public List<String> findDistinctKhachHang() {
        String sql = "SELECT DISTINCT `3_khach_hang` FROM `" + viewName
                + "` WHERE `3_khach_hang` IS NOT NULL AND `3_khach_hang` <> '' ORDER BY `3_khach_hang`";
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tải danh sách khách hàng từ " + viewName, e);
        }
        return list;
    }

    public List<String> findDistinctTrangThai() {
        String sql = "SELECT DISTINCT `34_trang_thai` FROM `" + viewName
                + "` WHERE `34_trang_thai` IS NOT NULL AND `34_trang_thai` <> '' ORDER BY `34_trang_thai`";
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tải danh sách trạng thái từ " + viewName, e);
        }
        return list;
    }

    private TheoDoiBaoBiFull mapRow(ResultSet rs) throws SQLException {
        Set<String> cols = readColumnLabels(rs);

        TheoDoiBaoBiFull row = new TheoDoiBaoBiFull();

        // Khóa & metadata phiên bản phục vụ lưu 5 ô và kiểm soát xung đột 3 chiều
        row.setIdDonHang(getLong(rs, cols, "id_don_hang"));
        row.setIdVatTu(getLong(rs, cols, "id_vat_tu"));
        row.setPbVersion(getLong(rs, cols, "pb_version", 1L));
        row.setPbUpdatedBy(emptyToNull(getString(rs, cols, "pb_updated_by")));
        row.setClVersion(getLong(rs, cols, "cl_version", 0L));
        row.setClUpdatedBy(emptyToNull(getString(rs, cols, "cl_updated_by")));

        row.setTenHang(getString(rs, cols, "1_ten_hang"));
        row.setHieuBaoBi(getString(rs, cols, "2_hieu_bao_bi"));
        row.setKhachHang(getString(rs, cols, "3_khach_hang"));
        row.setHopDong(getString(rs, cols, "4_hop_dong"));
        row.setQuiCach(getString(rs, cols, "5_qui_cach"));
        row.setSize(getString(rs, cols, "6_size"));
        row.setApsx(getDecimal(rs, cols, "7_apsx"));
        row.setTlsx(getDecimal(rs, cols, "8_tlsx"));

        row.setDot1Ngay(getDateText(rs, cols, "9_dot_1_ngay"));
        row.setDot1SoLuong(getDecimal(rs, cols, "9_dot_1_so_luong"));
        row.setDot2Ngay(getDateText(rs, cols, "9_dot_2_ngay"));
        row.setDot2SoLuong(getDecimal(rs, cols, "9_dot_2_so_luong"));
        row.setDot3Ngay(getDateText(rs, cols, "9_dot_3_ngay"));
        row.setDot3SoLuong(getDecimal(rs, cols, "9_dot_3_so_luong"));

        row.setTonRaKiem(getDecimal(rs, cols, "10_ton_ra_kiem"));
        row.setNhap(getDecimal(rs, cols, "11_nhap"));
        row.setXuat(getDecimal(rs, cols, "12_xuat"));
        row.setSlChuyenAnPhu(getDecimal(rs, cols, "13_sl_chuyen_an_phu"));
        row.setSlThungCanBaoGoiThem(getDecimal(rs, cols, "14_sl_thung_can_bao_goi_them"));
        row.setSlThungCanNhanThem(getDecimal(rs, cols, "15_sl_thung_can_nhan_them"));
        row.setChungNhan(getString(rs, cols, "16_chung_nhan"));
        row.setThoiGianHoanThanh(getDateText(rs, cols, "17_thoi_gian_hoan_thanh"));

        row.setMaVatTu(getString(rs, cols, "18_ma_vat_tu"));
        row.setTenVatTu(getString(rs, cols, "19_ten_vat_tu"));
        row.setDvt(getString(rs, cols, "20_dvt"));
        row.setSoLuongTheoDinhMuc(getDecimal(rs, cols, "21_so_luong_theo_dinh_muc"));
        row.setSoLuongLanhTheoHd(getDecimal(rs, cols, "22_so_luong_lanh_theo_hd"));
        row.setTonNgam(getDecimal(rs, cols, "23_ton_ngam"));
        row.setSlPhanBoMoi(getDecimal(rs, cols, "24_sl_phan_bo_moi"));
        row.setSlPhanBo(getDecimal(rs, cols, "25_sl_phan_bo"));
        row.setLxh(getDecimal(rs, cols, "26_lxh"));
        row.setTbb(getDecimal(rs, cols, "27_tbb"));
        row.setKhPhanBo(getDecimal(rs, cols, "28_kh_phan_bo"));
        row.setTongSlGoiYLanhBb(getDecimal(rs, cols, "29_tong_sl_goi_y_lanh_bb"));
        row.setSoLuongCanLay(getDecimal(rs, cols, "30_so_luong_can_lay"));
        row.setLoaiPhieu(getString(rs, cols, "31_loai_phieu"));
        row.setChuaThayBaoBi(getString(rs, cols, "32_chua_thay_bao_bi"));
        row.setGhiChu(getString(rs, cols, "33_ghi_chu"));
        row.setTrangThai(getString(rs, cols, "34_trang_thai"));
        row.setTonKhoVatTu(getDecimal(rs, cols, "35_ton_kho_vat_tu"));
        row.setTonKhoTong(getDecimal(rs, cols, "36_ton_kho_tong"));
        return row;
    }

    private Set<String> readColumnLabels(ResultSet rs) throws SQLException {
        var meta = rs.getMetaData();
        Set<String> cols = new LinkedHashSet<>();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            cols.add(meta.getColumnLabel(i));
        }
        return cols;
    }

    private long getLong(ResultSet rs, Set<String> cols, String label) throws SQLException {
        return getLong(rs, cols, label, 0L);
    }

    private long getLong(ResultSet rs, Set<String> cols, String label, long defaultVal) throws SQLException {
        if (!cols.contains(label)) {
            return defaultVal;
        }
        Object val = rs.getObject(label);
        if (val == null) {
            return defaultVal;
        }
        if (val instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(val.toString().trim());
        } catch (NumberFormatException ex) {
            return defaultVal;
        }
    }

    private String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private String getString(ResultSet rs, Set<String> cols, String label) throws SQLException {
        return cols.contains(label) ? rs.getString(label) : null;
    }

    private BigDecimal getDecimal(ResultSet rs, Set<String> cols, String label) throws SQLException {
        if (!cols.contains(label)) {
            return null;
        }
        Object val = rs.getObject(label);
        if (val == null) {
            return null;
        }
        if (val instanceof BigDecimal bd) {
            return bd;
        }
        if (val instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }

        String raw = val.toString().trim();
        if (raw.isEmpty() || "-".equals(raw) || "N/A".equalsIgnoreCase(raw)) {
            return null;
        }

        // Xử lý định dạng số có dấu phẩy ngăn cách hàng nghìn (vd: "1,234.50") hoặc dấu phẩy thập phân
        String normalized = raw.replace(" ", "");
        if (normalized.contains(",") && normalized.contains(".")) {
            normalized = normalized.replace(",", "");
        } else if (normalized.contains(",")) {
            // Nếu chỉ có dấu phẩy, kiểm tra xem là thập phân hay hàng nghìn
            if (normalized.matches("^-?\\d+,\\d{1,4}$")) {
                normalized = normalized.replace(",", ".");
            } else {
                normalized = normalized.replace(",", "");
            }
        }

        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private LocalDate getDate(ResultSet rs, Set<String> cols, String label) throws SQLException {
        if (!cols.contains(label)) {
            return null;
        }
        Object val = rs.getObject(label);
        if (val == null) {
            return null;
        }
        if (val instanceof LocalDate ld) {
            return ld;
        }
        if (val instanceof Date d) {
            return d.toLocalDate();
        }
        if (val instanceof Timestamp ts) {
            return ts.toLocalDateTime().toLocalDate();
        }
        return LocalDate.parse(val.toString().substring(0, 10));
    }

    private static final java.time.format.DateTimeFormatter VN_DATE_FMT =
            java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private String getDateText(ResultSet rs, Set<String> cols, String label) throws SQLException {
        if (!cols.contains(label)) {
            return null;
        }
        Object val = rs.getObject(label);
        if (val == null) {
            return null;
        }
        if (val instanceof LocalDate ld) {
            return VN_DATE_FMT.format(ld);
        }
        if (val instanceof java.sql.Date d) {
            return VN_DATE_FMT.format(d.toLocalDate());
        }
        if (val instanceof java.sql.Timestamp ts) {
            return VN_DATE_FMT.format(ts.toLocalDateTime().toLocalDate());
        }
        return val.toString().trim();
    }

    public Map<String, BigDecimal> findQuyDoiBocPeMap() {
        String sql = "SELECT UPPER(TRIM(`ma_vat_tu`)) AS ma_vt, `he_so_quy_doi` "
                + "FROM `danh_muc_quy_doi_boc_pe` WHERE `he_so_quy_doi` > 0";
        Map<String, BigDecimal> map = new java.util.HashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String ma = rs.getString("ma_vt");
                BigDecimal hs = rs.getBigDecimal("he_so_quy_doi");
                if (ma != null && !ma.isBlank() && hs != null && hs.compareTo(BigDecimal.ZERO) > 0) {
                    map.put(ma, hs);
                }
            }
        } catch (SQLException e) {
            // Nếu môi trường chưa có bảng quy đổi thì trả map rỗng để không chặn bảng 36 cột
            return map;
        }
        return map;
    }
}
