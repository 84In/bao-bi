package com.stapimex.baobi.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class SoLuongBaoBiCanLay {
    private Integer idCanLay;
    private Integer idDonHang;
    private String tenHang;
    private String size;
    private String maVatTu;
    private String tenVatTu;
    private BigDecimal soLuongCanLay;
    private String soPhieu;
    private LocalDateTime ngayTao;

    public Integer getIdCanLay() { return idCanLay; }
    public void setIdCanLay(Integer idCanLay) { this.idCanLay = idCanLay; }
    public Integer getIdDonHang() { return idDonHang; }
    public void setIdDonHang(Integer idDonHang) { this.idDonHang = idDonHang; }
    public String getTenHang() { return tenHang; }
    public void setTenHang(String tenHang) { this.tenHang = tenHang; }
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public String getMaVatTu() { return maVatTu; }
    public void setMaVatTu(String maVatTu) { this.maVatTu = maVatTu; }
    public String getTenVatTu() { return tenVatTu; }
    public void setTenVatTu(String tenVatTu) { this.tenVatTu = tenVatTu; }
    public BigDecimal getSoLuongCanLay() { return soLuongCanLay; }
    public void setSoLuongCanLay(BigDecimal soLuongCanLay) { this.soLuongCanLay = soLuongCanLay; }
    public String getSoPhieu() { return soPhieu; }
    public void setSoPhieu(String soPhieu) { this.soPhieu = soPhieu; }
    public LocalDateTime getNgayTao() { return ngayTao; }
    public void setNgayTao(LocalDateTime ngayTao) { this.ngayTao = ngayTao; }
}
