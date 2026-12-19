package com.stapimex.baobi.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class NhatKyNhapFile {
    private Integer idNhatKy;
    private String tenTapTin;
    private LocalDate ngayNhap;
    private String trangThai;

    public Integer getIdNhatKy() { return idNhatKy; }
    public void setIdNhatKy(Integer idNhatKy) { this.idNhatKy = idNhatKy; }
    public String getTenTapTin() { return tenTapTin; }
    public void setTenTapTin(String tenTapTin) { this.tenTapTin = tenTapTin; }
    public LocalDate getNgayNhap() { return ngayNhap; }
    public void setNgayNhap(LocalDate ngayNhap) { this.ngayNhap = ngayNhap; }
    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }
}

class LichSuTonKhoVatTu {
    private Long id;
    private String tenFile;
    private String tenSheet;
    private Integer tongMaCapNhat;
    private Integer tongMaBoQua;
    private String chiTiet;
    private String nguoiThucHien;
    private LocalDateTime thoiGianTao;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTenFile() { return tenFile; }
    public void setTenFile(String tenFile) { this.tenFile = tenFile; }
    public String getTenSheet() { return tenSheet; }
    public void setTenSheet(String tenSheet) { this.tenSheet = tenSheet; }
    public Integer getTongMaCapNhat() { return tongMaCapNhat; }
    public void setTongMaCapNhat(Integer tongMaCapNhat) { this.tongMaCapNhat = tongMaCapNhat; }
    public Integer getTongMaBoQua() { return tongMaBoQua; }
    public void setTongMaBoQua(Integer tongMaBoQua) { this.tongMaBoQua = tongMaBoQua; }
    public String getChiTiet() { return chiTiet; }
    public void setChiTiet(String chiTiet) { this.chiTiet = chiTiet; }
    public String getNguoiThucHien() { return nguoiThucHien; }
    public void setNguoiThucHien(String nguoiThucHien) { this.nguoiThucHien = nguoiThucHien; }
    public LocalDateTime getThoiGianTao() { return thoiGianTao; }
    public void setThoiGianTao(LocalDateTime thoiGianTao) { this.thoiGianTao = thoiGianTao; }
}

class LichSuKhoaCa {
    private LocalDate ngayKhoa;
    private String caLamViec;
    private String nguoiKhoa;
    private LocalDateTime thoiGianKhoa;

    public LocalDate getNgayKhoa() { return ngayKhoa; }
    public void setNgayKhoa(LocalDate ngayKhoa) { this.ngayKhoa = ngayKhoa; }
    public String getCaLamViec() { return caLamViec; }
    public void setCaLamViec(String caLamViec) { this.caLamViec = caLamViec; }
    public String getNguoiKhoa() { return nguoiKhoa; }
    public void setNguoiKhoa(String nguoiKhoa) { this.nguoiKhoa = nguoiKhoa; }
    public LocalDateTime getThoiGianKhoa() { return thoiGianKhoa; }
    public void setThoiGianKhoa(LocalDateTime thoiGianKhoa) { this.thoiGianKhoa = thoiGianKhoa; }
}
