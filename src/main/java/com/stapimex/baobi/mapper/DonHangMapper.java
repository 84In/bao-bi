package com.stapimex.baobi.mapper;

import com.stapimex.baobi.model.DonHang;
import com.stapimex.baobi.model.TrangThaiDonHang;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public class DonHangMapper implements RowMapper<DonHang> {

    @Override
    public DonHang mapRow(ResultSet rs) throws SQLException {
        DonHang dh = new DonHang();

        long id = rs.getLong("id_don_hang");
        dh.setIdDonHang(rs.wasNull() ? null : id);

        dh.setTenHang(rs.getString("ten_hang"));
        dh.setHieuBB(rs.getString("hieu_bao_bi"));
        dh.setKhachHang(rs.getString("khach_hang"));
        dh.setHopDong(rs.getString("hop_dong"));
        dh.setQuiTrinh(rs.getString("qui_trinh"));
        dh.setQuiCach(rs.getString("qui_cach"));
        dh.setSize(rs.getString("size"));
        dh.setNgayHACCP(rs.getString("ngay_haccp"));
        dh.setTruyXuat(rs.getString("truy_xuat"));
        dh.setApsx(rs.getString("apsx"));

        BigDecimal tlsx = rs.getBigDecimal("tlsx");
        dh.setTlsx(tlsx == null ? 0 : tlsx.intValue());

        dh.setChungNhan(rs.getString("chung_nhan"));
        dh.setGhiChu(rs.getString("ghi_chu"));
        dh.setNguoiCapNhat(rs.getString("nguoi_cap_nhat"));

        Date hanHoanThanh = rs.getDate("thoi_gian_hoan_thanh");
        dh.setThoiGianHoanThanh(hanHoanThanh == null ? null : hanHoanThanh.toLocalDate());

        Timestamp ngayTao = rs.getTimestamp("ngay_tao");
        dh.setNgayTao(ngayTao == null ? null : ngayTao.toLocalDateTime().toLocalDate());

        Timestamp capNhat = rs.getTimestamp("thoi_gian_cap_nhat");
        dh.setThoiGianCapNhat(capNhat == null ? null : capNhat.toLocalDateTime().toLocalDate());

        // Khi nào bạn thêm field `private String trangThai;` vào DonHang.java thì bỏ comment:
        dh.setTrangThai(TrangThaiDonHang.fromValue(rs.getString("trang_thai")));

        return dh;
    }
}