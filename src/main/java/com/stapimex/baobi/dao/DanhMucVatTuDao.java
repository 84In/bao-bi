package com.stapimex.baobi.dao;

import com.stapimex.baobi.mapper.RowMapper;
import com.stapimex.baobi.model.VatTu;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DanhMucVatTuDao {
    private final DataSource dataSource;

    public static final RowMapper<VatTu> MAPPER = rs -> {
        VatTu v = new VatTu();
        v.setIdVatTu(ResultSetMapperUtil.getLong(rs, "id_vat_tu"));
        v.setMaVT(rs.getString("ma_vat_tu"));
        v.setTenVT(rs.getString("ten_vat_tu"));
        v.setDvt(rs.getString("dvt"));
        return v;
    };

    public DanhMucVatTuDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<VatTu> findAll() throws SQLException {
        String sql = "SELECT id_vat_tu, ma_vat_tu, ten_vat_tu, dvt FROM danh_muc_vat_tu ORDER BY ma_vat_tu";
        List<VatTu> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(MAPPER.mapRow(rs));
        }
        return list;
    }

    public Optional<VatTu> findByMa(String maVatTu) throws SQLException {
        String sql = "SELECT id_vat_tu, ma_vat_tu, ten_vat_tu, dvt FROM danh_muc_vat_tu WHERE ma_vat_tu = ?";
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, maVatTu);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(MAPPER.mapRow(rs)) : Optional.empty();
            }
        }
    }

    public void upsert(VatTu v) throws SQLException {
        String sql = """
            INSERT INTO danh_muc_vat_tu (ma_vat_tu, ten_vat_tu, dvt)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE ten_vat_tu = VALUES(ten_vat_tu), dvt = VALUES(dvt)
            """;
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, v.getMaVT());
            ps.setString(2, v.getTenVT());
            ps.setString(3, v.getDvt());
            ps.executeUpdate();
        }
    }
}
