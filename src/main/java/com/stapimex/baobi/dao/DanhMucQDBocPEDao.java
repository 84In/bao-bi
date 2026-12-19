package com.stapimex.baobi.dao;

import com.stapimex.baobi.mapper.RowMapper;
import com.stapimex.baobi.model.DanhMucQuyDoiBocPe;


import java.util.List;
import java.util.Optional;

public class DanhMucQDBocPEDao extends AbstractDao {

    private static final String BASE_COLUMNS =
            "id, ma_vat_tu, ten_vat_tu, he_so_quy_doi, ghi_chu";

    private static final RowMapper<DanhMucQuyDoiBocPe> MAPPER = rs -> {
        DanhMucQuyDoiBocPe m = new DanhMucQuyDoiBocPe();
        m.setId(rs.getInt("id"));
        m.setMaVatTu(rs.getString("ma_vat_tu"));
        m.setTenVatTu(rs.getString("ten_vat_tu"));
        m.setHeSoQuyDoi(rs.getBigDecimal("he_so_quy_doi"));
        m.setGhiChu(rs.getString("ghi_chu"));
        return m;
    };

    public List<DanhMucQuyDoiBocPe> findAll() {
        String sql = "SELECT " + BASE_COLUMNS + " FROM danh_muc_quy_doi_boc_pe ORDER BY ma_vat_tu ASC";
        return queryList(sql, MAPPER);
    }

    public Optional<DanhMucQuyDoiBocPe> findByMaVatTu(String maVatTu) {
        String sql = "SELECT " + BASE_COLUMNS + " FROM danh_muc_quy_doi_boc_pe WHERE ma_vat_tu = ?";
        return queryOne(sql, MAPPER, maVatTu);
    }

    public long insert(DanhMucQuyDoiBocPe m) {
        String sql = """
                INSERT INTO danh_muc_quy_doi_boc_pe (ma_vat_tu, ten_vat_tu, he_so_quy_doi, ghi_chu)
                VALUES (?, ?, ?, ?)
                """;
        long id = executeInsertAndGetKey(sql, m.getMaVatTu(), m.getTenVatTu(), m.getHeSoQuyDoi(), m.getGhiChu());
        m.setId((int) id);
        return id;
    }

    public int update(DanhMucQuyDoiBocPe m) {
        String sql = """
                UPDATE danh_muc_quy_doi_boc_pe
                SET ma_vat_tu = ?, ten_vat_tu = ?, he_so_quy_doi = ?, ghi_chu = ?
                WHERE id = ?
                """;
        return executeUpdate(sql, m.getMaVatTu(), m.getTenVatTu(), m.getHeSoQuyDoi(), m.getGhiChu(), m.getId());
    }

    public int delete(int id) {
        return executeUpdate("DELETE FROM danh_muc_quy_doi_boc_pe WHERE id = ?", id);
    }
}
