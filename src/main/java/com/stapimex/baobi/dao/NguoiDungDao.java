package com.stapimex.baobi.dao;

import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.mapper.RowMapper;
import com.stapimex.baobi.model.NguoiDung;
import com.stapimex.baobi.model.UserSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class NguoiDungDao extends AbstractDao {

    private static final String BASE_SELECT = """
            SELECT nd.id_nguoi_dung, nd.ma_nhan_vien, nd.ho_ten, nd.ten_dang_nhap,
                   nd.mat_khau_hash, nd.bo_phan, nd.id_vai_tro, nd.trang_thai,
                   nd.lan_dang_nhap_cuoi, nd.ngay_tao, nd.nguoi_cap_nhat, nd.thoi_gian_cap_nhat,
                   vt.ma_vai_tro, vt.ten_vai_tro
            FROM nguoi_dung nd
            JOIN vai_tro vt ON vt.id_vai_tro = nd.id_vai_tro
            """;

    private static final RowMapper<NguoiDung> MAPPER = rs -> {
        NguoiDung u = new NguoiDung();
        u.setIdNguoiDung(rs.getInt("id_nguoi_dung"));
        u.setMaNhanVien(rs.getString("ma_nhan_vien"));
        u.setHoTen(rs.getString("ho_ten"));
        u.setTenDangNhap(rs.getString("ten_dang_nhap"));
        u.setMatKhauHash(rs.getString("mat_khau_hash"));
        u.setBoPhan(rs.getString("bo_phan"));
        u.setIdVaiTro(rs.getInt("id_vai_tro"));
        u.setMaVaiTro(rs.getString("ma_vai_tro"));
        u.setTenVaiTro(rs.getString("ten_vai_tro"));
        u.setTrangThai(rs.getString("trang_thai"));

        Timestamp lastLogin = rs.getTimestamp("lan_dang_nhap_cuoi");
        if (lastLogin != null) u.setLanDangNhapCuoi(lastLogin.toLocalDateTime());

        Timestamp created = rs.getTimestamp("ngay_tao");
        if (created != null) u.setNgayTao(created.toLocalDateTime());

        u.setNguoiCapNhat(rs.getString("nguoi_cap_nhat"));

        Timestamp updated = rs.getTimestamp("thoi_gian_cap_nhat");
        if (updated != null) u.setThoiGianCapNhat(updated.toLocalDateTime());
        return u;
    };

    // ==================== ĐỌC & XÁC THỰC ====================

    public List<NguoiDung> findAll() {
        return queryList(BASE_SELECT + " ORDER BY nd.ma_nhan_vien ASC", MAPPER);
    }

    public Optional<NguoiDung> findById(int idNguoiDung) {
        return queryOne(BASE_SELECT + " WHERE nd.id_nguoi_dung = ?", MAPPER, idNguoiDung);
    }

    public Optional<NguoiDung> findByLoginOrMaNv(String identifier) {
        String sql = BASE_SELECT + " WHERE nd.ten_dang_nhap = ? OR nd.ma_nhan_vien = ? LIMIT 1";
        return queryOne(sql, MAPPER, identifier, identifier);
    }

    public Optional<NguoiDung> authenticate(String identifier, String plainPassword) {
        Optional<NguoiDung> opt = findByLoginOrMaNv(identifier);
        if (opt.isEmpty()) {
            return Optional.empty();
        }
        NguoiDung user = opt.get();
        if (!user.isHoatDong()) {
            return Optional.empty();
        }
        String inputHash = sha256(plainPassword);
        if (user.getMatKhauHash() == null || !inputHash.equalsIgnoreCase(user.getMatKhauHash())) {
            return Optional.empty();
        }
        updateLastLogin(user.getIdNguoiDung());
        return Optional.of(user);
    }

    public Map<String, UserSession.Permission> findPermissionsByVaiTro(int idVaiTro) {
        String sql = """
                SELECT ma_chuc_nang, duoc_xem, duoc_them, duoc_sua, duoc_xoa, duoc_khoa_ca
                FROM phan_quyen_vai_tro
                WHERE id_vai_tro = ?
                """;
        Map<String, UserSession.Permission> map = new LinkedHashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idVaiTro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("ma_chuc_nang"), new UserSession.Permission(
                            rs.getInt("duoc_xem") == 1,
                            rs.getInt("duoc_them") == 1,
                            rs.getInt("duoc_sua") == 1,
                            rs.getInt("duoc_xoa") == 1,
                            rs.getInt("duoc_khoa_ca") == 1
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tải phân quyền vai trò id=" + idVaiTro, e);
        }
        return map;
    }

    public boolean existsNguoiDungTable() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(conn.getCatalog(), null, "nguoi_dung", new String[]{"TABLE"})) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    // ==================== GHI DỮ LIỆU ====================

    public long insert(NguoiDung user, String plainPassword) {
        String sql = """
                INSERT INTO nguoi_dung (
                    ma_nhan_vien, ho_ten, ten_dang_nhap, mat_khau_hash,
                    bo_phan, id_vai_tro, trang_thai, nguoi_cap_nhat
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        String status = (user.getTrangThai() == null || user.getTrangThai().isBlank())
                ? "hoat_dong" : user.getTrangThai();
        long newId = executeInsertAndGetKey(sql,
                user.getMaNhanVien(),
                user.getHoTen(),
                user.getTenDangNhap(),
                sha256(plainPassword),
                user.getBoPhan(),
                user.getIdVaiTro(),
                status,
                user.getNguoiCapNhat()
        );
        user.setIdNguoiDung((int) newId);
        return newId;
    }

    public int updateProfile(NguoiDung user) {
        String sql = """
                UPDATE nguoi_dung
                SET ma_nhan_vien = ?, ho_ten = ?, bo_phan = ?, id_vai_tro = ?,
                    trang_thai = ?, nguoi_cap_nhat = ?
                WHERE id_nguoi_dung = ?
                """;
        return executeUpdate(sql,
                user.getMaNhanVien(),
                user.getHoTen(),
                user.getBoPhan(),
                user.getIdVaiTro(),
                user.getTrangThai(),
                user.getNguoiCapNhat(),
                user.getIdNguoiDung()
        );
    }

    public int updatePassword(int idNguoiDung, String newPlainPassword, String nguoiCapNhat) {
        String sql = """
                UPDATE nguoi_dung
                SET mat_khau_hash = ?, nguoi_cap_nhat = ?
                WHERE id_nguoi_dung = ?
                """;
        return executeUpdate(sql, sha256(newPlainPassword), nguoiCapNhat, idNguoiDung);
    }

    public int updateTrangThai(int idNguoiDung, String trangThai, String nguoiCapNhat) {
        String sql = """
                UPDATE nguoi_dung
                SET trang_thai = ?, nguoi_cap_nhat = ?
                WHERE id_nguoi_dung = ?
                """;
        return executeUpdate(sql, trangThai, nguoiCapNhat, idNguoiDung);
    }

    public void updateLastLogin(int idNguoiDung) {
        executeUpdate("UPDATE nguoi_dung SET lan_dang_nhap_cuoi = NOW() WHERE id_nguoi_dung = ?", idNguoiDung);
    }

    public void logAuditLogin(String appUser, String maNhanVien, String status, String desc) {
        String sql = """
                INSERT INTO audit_logs (app_user, action_type, target_table, record_ref, action_desc, status)
                VALUES (?, 'LOGIN', 'nguoi_dung', ?, ?, ?)
                """;
        try {
            executeUpdate(sql, appUser, maNhanVien, desc, status);
        } catch (RuntimeException ignored) {
            // Bỏ qua nếu bảng audit_logs chưa tồn tại trên môi trường test
        }
    }

    public static String sha256(String plainText) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(plainText.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Không thể băm mật khẩu SHA-256", e);
        }
    }
}
