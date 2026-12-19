package com.stapimex.baobi.model;

public class VatTu {

    private Long idVatTu;
    private String maVT;
    private String tenVT;
    private String dvt;

    public VatTu() {
    }

    public Long getIdVatTu() {
        return idVatTu;
    }

    public void setIdVatTu(Long idVatTu) {
        this.idVatTu = idVatTu;
    }

    public String getMaVT() {
        return maVT;
    }

    public void setMaVT(String maVT) {
        this.maVT = maVT;
    }

    public String getTenVT() {
        return tenVT;
    }

    public void setTenVT(String tenVT) {
        this.tenVT = tenVT;
    }

    public String getDvt() {
        return dvt;
    }

    public void setDvt(String dvt) {
        this.dvt = dvt;
    }
}
