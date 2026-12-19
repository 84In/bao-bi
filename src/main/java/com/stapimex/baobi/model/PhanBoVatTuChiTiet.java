package com.stapimex.baobi.model;

import java.math.BigDecimal;

public class PhanBoVatTuChiTiet {
    private Integer idPhanBo;
    private Integer idDonHang;
    private Integer idVatTu;
    private Integer idDinhMucChuan;
    private BigDecimal soLuongLanhTheoHd;
    private BigDecimal soLuongTheoDinhMuc;
    private Double tonRaKiem;
    private String ghiChu;

    public Integer getIdPhanBo() { return idPhanBo; }
    public void setIdPhanBo(Integer idPhanBo) { this.idPhanBo = idPhanBo; }
    public Integer getIdDonHang() { return idDonHang; }
    public void setIdDonHang(Integer idDonHang) { this.idDonHang = idDonHang; }
    public Integer getIdVatTu() { return idVatTu; }
    public void setIdVatTu(Integer idVatTu) { this.idVatTu = idVatTu; }
    public Integer getIdDinhMucChuan() { return idDinhMucChuan; }
    public void setIdDinhMucChuan(Integer idDinhMucChuan) { this.idDinhMucChuan = idDinhMucChuan; }
    public BigDecimal getSoLuongLanhTheoHd() { return soLuongLanhTheoHd; }
    public void setSoLuongLanhTheoHd(BigDecimal soLuongLanhTheoHd) { this.soLuongLanhTheoHd = soLuongLanhTheoHd; }
    public BigDecimal getSoLuongTheoDinhMuc() { return soLuongTheoDinhMuc; }
    public void setSoLuongTheoDinhMuc(BigDecimal soLuongTheoDinhMuc) { this.soLuongTheoDinhMuc = soLuongTheoDinhMuc; }
    public Double getTonRaKiem() { return tonRaKiem; }
    public void setTonRaKiem(Double tonRaKiem) { this.tonRaKiem = tonRaKiem; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
