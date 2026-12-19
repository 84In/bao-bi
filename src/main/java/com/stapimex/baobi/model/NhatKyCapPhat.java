package com.stapimex.baobi.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class NhatKyCapPhat {
    private Integer idCapPhat;
    private Integer idDonHang;
    private Integer idVatTu;
    private LocalDate ngayDoiChieu;
    private String caLamViec;
    private String nguoiNhap;
    private Integer soLuongThung;
    private String ngayHaccp;
    private String truyXuat;
    private String nguonSheet;
    private LocalDateTime thoiGianTao;

    public Integer getIdCapPhat() { return idCapPhat; }
    public void setIdCapPhat(Integer idCapPhat) { this.idCapPhat = idCapPhat; }
    public Integer getIdDonHang() { return idDonHang; }
    public void setIdDonHang(Integer idDonHang) { this.idDonHang = idDonHang; }
    public Integer getIdVatTu() { return idVatTu; }
    public void setIdVatTu(Integer idVatTu) { this.idVatTu = idVatTu; }
    public LocalDate getNgayDoiChieu() { return ngayDoiChieu; }
    public void setNgayDoiChieu(LocalDate ngayDoiChieu) { this.ngayDoiChieu = ngayDoiChieu; }
    public String getCaLamViec() { return caLamViec; }
    public void setCaLamViec(String caLamViec) { this.caLamViec = caLamViec; }
    public String getNguoiNhap() { return nguoiNhap; }
    public void setNguoiNhap(String nguoiNhap) { this.nguoiNhap = nguoiNhap; }
    public Integer getSoLuongThung() { return soLuongThung; }
    public void setSoLuongThung(Integer soLuongThung) { this.soLuongThung = soLuongThung; }
    public String getNgayHaccp() { return ngayHaccp; }
    public void setNgayHaccp(String ngayHaccp) { this.ngayHaccp = ngayHaccp; }
    public String getTruyXuat() { return truyXuat; }
    public void setTruyXuat(String truyXuat) { this.truyXuat = truyXuat; }
    public String getNguonSheet() { return nguonSheet; }
    public void setNguonSheet(String nguonSheet) { this.nguonSheet = nguonSheet; }
    public LocalDateTime getThoiGianTao() { return thoiGianTao; }
    public void setThoiGianTao(LocalDateTime thoiGianTao) { this.thoiGianTao = thoiGianTao; }
}

class NhatKyCapPhatChuaKhop {
    private Integer id;
    private String hopDong;
    private String tenHang;
    private String nhanHieu;
    private String maVatTu;
    private String size;
    private BigDecimal soLuong;
    private String ngayHaccp;
    private String truyXuat;
    private String lyDo;
    private LocalDateTime ngayNhap;
    private LocalDate ngayDoiChieu;
    private String caLamViec;
    private String nguoiNhap;
    private String nguonSheet;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getHopDong() { return hopDong; }
    public void setHopDong(String hopDong) { this.hopDong = hopDong; }
    public String getTenHang() { return tenHang; }
    public void setTenHang(String tenHang) { this.tenHang = tenHang; }
    public String getNhanHieu() { return nhanHieu; }
    public void setNhanHieu(String nhanHieu) { this.nhanHieu = nhanHieu; }
    public String getMaVatTu() { return maVatTu; }
    public void setMaVatTu(String maVatTu) { this.maVatTu = maVatTu; }
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public BigDecimal getSoLuong() { return soLuong; }
    public void setSoLuong(BigDecimal soLuong) { this.soLuong = soLuong; }
    public String getNgayHaccp() { return ngayHaccp; }
    public void setNgayHaccp(String ngayHaccp) { this.ngayHaccp = ngayHaccp; }
    public String getTruyXuat() { return truyXuat; }
    public void setTruyXuat(String truyXuat) { this.truyXuat = truyXuat; }
    public String getLyDo() { return lyDo; }
    public void setLyDo(String lyDo) { this.lyDo = lyDo; }
    public LocalDateTime getNgayNhap() { return ngayNhap; }
    public void setNgayNhap(LocalDateTime ngayNhap) { this.ngayNhap = ngayNhap; }
    public LocalDate getNgayDoiChieu() { return ngayDoiChieu; }
    public void setNgayDoiChieu(LocalDate ngayDoiChieu) { this.ngayDoiChieu = ngayDoiChieu; }
    public String getCaLamViec() { return caLamViec; }
    public void setCaLamViec(String caLamViec) { this.caLamViec = caLamViec; }
    public String getNguoiNhap() { return nguoiNhap; }
    public void setNguoiNhap(String nguoiNhap) { this.nguoiNhap = nguoiNhap; }
    public String getNguonSheet() { return nguonSheet; }
    public void setNguonSheet(String nguonSheet) { this.nguonSheet = nguonSheet; }
}
