package com.stapimex.baobi.model;

import java.math.BigDecimal;

public class SlChuyenAnPhuChiTiet {
    private Integer idChuyenAp;
    private Integer idDonHang;
    private Integer idVatTu;
    private String hopDong;
    private String tenHang;
    private String quiCach;
    private String size;
    private String maVatTu;
    private BigDecimal slChuyenAnPhu;
    private String nguoiCapNhat;
    private String thoiGianCapNhat;

    public Integer getIdChuyenAp() { return idChuyenAp; }
    public void setIdChuyenAp(Integer idChuyenAp) { this.idChuyenAp = idChuyenAp; }
    public Integer getIdDonHang() { return idDonHang; }
    public void setIdDonHang(Integer idDonHang) { this.idDonHang = idDonHang; }
    public Integer getIdVatTu() { return idVatTu; }
    public void setIdVatTu(Integer idVatTu) { this.idVatTu = idVatTu; }
    public String getHopDong() { return hopDong; }
    public void setHopDong(String hopDong) { this.hopDong = hopDong; }
    public String getTenHang() { return tenHang; }
    public void setTenHang(String tenHang) { this.tenHang = tenHang; }
    public String getQuiCach() { return quiCach; }
    public void setQuiCach(String quiCach) { this.quiCach = quiCach; }
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public String getMaVatTu() { return maVatTu; }
    public void setMaVatTu(String maVatTu) { this.maVatTu = maVatTu; }
    public BigDecimal getSlChuyenAnPhu() { return slChuyenAnPhu; }
    public void setSlChuyenAnPhu(BigDecimal slChuyenAnPhu) { this.slChuyenAnPhu = slChuyenAnPhu; }
    public String getNguoiCapNhat() { return nguoiCapNhat; }
    public void setNguoiCapNhat(String nguoiCapNhat) { this.nguoiCapNhat = nguoiCapNhat; }
    public String getThoiGianCapNhat() { return thoiGianCapNhat; }
    public void setThoiGianCapNhat(String thoiGianCapNhat) { this.thoiGianCapNhat = thoiGianCapNhat; }
}
