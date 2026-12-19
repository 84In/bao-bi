package com.stapimex.baobi.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TonKhoVatTu {
    private Integer idVatTu;
    private BigDecimal soLuongTon;
    private BigDecimal soLuongTonKhoTong;
    private String nguoiCapNhat;
    private LocalDateTime thoiGianCapNhat;
    private String nguoiCapNhatKhoTong;
    private LocalDateTime thoiGianCapNhatKhoTong;

    public Integer getIdVatTu() { return idVatTu; }
    public void setIdVatTu(Integer idVatTu) { this.idVatTu = idVatTu; }
    public BigDecimal getSoLuongTon() { return soLuongTon; }
    public void setSoLuongTon(BigDecimal soLuongTon) { this.soLuongTon = soLuongTon; }
    public BigDecimal getSoLuongTonKhoTong() { return soLuongTonKhoTong; }
    public void setSoLuongTonKhoTong(BigDecimal soLuongTonKhoTong) { this.soLuongTonKhoTong = soLuongTonKhoTong; }
    public String getNguoiCapNhat() { return nguoiCapNhat; }
    public void setNguoiCapNhat(String nguoiCapNhat) { this.nguoiCapNhat = nguoiCapNhat; }
    public LocalDateTime getThoiGianCapNhat() { return thoiGianCapNhat; }
    public void setThoiGianCapNhat(LocalDateTime thoiGianCapNhat) { this.thoiGianCapNhat = thoiGianCapNhat; }
    public String getNguoiCapNhatKhoTong() { return nguoiCapNhatKhoTong; }
    public void setNguoiCapNhatKhoTong(String nguoiCapNhatKhoTong) { this.nguoiCapNhatKhoTong = nguoiCapNhatKhoTong; }
    public LocalDateTime getThoiGianCapNhatKhoTong() { return thoiGianCapNhatKhoTong; }
    public void setThoiGianCapNhatKhoTong(LocalDateTime thoiGianCapNhatKhoTong) { this.thoiGianCapNhatKhoTong = thoiGianCapNhatKhoTong; }
}
