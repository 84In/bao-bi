package com.stapimex.baobi.model;

import java.math.BigDecimal;

public class DanhMucQuyDoiBocPe {
    private Integer id;
    private String maVatTu;
    private String tenVatTu;
    private BigDecimal heSoQuyDoi;
    private String ghiChu;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getMaVatTu() { return maVatTu; }
    public void setMaVatTu(String maVatTu) { this.maVatTu = maVatTu; }
    public String getTenVatTu() { return tenVatTu; }
    public void setTenVatTu(String tenVatTu) { this.tenVatTu = tenVatTu; }
    public BigDecimal getHeSoQuyDoi() { return heSoQuyDoi; }
    public void setHeSoQuyDoi(BigDecimal heSoQuyDoi) { this.heSoQuyDoi = heSoQuyDoi; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
