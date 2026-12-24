package com.stapimex.baobi.dao;

import com.stapimex.baobi.config.DbConfigStore;
import com.stapimex.baobi.model.NguoiDung;
import com.stapimex.baobi.model.VaiTro;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class NguoiDungDaoTest {

    private NguoiDungDao dao;

    @BeforeEach
    void setUp() {
        DbConfigStore.applyToSystemProperties();
        dao = new NguoiDungDao();
    }

    @Test
    void testCreateDisableLoginSoftDeleteAndRestoreLifecycle() {
        Assumptions.assumeTrue(dao.existsNguoiDungTable(), "Bảng nguoi_dung không tồn tại trong DB test");
        Assumptions.assumeTrue(dao.ensureSoftDeleteSchema(), "DB test chưa hỗ trợ cột xóa mềm");

        List<VaiTro> roles = dao.findAllVaiTro();
        assertFalse(roles.isEmpty(), "Phải có ít nhất 1 vai trò trong bảng vai_tro");
        VaiTro staffRole = roles.stream()
                .filter(v -> "BAO_BI".equalsIgnoreCase(v.getMaVaiTro()))
                .findFirst()
                .orElse(roles.get(0));

        String suffix = String.valueOf(System.currentTimeMillis() % 1_000_000);
        String testMaNv = "TST" + suffix;
        String testUser = "test_user_" + suffix;

        NguoiDung u = new NguoiDung();
        u.setMaNhanVien(testMaNv);
        u.setHoTen("Người dùng kiểm thử");
        u.setTenDangNhap(testUser);
        u.setBoPhan("Tổ Bao bì");
        u.setIdVaiTro(staffRole.getIdVaiTro());
        u.setTrangThai("hoat_dong");
        u.setNguoiCapNhat("JUNIT_TEST");

        long newId = -1L;
        try {
            newId = dao.insert(u, "pass1234");
            assertTrue(newId > 0);
            assertTrue(dao.existsByMaNhanVien(testMaNv, null));
            assertTrue(dao.existsByTenDangNhap(testUser, null));

            // 1. Đăng nhập thành công khi đang hoạt động
            Optional<NguoiDung> authOk = dao.authenticate(testUser, "pass1234");
            assertTrue(authOk.isPresent(), "Người dùng mới hoạt động phải đăng nhập được");
            assertTrue(authOk.get().isHoatDong());

            // 2. Tắt khả năng đăng nhập
            assertEquals(1, dao.setLoginEnabled((int) newId, false, "JUNIT_TEST"));
            assertTrue(dao.authenticate(testUser, "pass1234").isEmpty(),
                    "Người dùng bị tắt đăng nhập không được phép đăng nhập");
            Optional<NguoiDung> locked = dao.findById((int) newId);
            assertTrue(locked.isPresent());
            assertTrue(locked.get().isTamKhoa());
            assertFalse(locked.get().isDaXoa());

            // 3. Bật lại đăng nhập
            assertEquals(1, dao.setLoginEnabled((int) newId, true, "JUNIT_TEST"));
            assertTrue(dao.authenticate(testUser, "pass1234").isPresent(),
                    "Người dùng sau khi bật lại phải đăng nhập được");

            // 4. Xóa mềm người dùng
            assertEquals(1, dao.softDelete((int) newId, "JUNIT_TEST"));
            assertTrue(dao.authenticate(testUser, "pass1234").isEmpty(),
                    "Người dùng đã xóa mềm không được phép đăng nhập");
            long finalId = newId;
            assertTrue(dao.findAll(false).stream().noneMatch(x -> x.getIdNguoiDung() == finalId),
                    "Danh sách hoạt động không được chứa người dùng đã xóa mềm");
            assertTrue(dao.findAll(true).stream().anyMatch(x -> x.getIdNguoiDung() == finalId && x.isDaXoa()),
                    "Danh sách đầy đủ vẫn phải giữ bản ghi xóa mềm");

            // 5. Khôi phục người dùng đã xóa mềm
            assertEquals(1, dao.restore((int) newId, "JUNIT_TEST"));
            assertTrue(dao.authenticate(testUser, "pass1234").isPresent(),
                    "Người dùng sau khi khôi phục phải đăng nhập lại được");
        } finally {
            if (newId > 0) {
                dao.executeUpdate("DELETE FROM nguoi_dung WHERE id_nguoi_dung = ?", newId);
            }
        }
    }
}
