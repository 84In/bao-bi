package com.stapimex.baobi.model;

import java.time.LocalDateTime;

public class NguoiDung {

    private Integer idNguoiDung;
    private String maNhanVien;
    private String hoTen;
    private String tenDangNhap;
    private String matKhauHash;
    private String boPhan;
    private Integer idVaiTro;
    private String maVaiTro;
    private String tenVaiTro;
    private String trangThai; // "hoat_dong" | "tam_khoa"
    private LocalDateTime lanDangNhapCuoi;
    private LocalDateTime ngayTao;
    private String nguoiCapNhat;
    private LocalDateTime thoiGianCapNhat;

    public boolean isHoatDong() {
        return "hoat_dong".equalsIgnoreCase(trangThai);
    }

    public String getDisplayLabel() {
        if (hoTen == null || hoTen.isBlank()) {
            return tenDangNhap == null ? "" : tenDangNhap;
        }
        return (maNhanVien == null || maNhanVien.isBlank())
                ? hoTen
                : hoTen + " (" + maNhanVien + ")";
    }

    public Integer getIdNguoiDung() { return idNguoiDung; }
    public void setIdNguoiDung(Integer idNguoiDung) { this.idNguoiDung = idNguoiDung; }

    public String getMaNhanVien() { return maNhanVien; }
    public void setMaNhanVien(String maNhanVien) { this.maNhanVien = maNhanVien; }

    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }

    public String getTenDangNhap() { return tenDangNhap; }
    public void setTenDangNhap(String tenDangNhap) { this.tenDangNhap = tenDangNhap; }

    public String getMatKhauHash() { return matKhauHash; }
    public void setMatKhauHash(String matKhauHash) { this.matKhauHash = matKhauHash; }

    public String getBoPhan() { return boPhan; }
    public void setBoPhan(String boPhan) { this.boPhan = boPhan; }

    public Integer getIdVaiTro() { return idVaiTro; }
    public void setIdVaiTro(Integer idVaiTro) { this.idVaiTro = idVaiTro; }

    public String getMaVaiTro() { return maVaiTro; }
    public void setMaVaiTro(String maVaiTro) { this.maVaiTro = maVaiTro; }

    public String getTenVaiTro() { return tenVaiTro; }
    public void setTenVaiTro(String tenVaiTro) { this.tenVaiTro = tenVaiTro; }

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }

    public LocalDateTime getLanDangNhapCuoi() { return lanDangNhapCuoi; }
    public void setLanDangNhapCuoi(LocalDateTime lanDangNhapCuoi) { this.lanDangNhapCuoi = lanDangNhapCuoi; }

    public LocalDateTime getNgayTao() { return ngayTao; }
    public void setNgayTao(LocalDateTime ngayTao) { this.ngayTao = ngayTao; }

    public String getNguoiCapNhat() { return nguoiCapNhat; }
    public void setNguoiCapNhat(String nguoiCapNhat) { this.nguoiCapNhat = nguoiCapNhat; }

    public LocalDateTime getThoiGianCapNhat() { return thoiGianCapNhat; }
    public void setThoiGianCapNhat(LocalDateTime thoiGianCapNhat) { this.thoiGianCapNhat = thoiGianCapNhat; }
}