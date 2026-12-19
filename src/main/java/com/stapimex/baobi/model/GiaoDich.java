package com.stapimex.baobi.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class GiaoDich {
    private Integer idGiaoDich;
    private String soPhieu;
    private Integer idDonHang;
    private Integer idVatTu;
    private String size;
    private BigDecimal soLuongThucXuat;
    private BigDecimal soLuongThucNhan;
    private LocalDate ngayNhan;
    private String nguoiNhan;
    private String ghiChu;
    private String khoXuat;
    private String khoNhan;
    private LocalDateTime ngayTao;

    public Integer getIdGiaoDich() { return idGiaoDich; }
    public void setIdGiaoDich(Integer idGiaoDich) { this.idGiaoDich = idGiaoDich; }
    public String getSoPhieu() { return soPhieu; }
    public void setSoPhieu(String soPhieu) { this.soPhieu = soPhieu; }
    public Integer getIdDonHang() { return idDonHang; }
    public void setIdDonHang(Integer idDonHang) { this.idDonHang = idDonHang; }
    public Integer getIdVatTu() { return idVatTu; }
    public void setIdVatTu(Integer idVatTu) { this.idVatTu = idVatTu; }
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public BigDecimal getSoLuongThucXuat() { return soLuongThucXuat; }
    public void setSoLuongThucXuat(BigDecimal soLuongThucXuat) { this.soLuongThucXuat = soLuongThucXuat; }
    public BigDecimal getSoLuongThucNhan() { return soLuongThucNhan; }
    public void setSoLuongThucNhan(BigDecimal soLuongThucNhan) { this.soLuongThucNhan = soLuongThucNhan; }
    public LocalDate getNgayNhan() { return ngayNhan; }
    public void setNgayNhan(LocalDate ngayNhan) { this.ngayNhan = ngayNhan; }
    public String getNguoiNhan() { return nguoiNhan; }
    public void setNguoiNhan(String nguoiNhan) { this.ngayNhan = ngayNhan; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
    public String getKhoXuat() { return khoXuat; }
    public void setKhoXuat(String khoXuat) { this.khoXuat = khoXuat; }
    public String getKhoNhan() { return khoNhan; }
    public void setKhoNhan(String khoNhan) { this.khoNhan = khoNhan; }
    public LocalDateTime getNgayTao() { return ngayTao; }
    public void setNgayTao(LocalDateTime ngayTao) { this.ngayTao = ngayTao; }
}
