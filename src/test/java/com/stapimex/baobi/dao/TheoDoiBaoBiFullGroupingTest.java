package com.stapimex.baobi.dao;

import com.stapimex.baobi.config.DbConfigStore;
import com.stapimex.baobi.model.TheoDoiBaoBiFull;
import com.stapimex.baobi.view.TheoDoiBaoBiFullView;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class TheoDoiBaoBiFullGroupingTest {

    @Test
    void testNoSelectStarInAnyDaoSource() throws Exception {
        Pattern selectStar = Pattern.compile("(?i)SELECT\\s+\\*|SELECT\\s+[a-z0-9_]+\\.\\*");
        Path daoDir = Paths.get("src", "main", "java", "com", "stapimex", "baobi", "dao");
        try (var stream = Files.list(daoDir)) {
            List<Path> files = stream.filter(p -> p.toString().endsWith(".java")).toList();
            assertFalse(files.isEmpty());
            for (Path file : files) {
                String content = Files.readString(file);
                assertFalse(selectStar.matcher(content).find(),
                        "Phát hiện SELECT * trong DAO: " + file.getFileName());
            }
        }
    }

    @Test
    void testGroupRowsByContractCustomerProductBrandSpecSize() {
        TheoDoiBaoBiFull r1 = sample("26WOO033", "WOOLWORTHS", "RPD", "TBS", "10x1kg", "31/40", "VBBTH01");
        TheoDoiBaoBiFull r2 = sample("26WOO033", "WOOLWORTHS", "RPD", "TBS", "10x1kg", "31/40", "VBBPE02");
        TheoDoiBaoBiFull r3 = sample("26WOO033", "WOOLWORTHS", "RPD", "TBS", "10x1kg", "41/50", "VBBTH03");
        TheoDoiBaoBiFull r4 = sample("26WOO033", "WOOLWORTHS", "PTO", "TBS", "10x1kg", "31/40", "VBBTH04");
        TheoDoiBaoBiFull r5 = sample("26LAY006", "LAY'N LUCAS", "CPTO", "CHEFS CHOICE", "700GX10", "16/20", "VBBTH05");
        TheoDoiBaoBiFull r6 = sample("26LAY006", "LAY'N LUCAS", "CPTO", "CHEF'S SELECTED", "700GX10", "16/20", "VBBTH06");

        Map<String, List<TheoDoiBaoBiFull>> groups =
                TheoDoiBaoBiFullView.groupRowsByContractSpec(List.of(r1, r2, r3, r4, r5, r6));

        assertEquals(5, groups.size(), "Cùng 6 trường gom thành 1 nhóm; khác nhãn hiệu/size/tên hàng/HĐ tách nhóm riêng");
        List<TheoDoiBaoBiFull> g1 = groups.get(TheoDoiBaoBiFullView.buildGroupKey(r1));
        assertNotNull(g1);
        assertEquals(2, g1.size());
        assertEquals("VBBTH01", g1.get(0).getMaVatTu());
        assertEquals("VBBPE02", g1.get(1).getMaVatTu());

        assertNotEquals(
                TheoDoiBaoBiFullView.buildGroupKey(r5),
                TheoDoiBaoBiFullView.buildGroupKey(r6),
                "Khác nhãn hiệu bao bì phải là 2 nhóm riêng biệt"
        );
    }

    @Test
    void testDaoDirectAndViewSearchWorkWithoutSelectStar() {
        DbConfigStore.applyToSystemProperties();

        TheoDoiBaoBiFullDao directDao = new TheoDoiBaoBiFullDao();
        List<TheoDoiBaoBiFull> directRows = directDao.search(null, null, null, 50);
        assertNotNull(directRows);
        assertFalse(directRows.isEmpty(), "Direct query phải trả dữ liệu từ CSDL");

        // Kiểm tra thêm nhánh query view trực tiếp (explicit columns, không SELECT *)
        TheoDoiBaoBiFullDao viewOnlyDao = new TheoDoiBaoBiFullDao("view_bang_theo_doi_bao_bi_full");
        List<TheoDoiBaoBiFull> rows = viewOnlyDao.search(null, null, null, 20);
        assertNotNull(rows);
        assertFalse(rows.isEmpty());
    }

    @Test
    void testIncludesEmptyMaterialContractsAndPrioritizesNonCompletedFirst() {
        DbConfigStore.applyToSystemProperties();

        TheoDoiBaoBiFullDao dao = new TheoDoiBaoBiFullDao();
        List<TheoDoiBaoBiFull> allRows = dao.search(null, null, null, 0);
        assertFalse(allRows.isEmpty());

        // 1. Ưu tiên hiển thị HĐ chưa hoàn thành trước HĐ da_hoan_thanh
        boolean seenCompleted = false;
        for (TheoDoiBaoBiFull r : allRows) {
            boolean isCompleted = "da_hoan_thanh".equalsIgnoreCase(r.getTrangThai());
            if (isCompleted) {
                seenCompleted = true;
            } else {
                assertFalse(seenCompleted,
                        "Hợp đồng chưa hoàn thành phải luôn hiển thị trước hợp đồng da_hoan_thanh: " + r.getHopDong());
            }
        }

        // 2. Bao gồm cả hợp đồng chưa gắn vật tư (số nhóm khớp tổng đơn hàng có trong DB)
        DonHangDao donHangDao = new DonHangDao();
        long totalOrders = donHangDao.countAll();
        int totalGroups = TheoDoiBaoBiFullView.groupRowsByContractSpec(allRows).size();
        assertEquals(totalOrders, totalGroups,
                "Tổng số nhóm (bao gồm HĐ chưa có vật tư & phân tách theo nhãn) phải khớp tổng đơn hàng");

        // 3. Bộ lọc 'Chưa hoàn thành' không được trả về HĐ da_hoan_thanh
        List<TheoDoiBaoBiFull> activeRows = dao.search(null, null, TheoDoiBaoBiFullDao.FILTER_CHUA_HOAN_THANH, 0);
        assertTrue(activeRows.stream().noneMatch(r -> "da_hoan_thanh".equalsIgnoreCase(r.getTrangThai())),
                "Lọc 'Chưa hoàn thành' không được chứa hợp đồng đã hoàn thành");
    }

    private static TheoDoiBaoBiFull sample(
            String hd, String kh, String tenHang, String hieuBb, String qc, String size, String maVt
    ) {
        TheoDoiBaoBiFull r = new TheoDoiBaoBiFull();
        r.setHopDong(hd);
        r.setKhachHang(kh);
        r.setTenHang(tenHang);
        r.setHieuBaoBi(hieuBb);
        r.setQuiCach(qc);
        r.setSize(size);
        r.setMaVatTu(maVt);
        return r;
    }
}
