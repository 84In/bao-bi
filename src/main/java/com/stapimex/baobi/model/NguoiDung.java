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
    private String trangThai;
    private boolean daXoa;
    private LocalDateTime thoiGianXoa;
    private LocalDateTime lanDangNhapCuoi;
    private LocalDateTime ngayTao;
    private String nguoiCapNhat;
    private LocalDateTime thoiGianCapNhat;

    public boolean isHoatDong() {
        return !daXoa && trangThai != null && "hoat_dong".equalsIgnoreCase(trangThai.trim());
    }

    public boolean isTamKhoa() {
        return !daXoa && !isHoatDong();
    }

    public boolean isDaXoa() {
        return daXoa;
    }

    public void setDaXoa(boolean daXoa) {
        this.daXoa = daXoa;
    }

    public LocalDateTime getThoiGianXoa() {
        return thoiGianXoa;
    }

    public void setThoiGianXoa(LocalDateTime thoiGianXoa) {
        this.thoiGianXoa = thoiGianXoa;
    }

    public boolean isAdmin() {
        return maVaiTro != null && "ADMIN".equalsIgnoreCase(maVaiTro.trim());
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

    public String getDisplayLabel() {
        String name = (hoTen != null && !hoTen.isBlank()) ? hoTen.trim() : tenDangNhap;
        if (maNhanVien != null && !maNhanVien.isBlank()) {
            return maNhanVien.trim() + " - " + (name == null ? "" : name);
        }
        return name == null ? "" : name;
    }
}

class PhanQuyenVaiTro {
    private Integer id;
    private Integer idVaiTro;
    private String maChucNang;
    private Boolean duocXem;
    private Boolean duocThem;
    private Boolean duocSua;
    private Boolean duocXoa;
    private Boolean duocKhoaCa;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getIdVaiTro() { return idVaiTro; }
    public void setIdVaiTro(Integer idVaiTro) { this.idVaiTro = idVaiTro; }
    public String getMaChucNang() { return maChucNang; }
    public void setMaChucNang(String maChucNang) { this.maChucNang = maChucNang; }
    public Boolean getDuocXem() { return duocXem; }
    public void setDuocXem(Boolean duocXem) { this.duocXem = duocXem; }
    public Boolean getDuocThem() { return duocThem; }
    public void setDuocThem(Boolean duocThem) { this.duocThem = duocThem; }
    public Boolean getDuocSua() { return duocSua; }
    public void setDuocSua(Boolean duocSua) { this.duocSua = duocSua; }
    public Boolean getDuocXoa() { return duocXoa; }
    public void setDuocXoa(Boolean duocXoa) { this.duocXoa = duocXoa; }
    public Boolean getDuocKhoaCa() { return duocKhoaCa; }
    public void setDuocKhoaCa(Boolean duocKhoaCa) { this.duocKhoaCa = duocKhoaCa; }
}
