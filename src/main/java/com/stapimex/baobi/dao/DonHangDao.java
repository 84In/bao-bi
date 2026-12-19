package com.stapimex.baobi.dao;

import com.stapimex.baobi.mapper.DonHangMapper;
import com.stapimex.baobi.model.DonHang;
import com.stapimex.baobi.model.TrangThaiDonHang;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DonHangDao extends AbstractDao {

    private static final String BASE_COLUMNS = """
            id_don_hang, ten_hang, hieu_bao_bi, khach_hang, hop_dong,
            qui_trinh, qui_cach, size, ngay_haccp, truy_xuat,
            apsx, tlsx, chung_nhan, thoi_gian_hoan_thanh, ghi_chu,
            trang_thai, ngay_tao, nguoi_cap_nhat, thoi_gian_cap_nhat
            """;

    private static final String INSERT_SQL = """
            INSERT INTO don_hang_hop_dong (
                ten_hang, hieu_bao_bi, khach_hang, hop_dong,
                qui_trinh, qui_cach, size, ngay_haccp, truy_xuat,
                apsx, tlsx, chung_nhan, thoi_gian_hoan_thanh,
                ghi_chu, trang_thai, nguoi_cap_nhat
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE don_hang_hop_dong SET
                ten_hang = ?, hieu_bao_bi = ?, khach_hang = ?, hop_dong = ?,
                qui_trinh = ?, qui_cach = ?, size = ?, ngay_haccp = ?, truy_xuat = ?,
                apsx = ?, tlsx = ?, chung_nhan = ?, thoi_gian_hoan_thanh = ?,
                ghi_chu = ?, trang_thai = COALESCE(?, trang_thai), nguoi_cap_nhat = ?
            WHERE id_don_hang = ?
            """;

    private final DonHangMapper mapper = new DonHangMapper();

    // ==================== ĐỌC DỮ LIỆU ====================

    public List<DonHang> findAll() {
        String sql = "SELECT " + BASE_COLUMNS
                + " FROM don_hang_hop_dong ORDER BY id_don_hang DESC";
        return queryList(sql, mapper);
    }

    public Optional<DonHang> findById(long idDonHang) {
        String sql = "SELECT " + BASE_COLUMNS
                + " FROM don_hang_hop_dong WHERE id_don_hang = ?";
        return queryOne(sql, mapper, idDonHang);
    }

    /**
     * Tìm theo bộ khóa (hop_dong, ten_hang, size).
     */
    public Optional<DonHang> findByKey(String hopDong, String tenHang, String size) {
        String sql = "SELECT " + BASE_COLUMNS
                + " FROM don_hang_hop_dong"
                + " WHERE hop_dong = ? AND ten_hang = ? AND size = ?";
        return queryOne(sql, mapper, hopDong, tenHang, size);
    }

    /**
     * Tìm kiếm đa điều kiện; truyền null hoặc chuỗi rỗng để bỏ qua điều kiện đó.
     */
    public List<DonHang> search(String keyword, String khachHang, TrangThaiDonHang trangThai) {
        StringBuilder sql = new StringBuilder("SELECT ").append(BASE_COLUMNS)
                .append(" FROM don_hang_hop_dong WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim().toLowerCase() + "%";
            sql.append("""
                     AND (LOWER(COALESCE(hop_dong, '')) LIKE ?
                       OR LOWER(COALESCE(ten_hang, '')) LIKE ?
                       OR LOWER(COALESCE(hieu_bao_bi, '')) LIKE ?
                       OR LOWER(COALESCE(khach_hang, '')) LIKE ?
                       OR LOWER(COALESCE(qui_cach, '')) LIKE ?
                       OR LOWER(COALESCE(size, '')) LIKE ?
                       OR LOWER(COALESCE(ngay_haccp, '')) LIKE ?
                       OR LOWER(COALESCE(truy_xuat, '')) LIKE ?
                       OR LOWER(COALESCE(ghi_chu, '')) LIKE ?)
                    """);
            for (int i = 0; i < 9; i++) {
                params.add(like);
            }
        }

        if (khachHang != null && !khachHang.isBlank()) {
            sql.append(" AND khach_hang = ?");
            params.add(khachHang.trim());
        }

        if (trangThai != null) {
            sql.append(" AND trang_thai = ?");
            params.add(trangThai.getValue());
        }

        sql.append(" ORDER BY id_don_hang DESC");
        return queryList(sql.toString(), mapper, params.toArray());
    }

    public List<String> findAllKhachHang() {
        String sql = """
                SELECT DISTINCT TRIM(khach_hang) AS kh
                FROM don_hang_hop_dong
                WHERE khach_hang IS NOT NULL AND TRIM(khach_hang) <> ''
                ORDER BY kh ASC
                """;
        return queryList(sql, rs -> rs.getString("kh"));
    }

    public boolean existsByKey(String hopDong, String tenHang, String size, Long excludeId) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*) FROM don_hang_hop_dong
                WHERE hop_dong = ? AND ten_hang = ? AND size = ?
                """);
        List<Object> params = new ArrayList<>(List.of(hopDong, tenHang, size));
        if (excludeId != null) {
            sql.append(" AND id_don_hang <> ?");
            params.add(excludeId);
        }
        return queryCount(sql.toString(), params.toArray()) > 0;
    }

    public long countAll() {
        return queryCount("SELECT COUNT(*) FROM don_hang_hop_dong");
    }

    public long countByTrangThai(TrangThaiDonHang trangThai) {
        return queryCount("SELECT COUNT(*) FROM don_hang_hop_dong WHERE trang_thai = ?", trangThai.getValue());
    }

    public Optional<TrangThaiDonHang> findTrangThaiById(long idDonHang) {
        String sql = "SELECT trang_thai FROM don_hang_hop_dong WHERE id_don_hang = ?";
        return queryOne(sql, rs -> TrangThaiDonHang.fromValue(rs.getString("trang_thai")), idDonHang);
    }

    // ==================== GHI DỮ LIỆU ====================

    public long insert(DonHang dh) {
        BigDecimal tlsx = dh.getTlsx() == null ? BigDecimal.ZERO : BigDecimal.valueOf(dh.getTlsx());
        TrangThaiDonHang tt = dh.getTrangThai() == null ? TrangThaiDonHang.DANG_XU_LY : dh.getTrangThai();
        long newId = executeInsertAndGetKey(INSERT_SQL,
                dh.getTenHang(),
                dh.getHieuBB(),
                dh.getKhachHang(),
                dh.getHopDong(),
                dh.getQuiTrinh(),
                dh.getQuiCach(),
                dh.getSize(),
                dh.getNgayHACCP(),
                dh.getTruyXuat(),
                dh.getApsx(),
                tlsx,
                dh.getChungNhan(),
                dh.getThoiGianHoanThanh(),
                dh.getGhiChu(),
                tt.getValue(),
                dh.getNguoiCapNhat()
        );
        dh.setIdDonHang(newId);
        return newId;
    }

    public long insert(Connection conn, DonHang dh) throws SQLException {
        BigDecimal tlsx = dh.getTlsx() == null ? BigDecimal.ZERO : BigDecimal.valueOf(dh.getTlsx());
        TrangThaiDonHang tt = dh.getTrangThai() == null ? TrangThaiDonHang.DANG_XU_LY : dh.getTrangThai();
        long newId = executeInsertAndGetKey(conn, INSERT_SQL,
                dh.getTenHang(),
                dh.getHieuBB(),
                dh.getKhachHang(),
                dh.getHopDong(),
                dh.getQuiTrinh(),
                dh.getQuiCach(),
                dh.getSize(),
                dh.getNgayHACCP(),
                dh.getTruyXuat(),
                dh.getApsx(),
                tlsx,
                dh.getChungNhan(),
                dh.getThoiGianHoanThanh(),
                dh.getGhiChu(),
                tt.getValue(),
                dh.getNguoiCapNhat()
        );
        dh.setIdDonHang(newId);
        return newId;
    }

    public int update(DonHang dh) {
        BigDecimal tlsx = dh.getTlsx() == null ? BigDecimal.ZERO : BigDecimal.valueOf(dh.getTlsx());
        String ttValue = dh.getTrangThai() == null ? null : dh.getTrangThai().getValue();
        return executeUpdate(UPDATE_SQL,
                dh.getTenHang(),
                dh.getHieuBB(),
                dh.getKhachHang(),
                dh.getHopDong(),
                dh.getQuiTrinh(),
                dh.getQuiCach(),
                dh.getSize(),
                dh.getNgayHACCP(),
                dh.getTruyXuat(),
                dh.getApsx(),
                tlsx,
                dh.getChungNhan(),
                dh.getThoiGianHoanThanh(),
                dh.getGhiChu(),
                ttValue,
                dh.getNguoiCapNhat(),
                dh.getIdDonHang()
        );
    }

    public int updateTrangThai(long idDonHang, TrangThaiDonHang trangThai, String nguoiCapNhat) {
        String sql = """
                UPDATE don_hang_hop_dong
                SET trang_thai = ?, nguoi_cap_nhat = ?
                WHERE id_don_hang = ?
                """;
        return executeUpdate(sql, trangThai.getValue(), nguoiCapNhat, idDonHang);
    }

    public int delete(long idDonHang) {
        return executeUpdate("DELETE FROM don_hang_hop_dong WHERE id_don_hang = ?", idDonHang);
    }

    // ==================== STORED PROCEDURE ====================

//    public void capNhatTrangThaiTuDong() {
//        callProcedure("{CALL sp_cap_nhat_trang_thai_don_hang()}");
//    }
}