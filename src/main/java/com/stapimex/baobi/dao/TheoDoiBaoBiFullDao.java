package com.stapimex.baobi.dao;

import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.model.TheoDoiBaoBiFull;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class TheoDoiBaoBiFullDao extends AbstractDao {

    public static final String FILTER_CHUA_HOAN_THANH = "Đang xử lý & Tạm ngưng";
    public static final String DEFAULT_VIEW_NAME = "view_bang_theo_doi_bao_bi_full";

    private static final DateTimeFormatter VN_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern DECIMAL_COMMA_PATTERN = Pattern.compile("^-?\\d+,\\d{1,4}$");

    private static final List<String> VIEW_KNOWN_COLUMNS = List.of(
            "id_don_hang", "id_vat_tu",
            "pb_version", "pb_updated_by", "cl_version", "cl_updated_by",
            "1_ten_hang", "2_hieu_bao_bi", "3_khach_hang", "4_hop_dong", "5_qui_cach", "6_size",
            "7_apsx", "8_tlsx",
            "9_dot_1_ngay", "9_dot_1_so_luong", "9_dot_2_ngay", "9_dot_2_so_luong",
            "9_dot_3_ngay", "9_dot_3_so_luong",
            "10_ton_ra_kiem", "11_nhap", "12_xuat", "13_sl_chuyen_an_phu",
            "14_sl_thung_can_bao_goi_them", "15_sl_thung_can_nhan_them",
            "16_chung_nhan", "17_thoi_gian_hoan_thanh",
            "18_ma_vat_tu", "19_ten_vat_tu", "20_dvt",
            "21_so_luong_theo_dinh_muc", "22_so_luong_lanh_theo_hd",
            "23_ton_ngam", "24_sl_phan_bo_moi", "25_sl_phan_bo",
            "26_lxh", "27_tbb", "28_kh_phan_bo", "29_tong_sl_goi_y_lanh_bb",
            "30_so_luong_can_lay", "31_loai_phieu", "32_chua_thay_bao_bi",
            "33_ghi_chu", "34_trang_thai", "35_ton_kho_vat_tu", "36_ton_kho_tong"
    );

    private static final String DEFAULT_VIEW_SELECT_COLUMNS = String.join(", ",
            VIEW_KNOWN_COLUMNS.stream().map(c -> "`" + c + "`").toList());

    private static final Map<String, SchemaCapabilities> CAPABILITY_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, String> VIEW_SELECT_CACHE = new ConcurrentHashMap<>();

    private final String viewName;
    private final boolean useDirectQueryPreferred;

    private record SchemaCapabilities(
            boolean directTablesReady,
            boolean pbHasVersion,
            boolean pbHasUpdatedBy,
            boolean clHasVersion,
            boolean clHasUpdatedBy
    ) {}

    public TheoDoiBaoBiFullDao() {
        this(DEFAULT_VIEW_NAME);
    }

    public TheoDoiBaoBiFullDao(String viewName) {
        this.viewName = (viewName == null || viewName.isBlank()) ? DEFAULT_VIEW_NAME : viewName.trim();
        this.useDirectQueryPreferred = DEFAULT_VIEW_NAME.equalsIgnoreCase(this.viewName);
    }

    public List<TheoDoiBaoBiFull> search(
            String keyword,
            String khachHang,
            String trangThai,
            int limit
    ) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (useDirectQueryPreferred) {
                SchemaCapabilities caps = resolveCapabilities(conn);
                if (caps.directTablesReady()) {
                    try {
                        return searchDirect(conn, caps, keyword, khachHang, trangThai, limit);
                    } catch (SQLException directEx) {
                        // Fallback về view nếu môi trường có cấu trúc khác
                        return searchFromView(conn, keyword, khachHang, trangThai, limit);
                    }
                }
            }
            return searchFromView(conn, keyword, khachHang, trangThai, limit);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn danh sách: " + e.getMessage(), e);
        }
    }

    public Optional<TheoDoiBaoBiFull> findOneByKeys(long idDonHang, long idVatTu) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return findOneByKeys(conn, idDonHang, idVatTu);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn dòng theo dõi bao bì: " + e.getMessage(), e);
        }
    }

    public Optional<TheoDoiBaoBiFull> findOneByKeys(Connection conn, long idDonHang, long idVatTu)
            throws SQLException {
        if (idDonHang <= 0 || idVatTu <= 0) {
            return Optional.empty();
        }
        if (useDirectQueryPreferred) {
            SchemaCapabilities caps = resolveCapabilities(conn);
            if (caps.directTablesReady()) {
                try {
                    return findOneDirect(conn, caps, idDonHang, idVatTu);
                } catch (SQLException ignored) {
                    // Fallback về view bên dưới
                }
            }
        }
        String sql = "SELECT " + resolveViewSelectColumns(conn) + " FROM `" + viewName
                + "` WHERE `id_don_hang` = ? AND `id_vat_tu` = ? LIMIT 1";
        List<TheoDoiBaoBiFull> rows = executeMappedQuery(conn, sql, idDonHang, idVatTu);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    /**
     * Lấy bản ghi mới nhất trực tiếp từ CSDL trước khi mở form chỉnh sửa.
     * Tự động dò khóa (id_don_hang, id_vat_tu) nếu bản ghi hiện tại chưa có khóa.
     */
    public Optional<TheoDoiBaoBiFull> findFreshRow(TheoDoiBaoBiFull row) {
        if (row == null) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            long idDonHang = row.getIdDonHang();
            long idVatTu = row.getIdVatTu();

            if (idDonHang <= 0 || idVatTu <= 0) {
                long[] resolved = resolveKeysFromRow(conn, row);
                if (resolved != null) {
                    idDonHang = resolved[0];
                    idVatTu = resolved[1];
                }
            }

            if (idDonHang > 0 && idVatTu > 0) {
                return findOneByKeys(conn, idDonHang, idVatTu);
            }

            // Fallback cuối cùng nếu không xác định được khóa số: truy vấn theo hợp đồng + mã vật tư trên view
            if (notBlank(row.getHopDong()) && notBlank(row.getMaVatTu())) {
                StringBuilder sql = new StringBuilder("SELECT ")
                        .append(resolveViewSelectColumns(conn))
                        .append(" FROM `").append(viewName)
                        .append("` WHERE `4_hop_dong` = ? AND `18_ma_vat_tu` = ?");
                List<Object> params = new ArrayList<>();
                params.add(row.getHopDong());
                params.add(row.getMaVatTu());
                if (notBlank(row.getTenHang())) {
                    sql.append(" AND `1_ten_hang` = ?");
                    params.add(row.getTenHang());
                }
                if (notBlank(row.getSize())) {
                    sql.append(" AND `6_size` = ?");
                    params.add(row.getSize());
                }
                sql.append(" LIMIT 1");
                List<TheoDoiBaoBiFull> rows = executeMappedQuery(conn, sql.toString(), params.toArray());
                if (!rows.isEmpty()) {
                    return Optional.of(rows.get(0));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tải dữ liệu mới từ CSDL: " + e.getMessage(), e);
        }
    }

    public List<String> findDistinctKhachHang() {
        if (useDirectQueryPreferred) {
            String directSql = """
                    SELECT DISTINCT TRIM(khach_hang) AS kh
                    FROM don_hang_hop_dong
                    WHERE khach_hang IS NOT NULL AND TRIM(khach_hang) <> ''
                    ORDER BY kh ASC
                    """;
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(directSql);
                 ResultSet rs = ps.executeQuery()) {
                List<String> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(rs.getString(1));
                }
                return list;
            } catch (SQLException ignored) {
                // Fallback về view nếu bảng don_hang_hop_dong không khả dụng
            }
        }
        String sql = "SELECT DISTINCT `3_khach_hang` FROM `" + viewName
                + "` WHERE `3_khach_hang` IS NOT NULL AND `3_khach_hang` <> '' ORDER BY `3_khach_hang`";
        return queryDistinctStrings(sql, "Lỗi tải danh sách khách hàng từ " + viewName);
    }

    public List<String> findDistinctTrangThai() {
        if (useDirectQueryPreferred) {
            String directSql = """
                    SELECT DISTINCT TRIM(trang_thai) AS tt
                    FROM don_hang_hop_dong
                    WHERE trang_thai IS NOT NULL AND TRIM(trang_thai) <> ''
                    ORDER BY tt ASC
                    """;
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(directSql);
                 ResultSet rs = ps.executeQuery()) {
                List<String> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(rs.getString(1));
                }
                return list;
            } catch (SQLException ignored) {
                // Fallback về view
            }
        }
        String sql = "SELECT DISTINCT `34_trang_thai` FROM `" + viewName
                + "` WHERE `34_trang_thai` IS NOT NULL AND `34_trang_thai` <> '' ORDER BY `34_trang_thai`";
        return queryDistinctStrings(sql, "Lỗi tải danh sách trạng thái từ " + viewName);
    }

    public Map<String, BigDecimal> findQuyDoiBocPeMap() {
        String sql = "SELECT UPPER(TRIM(`ma_vat_tu`)) AS ma_vt, `he_so_quy_doi` "
                + "FROM `danh_muc_quy_doi_boc_pe` WHERE `he_so_quy_doi` > 0";
        Map<String, BigDecimal> map = new HashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String ma = rs.getString(1);
                BigDecimal hs = rs.getBigDecimal(2);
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

    // ==================== TRUY VẤN TRỰC TIẾP TỐI ƯU ====================

    private List<TheoDoiBaoBiFull> searchDirect(
            Connection conn,
            SchemaCapabilities caps,
            String keyword,
            String khachHang,
            String trangThai,
            int limit
    ) throws SQLException {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            String[] tokens = keyword.trim().split("\\s+");
            for (String token : tokens) {
                String like = "%" + token + "%";
                where.append("""
                         AND (
                            o.ten_hang LIKE ?
                            OR o.hieu_bao_bi LIKE ?
                            OR o.hop_dong LIKE ?
                            OR o.size LIKE ?
                            OR o.qui_cach LIKE ?
                            OR o.khach_hang LIKE ?
                            OR m.ma_vat_tu LIKE ?
                            OR m.ten_vat_tu LIKE ?
                        )
                        """);
                for (int i = 0; i < 8; i++) {
                    params.add(like);
                }
            }
        }

        if (khachHang != null && !khachHang.isBlank() && !"Tất cả".equalsIgnoreCase(khachHang)) {
            where.append(" AND o.khach_hang = ?");
            params.add(khachHang.trim());
        }

        if (trangThai != null && !trangThai.isBlank() && !"Tất cả".equalsIgnoreCase(trangThai)) {
            if (isNonCompletedFilter(trangThai)) {
                where.append(" AND COALESCE(o.trang_thai, '') <> 'da_hoan_thanh'");
            } else {
                where.append(" AND o.trang_thai = ?");
                params.add(trangThai.trim());
            }
        }

        boolean hasFilter = (keyword != null && !keyword.isBlank())
                || (khachHang != null && !khachHang.isBlank() && !"Tất cả".equalsIgnoreCase(khachHang))
                || (trangThai != null && !trangThai.isBlank() && !"Tất cả".equalsIgnoreCase(trangThai));
        boolean scopedAgg = limit > 0 || hasFilter;

        String pbExtraCols = (caps.pbHasVersion() ? "COALESCE(pb.version, 1) AS pb_version, " : "")
                + (caps.pbHasUpdatedBy() ? "pb.updated_by AS pb_updated_by, " : "");
        String clExtraSelect = (caps.clHasVersion() ? "COALESCE(cl.cl_version, 0) AS cl_version, " : "")
                + (caps.clHasUpdatedBy() ? "cl.cl_updated_by AS cl_updated_by, " : "");
        String clExtraAgg = (caps.clHasVersion() ? ", MAX(version) AS cl_version" : "")
                + (caps.clHasUpdatedBy() ? ", MAX(updated_by) AS cl_updated_by" : "");

        String priorityOrderO = " ORDER BY CASE WHEN o.trang_thai = 'da_hoan_thanh' THEN 1 ELSE 0 END ASC,"
                + " CASE WHEN o.trang_thai = 'dang_xu_ly' THEN 0 WHEN o.trang_thai = 'tam_ngung' THEN 1 ELSE 2 END ASC,"
                + " o.hop_dong DESC, o.khach_hang ASC, o.ten_hang ASC, o.hieu_bao_bi ASC, o.qui_cach ASC, o.size ASC,"
                + " COALESCE(m.ma_vat_tu, '') ASC";
        String priorityOrderB = " ORDER BY CASE WHEN b.trang_thai = 'da_hoan_thanh' THEN 1 ELSE 0 END ASC,"
                + " CASE WHEN b.trang_thai = 'dang_xu_ly' THEN 0 WHEN b.trang_thai = 'tam_ngung' THEN 1 ELSE 2 END ASC,"
                + " b.hop_dong DESC, b.khach_hang ASC, b.ten_hang ASC, b.hieu_bao_bi ASC, b.qui_cach ASC, b.size ASC,"
                + " COALESCE(b.ma_vat_tu, '') ASC";

        String sql;
        if (scopedAgg) {
            String innerOrderAndLimit = "";
            if (limit > 0) {
                innerOrderAndLimit = priorityOrderO + " LIMIT ?";
                params.add(limit);
            }
            String aggFilter = " WHERE id_don_hang IN (SELECT id_don_hang FROM base_rows)";
            sql = "WITH base_rows AS ("
                    + " SELECT o.id_don_hang, m.id_vat_tu,"
                    + "        o.ten_hang, o.hieu_bao_bi, o.khach_hang, o.hop_dong,"
                    + "        o.qui_cach, o.size, o.apsx, o.tlsx, o.chung_nhan,"
                    + "        o.thoi_gian_hoan_thanh, o.trang_thai,"
                    + "        m.ma_vat_tu, m.ten_vat_tu, m.dvt"
                    + " FROM don_hang_hop_dong o"
                    + " LEFT JOIN ("
                    + "     SELECT id_don_hang, id_vat_tu FROM phan_bo_vat_tu_chi_tiet"
                    + "     UNION"
                    + "     SELECT id_don_hang, id_vat_tu FROM nhat_ky_chuyen_kho_bao_bi"
                    + " ) dh_vt ON dh_vt.id_don_hang = o.id_don_hang"
                    + " LEFT JOIN danh_muc_vat_tu m ON m.id_vat_tu = dh_vt.id_vat_tu"
                    + where
                    + innerOrderAndLimit
                    + ") "
                    + buildSelectColumns("b", "b", pbExtraCols, clExtraSelect)
                    + "FROM base_rows b "
                    + buildDirectDetailJoins("b", "b", aggFilter, clExtraAgg)
                    + priorityOrderB;
        } else {
            // Tải toàn bộ không lọc: gồm cả hợp đồng chưa gắn vật tư, ưu tiên HĐ chưa hoàn thành lên đầu
            sql = buildSelectColumns("o", "m", pbExtraCols, clExtraSelect)
                    + "FROM don_hang_hop_dong o "
                    + "LEFT JOIN ("
                    + "  SELECT id_don_hang, id_vat_tu FROM phan_bo_vat_tu_chi_tiet"
                    + "  UNION"
                    + "  SELECT id_don_hang, id_vat_tu FROM nhat_ky_chuyen_kho_bao_bi"
                    + ") dh_vt ON dh_vt.id_don_hang = o.id_don_hang "
                    + "LEFT JOIN danh_muc_vat_tu m ON m.id_vat_tu = dh_vt.id_vat_tu "
                    + buildDirectDetailJoins("o", "m", "", clExtraAgg)
                    + priorityOrderO;
        }

        return executeMappedQuery(conn, sql, params.toArray());
    }

    private String buildSelectColumns(String o, String m, String pbExtraCols, String clExtraSelect) {
        return "SELECT "
                + o + ".id_don_hang, COALESCE(" + m + ".id_vat_tu, 0) AS id_vat_tu, "
                + pbExtraCols
                + clExtraSelect
                + o + ".ten_hang AS `1_ten_hang`,"
                + o + ".hieu_bao_bi AS `2_hieu_bao_bi`,"
                + o + ".khach_hang AS `3_khach_hang`,"
                + o + ".hop_dong AS `4_hop_dong`,"
                + o + ".qui_cach AS `5_qui_cach`,"
                + o + ".size AS `6_size`,"
                + o + ".apsx AS `7_apsx`,"
                + "COALESCE(" + o + ".tlsx, 0) AS `8_tlsx`,"
                + "COALESCE(bb.ngay_dot_1, '') AS `9_dot_1_ngay`,"
                + "bb.sl_dot_1 AS `9_dot_1_so_luong`,"
                + "COALESCE(bb.ngay_dot_2, '') AS `9_dot_2_ngay`,"
                + "bb.sl_dot_2 AS `9_dot_2_so_luong`,"
                + "COALESCE(bb.ngay_dot_3, '') AS `9_dot_3_ngay`,"
                + "bb.sl_dot_3 AS `9_dot_3_so_luong`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE COALESCE(pb.ton_ra_kiem, 0) END AS `10_ton_ra_kiem`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE COALESCE(tn.da_thuc_nhan, 0) END AS `11_nhap`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE COALESCE(v.tong_xuat, 0) END AS `12_xuat`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE COALESCE(cap.sl_chuyen_an_phu, 0) END AS `13_sl_chuyen_an_phu`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE CAST(0.00 AS DECIMAL(15,2)) END AS `14_sl_thung_can_bao_goi_them`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE CAST(0.00 AS DECIMAL(15,2)) END AS `15_sl_thung_can_nhan_them`,"
                + o + ".chung_nhan AS `16_chung_nhan`,"
                + o + ".thoi_gian_hoan_thanh AS `17_thoi_gian_hoan_thanh`,"
                + m + ".ma_vat_tu AS `18_ma_vat_tu`,"
                + m + ".ten_vat_tu AS `19_ten_vat_tu`,"
                + m + ".dvt AS `20_dvt`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE COALESCE(pb.so_luong_theo_dinh_muc, 1.0000) END AS `21_so_luong_theo_dinh_muc`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE COALESCE(pb.so_luong_lanh_theo_hd, 0) END AS `22_so_luong_lanh_theo_hd`,"
                + "COALESCE(td.ton_ngam, 0) AS `23_ton_ngam`,"
                + "COALESCE(td.sl_phan_bo_moi, 0) AS `24_sl_phan_bo_moi`,"
                + "COALESCE(td.sl_phan_bo, 0) AS `25_sl_phan_bo`,"
                + "td.lxh AS `26_lxh`,"
                + "td.tbb AS `27_tbb`,"
                + "td.kh_phan_bo AS `28_kh_phan_bo`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE CAST(0.00 AS DECIMAL(15,2)) END AS `29_tong_sl_goi_y_lanh_bb`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE COALESCE(cl.so_luong_can_lay, 0) END AS `30_so_luong_can_lay`,"
                + "COALESCE(cl.so_phieu, '') AS `31_loai_phieu`,"
                + "td.chua_thay_bao_bi AS `32_chua_thay_bao_bi`,"
                + "COALESCE(NULLIF(TRIM(pb.ghi_chu), ''), '') AS `33_ghi_chu`,"
                + o + ".trang_thai AS `34_trang_thai`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE COALESCE(tk.so_luong_ton, 0) END AS `35_ton_kho_vat_tu`,"
                + "CASE WHEN " + m + ".id_vat_tu IS NULL THEN NULL ELSE COALESCE(tk.so_luong_ton_kho_tong, 0) END AS `36_ton_kho_tong` ";
    }

    private String buildDirectDetailJoins(String o, String m, String aggFilter, String clExtraAgg) {
        return "LEFT JOIN phan_bo_vat_tu_chi_tiet pb"
                + "  ON pb.id_don_hang = " + o + ".id_don_hang AND pb.id_vat_tu = " + m + ".id_vat_tu "
                + "LEFT JOIN tien_do_san_xuat_giao_nhan td"
                + "  ON td.id_don_hang = " + o + ".id_don_hang "
                + "LEFT JOIN ton_kho_vat_tu tk"
                + "  ON tk.id_vat_tu = " + m + ".id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, id_vat_tu,"
                + "         MAX(CASE WHEN dot_so = 1 THEN CAST(ngay_co_bao_bi AS CHAR(50)) END) AS ngay_dot_1,"
                + "         MAX(CASE WHEN dot_so = 1 THEN so_luong_bao_bi END) AS sl_dot_1,"
                + "         MAX(CASE WHEN dot_so = 2 THEN CAST(ngay_co_bao_bi AS CHAR(50)) END) AS ngay_dot_2,"
                + "         MAX(CASE WHEN dot_so = 2 THEN so_luong_bao_bi END) AS sl_dot_2,"
                + "         MAX(CASE WHEN dot_so = 3 THEN CAST(ngay_co_bao_bi AS CHAR(50)) END) AS ngay_dot_3,"
                + "         MAX(CASE WHEN dot_so = 3 THEN so_luong_bao_bi END) AS sl_dot_3"
                + "  FROM ke_hoach_cap_bao_bi" + aggFilter
                + "  GROUP BY id_don_hang, id_vat_tu"
                + ") bb ON bb.id_don_hang = " + o + ".id_don_hang AND bb.id_vat_tu = " + m + ".id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, id_vat_tu, SUM(sl_chuyen_an_phu) AS sl_chuyen_an_phu"
                + "  FROM sl_chuyen_an_phu_chi_tiet" + aggFilter
                + "  GROUP BY id_don_hang, id_vat_tu"
                + ") cap ON cap.id_don_hang = " + o + ".id_don_hang AND cap.id_vat_tu = " + m + ".id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, id_vat_tu, SUM(so_luong_thung) AS tong_xuat"
                + "  FROM nhat_ky_cap_phat_bb" + aggFilter
                + "  GROUP BY id_don_hang, id_vat_tu"
                + ") v ON v.id_don_hang = " + o + ".id_don_hang AND v.id_vat_tu = " + m + ".id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, id_vat_tu, SUM(so_luong_thuc_nhan) AS da_thuc_nhan"
                + "  FROM nhat_ky_chuyen_kho_bao_bi" + aggFilter
                + "  GROUP BY id_don_hang, id_vat_tu"
                + ") tn ON tn.id_don_hang = " + o + ".id_don_hang AND tn.id_vat_tu = " + m + ".id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, ma_vat_tu,"
                + "         MAX(so_luong_can_lay) AS so_luong_can_lay,"
                + "         MAX(so_phieu) AS so_phieu" + clExtraAgg
                + "  FROM so_luong_bao_bi_can_lay" + aggFilter
                + "  GROUP BY id_don_hang, ma_vat_tu"
                + ") cl ON cl.id_don_hang = " + o + ".id_don_hang AND cl.ma_vat_tu = " + m + ".ma_vat_tu ";
    }

    private Optional<TheoDoiBaoBiFull> findOneDirect(
            Connection conn,
            SchemaCapabilities caps,
            long idDonHang,
            long idVatTu
    ) throws SQLException {
        String pbExtraCols = (caps.pbHasVersion() ? "COALESCE(pb.version, 1) AS pb_version, " : "")
                + (caps.pbHasUpdatedBy() ? "pb.updated_by AS pb_updated_by, " : "");
        String clExtraSelect = (caps.clHasVersion() ? "COALESCE(cl.cl_version, 0) AS cl_version, " : "")
                + (caps.clHasUpdatedBy() ? "cl.cl_updated_by AS cl_updated_by, " : "");
        String clExtraAgg = (caps.clHasVersion() ? ", MAX(version) AS cl_version" : "")
                + (caps.clHasUpdatedBy() ? ", MAX(updated_by) AS cl_updated_by" : "");

        String sql = "SELECT "
                + " o.id_don_hang, m.id_vat_tu, "
                + pbExtraCols
                + clExtraSelect
                + " o.ten_hang AS `1_ten_hang`,"
                + " o.hieu_bao_bi AS `2_hieu_bao_bi`,"
                + " o.khach_hang AS `3_khach_hang`,"
                + " o.hop_dong AS `4_hop_dong`,"
                + " o.qui_cach AS `5_qui_cach`,"
                + " o.size AS `6_size`,"
                + " o.apsx AS `7_apsx`,"
                + " COALESCE(o.tlsx, 0) AS `8_tlsx`,"
                + " COALESCE(bb.ngay_dot_1, '') AS `9_dot_1_ngay`,"
                + " bb.sl_dot_1 AS `9_dot_1_so_luong`,"
                + " COALESCE(bb.ngay_dot_2, '') AS `9_dot_2_ngay`,"
                + " bb.sl_dot_2 AS `9_dot_2_so_luong`,"
                + " COALESCE(bb.ngay_dot_3, '') AS `9_dot_3_ngay`,"
                + " bb.sl_dot_3 AS `9_dot_3_so_luong`,"
                + " COALESCE(pb.ton_ra_kiem, 0) AS `10_ton_ra_kiem`,"
                + " COALESCE(tn.da_thuc_nhan, 0) AS `11_nhap`,"
                + " COALESCE(v.tong_xuat, 0) AS `12_xuat`,"
                + " COALESCE(cap.sl_chuyen_an_phu, 0) AS `13_sl_chuyen_an_phu`,"
                + " CAST(0.00 AS DECIMAL(15,2)) AS `14_sl_thung_can_bao_goi_them`,"
                + " CAST(0.00 AS DECIMAL(15,2)) AS `15_sl_thung_can_nhan_them`,"
                + " o.chung_nhan AS `16_chung_nhan`,"
                + " o.thoi_gian_hoan_thanh AS `17_thoi_gian_hoan_thanh`,"
                + " m.ma_vat_tu AS `18_ma_vat_tu`,"
                + " m.ten_vat_tu AS `19_ten_vat_tu`,"
                + " m.dvt AS `20_dvt`,"
                + " COALESCE(pb.so_luong_theo_dinh_muc, 1.0000) AS `21_so_luong_theo_dinh_muc`,"
                + " COALESCE(pb.so_luong_lanh_theo_hd, 0) AS `22_so_luong_lanh_theo_hd`,"
                + " COALESCE(td.ton_ngam, 0) AS `23_ton_ngam`,"
                + " COALESCE(td.sl_phan_bo_moi, 0) AS `24_sl_phan_bo_moi`,"
                + " COALESCE(td.sl_phan_bo, 0) AS `25_sl_phan_bo`,"
                + " td.lxh AS `26_lxh`,"
                + " td.tbb AS `27_tbb`,"
                + " td.kh_phan_bo AS `28_kh_phan_bo`,"
                + " CAST(0.00 AS DECIMAL(15,2)) AS `29_tong_sl_goi_y_lanh_bb`,"
                + " COALESCE(cl.so_luong_can_lay, 0) AS `30_so_luong_can_lay`,"
                + " COALESCE(cl.so_phieu, '') AS `31_loai_phieu`,"
                + " td.chua_thay_bao_bi AS `32_chua_thay_bao_bi`,"
                + " COALESCE(NULLIF(TRIM(pb.ghi_chu), ''), '') AS `33_ghi_chu`,"
                + " o.trang_thai AS `34_trang_thai`,"
                + " COALESCE(tk.so_luong_ton, 0) AS `35_ton_kho_vat_tu`,"
                + " COALESCE(tk.so_luong_ton_kho_tong, 0) AS `36_ton_kho_tong` "
                + "FROM don_hang_hop_dong o "
                + "JOIN danh_muc_vat_tu m ON m.id_vat_tu = ? "
                + "LEFT JOIN phan_bo_vat_tu_chi_tiet pb"
                + "  ON pb.id_don_hang = o.id_don_hang AND pb.id_vat_tu = m.id_vat_tu "
                + "LEFT JOIN tien_do_san_xuat_giao_nhan td"
                + "  ON td.id_don_hang = o.id_don_hang "
                + "LEFT JOIN ton_kho_vat_tu tk"
                + "  ON tk.id_vat_tu = m.id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, id_vat_tu,"
                + "         MAX(CASE WHEN dot_so = 1 THEN CAST(ngay_co_bao_bi AS CHAR(50)) END) AS ngay_dot_1,"
                + "         MAX(CASE WHEN dot_so = 1 THEN so_luong_bao_bi END) AS sl_dot_1,"
                + "         MAX(CASE WHEN dot_so = 2 THEN CAST(ngay_co_bao_bi AS CHAR(50)) END) AS ngay_dot_2,"
                + "         MAX(CASE WHEN dot_so = 2 THEN so_luong_bao_bi END) AS sl_dot_2,"
                + "         MAX(CASE WHEN dot_so = 3 THEN CAST(ngay_co_bao_bi AS CHAR(50)) END) AS ngay_dot_3,"
                + "         MAX(CASE WHEN dot_so = 3 THEN so_luong_bao_bi END) AS sl_dot_3"
                + "  FROM ke_hoach_cap_bao_bi"
                + "  WHERE id_don_hang = ? AND id_vat_tu = ?"
                + "  GROUP BY id_don_hang, id_vat_tu"
                + ") bb ON bb.id_don_hang = o.id_don_hang AND bb.id_vat_tu = m.id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, id_vat_tu, SUM(sl_chuyen_an_phu) AS sl_chuyen_an_phu"
                + "  FROM sl_chuyen_an_phu_chi_tiet"
                + "  WHERE id_don_hang = ? AND id_vat_tu = ?"
                + "  GROUP BY id_don_hang, id_vat_tu"
                + ") cap ON cap.id_don_hang = o.id_don_hang AND cap.id_vat_tu = m.id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, id_vat_tu, SUM(so_luong_thung) AS tong_xuat"
                + "  FROM nhat_ky_cap_phat_bb"
                + "  WHERE id_don_hang = ? AND id_vat_tu = ?"
                + "  GROUP BY id_don_hang, id_vat_tu"
                + ") v ON v.id_don_hang = o.id_don_hang AND v.id_vat_tu = m.id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, id_vat_tu, SUM(so_luong_thuc_nhan) AS da_thuc_nhan"
                + "  FROM nhat_ky_chuyen_kho_bao_bi"
                + "  WHERE id_don_hang = ? AND id_vat_tu = ?"
                + "  GROUP BY id_don_hang, id_vat_tu"
                + ") tn ON tn.id_don_hang = o.id_don_hang AND tn.id_vat_tu = m.id_vat_tu "
                + "LEFT JOIN ("
                + "  SELECT id_don_hang, ma_vat_tu,"
                + "         MAX(so_luong_can_lay) AS so_luong_can_lay,"
                + "         MAX(so_phieu) AS so_phieu" + clExtraAgg
                + "  FROM so_luong_bao_bi_can_lay"
                + "  WHERE id_don_hang = ?"
                + "  GROUP BY id_don_hang, ma_vat_tu"
                + ") cl ON cl.id_don_hang = o.id_don_hang AND cl.ma_vat_tu = m.ma_vat_tu "
                + "WHERE o.id_don_hang = ? "
                + "LIMIT 1";

        List<TheoDoiBaoBiFull> rows = executeMappedQuery(
                conn, sql,
                idVatTu,
                idDonHang, idVatTu,
                idDonHang, idVatTu,
                idDonHang, idVatTu,
                idDonHang, idVatTu,
                idDonHang,
                idDonHang
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    private List<TheoDoiBaoBiFull> searchFromView(
            Connection conn,
            String keyword,
            String khachHang,
            String trangThai,
            int limit
    ) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT ")
                .append(resolveViewSelectColumns(conn))
                .append(" FROM `").append(viewName).append("` WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            String[] tokens = keyword.trim().split("\\s+");
            for (String token : tokens) {
                String like = "%" + token + "%";
                sql.append("""
                         AND (
                            `1_ten_hang` LIKE ?
                            OR `2_hieu_bao_bi` LIKE ?
                            OR `3_khach_hang` LIKE ?
                            OR `4_hop_dong` LIKE ?
                            OR `5_qui_cach` LIKE ?
                            OR `6_size` LIKE ?
                            OR `18_ma_vat_tu` LIKE ?
                            OR `19_ten_vat_tu` LIKE ?
                        )
                        """);
                for (int i = 0; i < 8; i++) {
                    params.add(like);
                }
            }
        }

        if (khachHang != null && !khachHang.isBlank() && !"Tất cả".equalsIgnoreCase(khachHang)) {
            sql.append(" AND `3_khach_hang` = ?");
            params.add(khachHang.trim());
        }

        if (trangThai != null && !trangThai.isBlank() && !"Tất cả".equalsIgnoreCase(trangThai)) {
            if (isNonCompletedFilter(trangThai)) {
                sql.append(" AND COALESCE(`34_trang_thai`, '') <> 'da_hoan_thanh'");
            } else {
                sql.append(" AND `34_trang_thai` = ?");
                params.add(trangThai.trim());
            }
        }

        sql.append(" ORDER BY CASE WHEN `34_trang_thai` = 'da_hoan_thanh' THEN 1 ELSE 0 END ASC,"
                + " CASE WHEN `34_trang_thai` = 'dang_xu_ly' THEN 0 WHEN `34_trang_thai` = 'tam_ngung' THEN 1 ELSE 2 END ASC,"
                + " `4_hop_dong` DESC, `3_khach_hang` ASC, `1_ten_hang` ASC, `2_hieu_bao_bi` ASC, `5_qui_cach` ASC, `6_size` ASC, COALESCE(`18_ma_vat_tu`, '') ASC");
        if (limit > 0) {
            sql.append(" LIMIT ?");
            params.add(limit);
        }

        return executeMappedQuery(conn, sql.toString(), params.toArray());
    }

    private long[] resolveKeysFromRow(Connection conn, TheoDoiBaoBiFull row) throws SQLException {
        if (!notBlank(row.getHopDong()) || !notBlank(row.getMaVatTu())) {
            return null;
        }
        // Khớp chính xác theo bộ khóa hợp đồng + tên hàng + size + qui cách + hiệu bao bì trước
        StringBuilder sql = new StringBuilder("""
                SELECT o.id_don_hang, m.id_vat_tu
                FROM don_hang_hop_dong o
                JOIN danh_muc_vat_tu m
                  ON TRIM(m.ma_vat_tu) = TRIM(?)
                WHERE TRIM(o.hop_dong) = TRIM(?)
                """);
        List<Object> params = new ArrayList<>();
        params.add(row.getMaVatTu().trim());
        params.add(row.getHopDong().trim());

        if (notBlank(row.getTenHang())) {
            sql.append(" AND TRIM(COALESCE(o.ten_hang, '')) = TRIM(?)");
            params.add(row.getTenHang().trim());
        }
        if (notBlank(row.getSize())) {
            sql.append(" AND TRIM(COALESCE(o.size, '')) = TRIM(?)");
            params.add(row.getSize().trim());
        }
        if (notBlank(row.getQuiCach())) {
            sql.append(" AND TRIM(COALESCE(o.qui_cach, '')) = TRIM(?)");
            params.add(row.getQuiCach().trim());
        }
        if (notBlank(row.getHieuBaoBi())) {
            sql.append(" AND TRIM(COALESCE(o.hieu_bao_bi, '')) = TRIM(?)");
            params.add(row.getHieuBaoBi().trim());
        }
        sql.append(" ORDER BY o.id_don_hang DESC LIMIT 1");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            setParameters(ps, params.toArray());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new long[]{rs.getLong(1), rs.getLong(2)};
                }
            }
        }

        // Fallback nới lỏng: chỉ hợp đồng + mã vật tư
        String fallbackSql = """
                SELECT o.id_don_hang, m.id_vat_tu
                FROM don_hang_hop_dong o
                JOIN danh_muc_vat_tu m
                  ON TRIM(m.ma_vat_tu) = TRIM(?)
                WHERE TRIM(o.hop_dong) = TRIM(?)
                ORDER BY o.id_don_hang DESC
                LIMIT 1
                """;
        try (PreparedStatement ps = conn.prepareStatement(fallbackSql)) {
            ps.setString(1, row.getMaVatTu().trim());
            ps.setString(2, row.getHopDong().trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new long[]{rs.getLong(1), rs.getLong(2)};
                }
            }
        }
        return null;
    }

    private String resolveViewSelectColumns(Connection conn) {
        String key;
        try {
            key = conn.getMetaData().getURL() + "|" + conn.getCatalog() + "|" + viewName;
        } catch (SQLException e) {
            key = "default|" + viewName;
        }
        return VIEW_SELECT_CACHE.computeIfAbsent(key, k -> probeViewSelectColumns(conn));
    }

    private String probeViewSelectColumns(Connection conn) {
        String sql = """
                SELECT COLUMN_NAME
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = ?
                """;
        java.util.Set<String> existing = new java.util.HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, viewName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String col = rs.getString(1);
                    if (col != null) {
                        existing.add(col.toLowerCase(Locale.ROOT));
                    }
                }
            }
        } catch (SQLException e) {
            return DEFAULT_VIEW_SELECT_COLUMNS;
        }
        if (existing.isEmpty()) {
            return DEFAULT_VIEW_SELECT_COLUMNS;
        }
        List<String> selected = new ArrayList<>();
        for (String col : VIEW_KNOWN_COLUMNS) {
            if (existing.contains(col.toLowerCase(Locale.ROOT))) {
                selected.add("`" + col + "`");
            }
        }
        return selected.isEmpty() ? DEFAULT_VIEW_SELECT_COLUMNS : String.join(", ", selected);
    }

    private SchemaCapabilities resolveCapabilities(Connection conn) {
        String key;
        try {
            key = conn.getMetaData().getURL() + "|" + conn.getCatalog();
        } catch (SQLException e) {
            key = "default";
        }
        return CAPABILITY_CACHE.computeIfAbsent(key, k -> probeCapabilities(conn));
    }

    private SchemaCapabilities probeCapabilities(Connection conn) {
        String sql = """
                SELECT TABLE_NAME, COLUMN_NAME
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME IN (
                      'don_hang_hop_dong', 'danh_muc_vat_tu', 'phan_bo_vat_tu_chi_tiet',
                      'tien_do_san_xuat_giao_nhan', 'ton_kho_vat_tu', 'ke_hoach_cap_bao_bi',
                      'sl_chuyen_an_phu_chi_tiet', 'nhat_ky_cap_phat_bb',
                      'nhat_ky_chuyen_kho_bao_bi', 'so_luong_bao_bi_can_lay'
                  )
                """;
        Map<String, java.util.Set<String>> tableCols = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String tbl = rs.getString(1).toLowerCase(Locale.ROOT);
                String col = rs.getString(2).toLowerCase(Locale.ROOT);
                tableCols.computeIfAbsent(tbl, x -> new java.util.HashSet<>()).add(col);
            }
        } catch (SQLException e) {
            return new SchemaCapabilities(false, false, false, false, false);
        }

        boolean ready = tableCols.size() == 10;
        var pbCols = tableCols.getOrDefault("phan_bo_vat_tu_chi_tiet", java.util.Set.of());
        var clCols = tableCols.getOrDefault("so_luong_bao_bi_can_lay", java.util.Set.of());
        return new SchemaCapabilities(
                ready,
                pbCols.contains("version"),
                pbCols.contains("updated_by"),
                clCols.contains("version"),
                clCols.contains("updated_by")
        );
    }

    private List<String> queryDistinctStrings(String sql, String errMsg) {
        List<String> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException(errMsg, e);
        }
        return list;
    }

    // ==================== ÁNH XẠ RESULTSET TỐI ƯU (1 LẦN METADATA) ====================

    private List<TheoDoiBaoBiFull> executeMappedQuery(Connection conn, String sql, Object... params)
            throws SQLException {
        List<TheoDoiBaoBiFull> results = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            setParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                ColumnIndices idx = ColumnIndices.from(rs.getMetaData());
                while (rs.next()) {
                    results.add(mapRow(rs, idx));
                }
            }
        }
        return results;
    }

    private static final class ColumnIndices {
        final int idDonHang, idVatTu, pbVersion, pbUpdatedBy, clVersion, clUpdatedBy;
        final int tenHang, hieuBaoBi, khachHang, hopDong, quiCach, size, apsx, tlsx;
        final int dot1Ngay, dot1SoLuong, dot2Ngay, dot2SoLuong, dot3Ngay, dot3SoLuong;
        final int tonRaKiem, nhap, xuat, slChuyenAnPhu, slThungBaoGoiThem, slThungNhanThem;
        final int chungNhan, thoiGianHoanThanh, maVatTu, tenVatTu, dvt;
        final int dinhMuc, lanhTheoHd, tonNgam, slPhanBoMoi, slPhanBo, lxh, tbb, khPhanBo;
        final int tongGoiY, slCanLay, loaiPhieu, chuaThayBb, ghiChu, trangThai;
        final int tonKhoVatTu, tonKhoTong;

        private ColumnIndices(Map<String, Integer> map) {
            idDonHang = idx(map, "id_don_hang");
            idVatTu = idx(map, "id_vat_tu");
            pbVersion = idx(map, "pb_version");
            pbUpdatedBy = idx(map, "pb_updated_by");
            clVersion = idx(map, "cl_version");
            clUpdatedBy = idx(map, "cl_updated_by");

            tenHang = idx(map, "1_ten_hang");
            hieuBaoBi = idx(map, "2_hieu_bao_bi");
            khachHang = idx(map, "3_khach_hang");
            hopDong = idx(map, "4_hop_dong");
            quiCach = idx(map, "5_qui_cach");
            size = idx(map, "6_size");
            apsx = idx(map, "7_apsx");
            tlsx = idx(map, "8_tlsx");

            dot1Ngay = idx(map, "9_dot_1_ngay");
            dot1SoLuong = idx(map, "9_dot_1_so_luong");
            dot2Ngay = idx(map, "9_dot_2_ngay");
            dot2SoLuong = idx(map, "9_dot_2_so_luong");
            dot3Ngay = idx(map, "9_dot_3_ngay");
            dot3SoLuong = idx(map, "9_dot_3_so_luong");

            tonRaKiem = idx(map, "10_ton_ra_kiem");
            nhap = idx(map, "11_nhap");
            xuat = idx(map, "12_xuat");
            slChuyenAnPhu = idx(map, "13_sl_chuyen_an_phu");
            slThungBaoGoiThem = idx(map, "14_sl_thung_can_bao_goi_them");
            slThungNhanThem = idx(map, "15_sl_thung_can_nhan_them");
            chungNhan = idx(map, "16_chung_nhan");
            thoiGianHoanThanh = idx(map, "17_thoi_gian_hoan_thanh");

            maVatTu = idx(map, "18_ma_vat_tu");
            tenVatTu = idx(map, "19_ten_vat_tu");
            dvt = idx(map, "20_dvt");
            dinhMuc = idx(map, "21_so_luong_theo_dinh_muc");
            lanhTheoHd = idx(map, "22_so_luong_lanh_theo_hd");
            tonNgam = idx(map, "23_ton_ngam");
            slPhanBoMoi = idx(map, "24_sl_phan_bo_moi");
            slPhanBo = idx(map, "25_sl_phan_bo");
            lxh = idx(map, "26_lxh");
            tbb = idx(map, "27_tbb");
            khPhanBo = idx(map, "28_kh_phan_bo");
            tongGoiY = idx(map, "29_tong_sl_goi_y_lanh_bb");
            slCanLay = idx(map, "30_so_luong_can_lay");
            loaiPhieu = idx(map, "31_loai_phieu");
            chuaThayBb = idx(map, "32_chua_thay_bao_bi");
            ghiChu = idx(map, "33_ghi_chu");
            trangThai = idx(map, "34_trang_thai");
            tonKhoVatTu = idx(map, "35_ton_kho_vat_tu");
            tonKhoTong = idx(map, "36_ton_kho_tong");
        }

        static ColumnIndices from(ResultSetMetaData meta) throws SQLException {
            int count = meta.getColumnCount();
            Map<String, Integer> map = new HashMap<>(count * 2);
            for (int i = 1; i <= count; i++) {
                map.put(meta.getColumnLabel(i), i);
            }
            return new ColumnIndices(map);
        }

        private static int idx(Map<String, Integer> map, String label) {
            Integer v = map.get(label);
            return v != null ? v : -1;
        }
    }

    private TheoDoiBaoBiFull mapRow(ResultSet rs, ColumnIndices c) throws SQLException {
        TheoDoiBaoBiFull row = new TheoDoiBaoBiFull();

        row.setIdDonHang(getLong(rs, c.idDonHang, 0L));
        row.setIdVatTu(getLong(rs, c.idVatTu, 0L));
        row.setPbVersion(getLong(rs, c.pbVersion, 1L));
        row.setPbUpdatedBy(emptyToNull(getString(rs, c.pbUpdatedBy)));
        row.setClVersion(getLong(rs, c.clVersion, 0L));
        row.setClUpdatedBy(emptyToNull(getString(rs, c.clUpdatedBy)));

        row.setTenHang(getString(rs, c.tenHang));
        row.setHieuBaoBi(getString(rs, c.hieuBaoBi));
        row.setKhachHang(getString(rs, c.khachHang));
        row.setHopDong(getString(rs, c.hopDong));
        row.setQuiCach(getString(rs, c.quiCach));
        row.setSize(getString(rs, c.size));
        row.setApsx(getDecimal(rs, c.apsx));
        row.setTlsx(getDecimal(rs, c.tlsx));

        row.setDot1Ngay(getDateText(rs, c.dot1Ngay));
        row.setDot1SoLuong(getDecimal(rs, c.dot1SoLuong));
        row.setDot2Ngay(getDateText(rs, c.dot2Ngay));
        row.setDot2SoLuong(getDecimal(rs, c.dot2SoLuong));
        row.setDot3Ngay(getDateText(rs, c.dot3Ngay));
        row.setDot3SoLuong(getDecimal(rs, c.dot3SoLuong));

        row.setTonRaKiem(getDecimal(rs, c.tonRaKiem));
        row.setNhap(getDecimal(rs, c.nhap));
        row.setXuat(getDecimal(rs, c.xuat));
        row.setSlChuyenAnPhu(getDecimal(rs, c.slChuyenAnPhu));
        row.setSlThungCanBaoGoiThem(getDecimal(rs, c.slThungBaoGoiThem));
        row.setSlThungCanNhanThem(getDecimal(rs, c.slThungNhanThem));
        row.setChungNhan(getString(rs, c.chungNhan));
        row.setThoiGianHoanThanh(getDateText(rs, c.thoiGianHoanThanh));

        row.setMaVatTu(getString(rs, c.maVatTu));
        row.setTenVatTu(getString(rs, c.tenVatTu));
        row.setDvt(getString(rs, c.dvt));
        row.setSoLuongTheoDinhMuc(getDecimal(rs, c.dinhMuc));
        row.setSoLuongLanhTheoHd(getDecimal(rs, c.lanhTheoHd));
        row.setTonNgam(getDecimal(rs, c.tonNgam));
        row.setSlPhanBoMoi(getDecimal(rs, c.slPhanBoMoi));
        row.setSlPhanBo(getDecimal(rs, c.slPhanBo));
        row.setLxh(getDecimal(rs, c.lxh));
        row.setTbb(getDecimal(rs, c.tbb));
        row.setKhPhanBo(getDecimal(rs, c.khPhanBo));
        row.setTongSlGoiYLanhBb(getDecimal(rs, c.tongGoiY));
        row.setSoLuongCanLay(getDecimal(rs, c.slCanLay));
        row.setLoaiPhieu(getString(rs, c.loaiPhieu));
        row.setChuaThayBaoBi(getString(rs, c.chuaThayBb));
        row.setGhiChu(getString(rs, c.ghiChu));
        row.setTrangThai(getString(rs, c.trangThai));
        row.setTonKhoVatTu(getDecimal(rs, c.tonKhoVatTu));
        row.setTonKhoTong(getDecimal(rs, c.tonKhoTong));
        return row;
    }

    private long getLong(ResultSet rs, int idx, long defaultVal) throws SQLException {
        if (idx <= 0) {
            return defaultVal;
        }
        Object val = rs.getObject(idx);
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

    private static boolean isNonCompletedFilter(String trangThai) {
        if (trangThai == null) return false;
        String t = trangThai.trim();
        return FILTER_CHUA_HOAN_THANH.equalsIgnoreCase(t) || "Chưa hoàn thành".equalsIgnoreCase(t);
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private String getString(ResultSet rs, int idx) throws SQLException {
        return idx > 0 ? rs.getString(idx) : null;
    }

    private BigDecimal getDecimal(ResultSet rs, int idx) throws SQLException {
        if (idx <= 0) {
            return null;
        }
        Object val = rs.getObject(idx);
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

        String normalized = raw.replace(" ", "");
        if (normalized.contains(",") && normalized.contains(".")) {
            normalized = normalized.replace(",", "");
        } else if (normalized.contains(",")) {
            if (DECIMAL_COMMA_PATTERN.matcher(normalized).matches()) {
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

    private String getDateText(ResultSet rs, int idx) throws SQLException {
        if (idx <= 0) {
            return null;
        }
        Object val = rs.getObject(idx);
        if (val == null) {
            return null;
        }
        if (val instanceof LocalDate ld) {
            return VN_DATE_FMT.format(ld);
        }
        if (val instanceof Date d) {
            return VN_DATE_FMT.format(d.toLocalDate());
        }
        if (val instanceof Timestamp ts) {
            return VN_DATE_FMT.format(ts.toLocalDateTime().toLocalDate());
        }
        return val.toString().trim();
    }
}
