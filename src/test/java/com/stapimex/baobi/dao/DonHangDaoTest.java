package com.stapimex.baobi.dao;

import com.stapimex.baobi.model.DonHang;
import com.stapimex.baobi.model.TrangThaiDonHang;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DonHangDaoTest {

    private DonHangDao dao;

    @BeforeEach
    void setUp() {
        dao = new DonHangDao();
    }

    @Test
    @DisplayName("Đếm tổng đơn hàng và in 5 đơn đầu tiên")
    void testCountAllAndFindAll() {
        long tongDon = dao.countAll();
        List<DonHang> danhSach = dao.findAll();

        System.out.println("Tổng đơn: " + tongDon);
        danhSach.stream().limit(5).forEach(d ->
                System.out.println(d.getIdDonHang() + " | " + d.getHopDong()
                        + " | " + d.getTenHang() + " | " + d.getSize()));

        assertTrue(tongDon >= 0, "Tổng số đơn không được âm");
        assertEquals(tongDon, danhSach.size(),
                "Kết quả countAll() phải khớp với số lượng dòng trả về từ findAll()");
    }

    @Test
    @DisplayName("Kiểm tra findById, existsByKey và danh sách khách hàng (chỉ đọc)")
    void testReadMethods() {
        List<DonHang> danhSach = dao.findAll();
        Assumptions.assumeFalse(danhSach.isEmpty(), "Bảng don_hang_hop_dong đang trống");

        DonHang first = danhSach.get(0);
        assertNotNull(first.getIdDonHang());

        Optional<DonHang> found = dao.findById(first.getIdDonHang());
        assertTrue(found.isPresent(), "Phải tìm thấy đơn hàng theo ID vừa lấy");
        assertEquals(first.getHopDong(), found.get().getHopDong());

        if (first.getHopDong() != null && first.getTenHang() != null && first.getSize() != null) {
            assertTrue(dao.existsByKey(first.getHopDong(), first.getTenHang(), first.getSize(), null),
                    "Bộ khóa (hop_dong, ten_hang, size) phải tồn tại");
            assertFalse(dao.existsByKey(first.getHopDong(), first.getTenHang(), first.getSize(),
                    first.getIdDonHang()), "Loại trừ chính ID hiện tại thì không được báo trùng");
        }

        List<String> khachHangs = dao.findAllKhachHang();
        assertNotNull(khachHangs);
        System.out.println("Số khách hàng duy nhất: " + khachHangs.size());
    }

    @Test
    @Disabled("Bỏ @Disabled khi muốn test thêm/sửa/xóa trên DB thật (có tự dọn dữ liệu trong finally)")
    @DisplayName("Kiểm tra CRUD: insert -> findById -> update -> delete")
    void testCrudLifecycle() {
        String testHopDong = "TEST_HD_" + System.currentTimeMillis();

        DonHang dh = new DonHang();
        dh.setHopDong(testHopDong);
        dh.setTenHang("RPD_TEST");
        dh.setSize("31/40");
        dh.setHieuBB("TEST_BB");
        dh.setKhachHang("TEST_KH");
        dh.setTlsx(100);
        dh.setThoiGianHoanThanh(LocalDate.now().plusDays(7));
        dh.setGhiChu("Bản ghi JUnit test");
        dh.setNguoiCapNhat("JUNIT_TEST");

        long newId = -1L;
        try {
            newId = dao.insert(dh);
            assertTrue(newId > 0, "insert() phải trả về ID tự tăng lớn hơn 0");

            Optional<DonHang> inserted = dao.findById(newId);
            assertTrue(inserted.isPresent());
            assertEquals(100, inserted.get().getTlsx());

            dh.setTlsx(250);
            dh.setGhiChu("Đã cập nhật");
            assertEquals(1, dao.update(dh));

            assertEquals(1, dao.updateTrangThai(newId, TrangThaiDonHang.DA_HOAN_THANH, "JUNIT_TEST"));
            assertEquals(Optional.of("da_hoan_thanh"), dao.findTrangThaiById(newId));
        } finally {
            if (newId > 0) {
                dao.delete(newId);
            }
        }
    }
}