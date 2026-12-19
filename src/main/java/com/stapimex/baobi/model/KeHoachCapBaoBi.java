package com.stapimex.baobi.model;

import java.math.BigDecimal;

public class KeHoachCapBaoBi {
    private Integer idKeHoachBb;
    private Integer idDonHang;
    private Integer idVatTu;
    private Integer dotSo;
    private String ngayCoBaoBi;
    private BigDecimal soLuongBaoBi;

    public Integer getIdKeHoachBb() { return idKeHoachBb; }
    public void setIdKeHoachBb(Integer idKeHoachBb) { this.idKeHoachBb = idKeHoachBb; }
    public Integer getIdDonHang() { return idDonHang; }
    public void setIdDonHang(Integer idDonHang) { this.idDonHang = idDonHang; }
    public Integer getIdVatTu() { return idVatTu; }
    public void setIdVatTu(Integer idVatTu) { this.idVatTu = idVatTu; }
    public Integer getDotSo() { return dotSo; }
    public void setDotSo(Integer dotSo) { this.dotSo = dotSo; }
    public String getNgayCoBaoBi() { return ngayCoBaoBi; }
    public void setNgayCoBaoBi(String ngayCoBaoBi) { this.ngayCoBaoBi = ngayCoBaoBi; }
    public BigDecimal getSoLuongBaoBi() { return soLuongBaoBi; }
    public void setSoLuongBaoBi(BigDecimal soLuongBaoBi) { this.soLuongBaoBi = soLuongBaoBi; }
}
