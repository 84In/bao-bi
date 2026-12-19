package com.stapimex.baobi.model;

public class DinhMucDongGoi {
    private Long idDinhMucChuan;
    private String tenHang;
    private String quiCach;
    private String size;
    private Long idVatTu;
    private Double slDinhMuc;
    private String ghiChu;

    public DinhMucDongGoi() {
    }

    public Long getIdDinhMucChuan() {
        return idDinhMucChuan;
    }

    public void setIdDinhMucChuan(Long idDinhMucChuan) {
        this.idDinhMucChuan = idDinhMucChuan;
    }

    public String getTenHang() {
        return tenHang;
    }

    public void setTenHang(String tenHang) {
        this.tenHang = tenHang;
    }

    public String getQuiCach() {
        return quiCach;
    }

    public void setQuiCach(String quiCach) {
        this.quiCach = quiCach;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public Long getIdVatTu() {
        return idVatTu;
    }

    public void setIdVatTu(Long idVatTu) {
        this.idVatTu = idVatTu;
    }

    public Double getSlDinhMuc() {
        return slDinhMuc;
    }

    public void setSlDinhMuc(Double slDinhMuc) {
        this.slDinhMuc = slDinhMuc;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}
