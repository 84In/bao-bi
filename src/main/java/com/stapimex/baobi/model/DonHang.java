package com.stapimex.baobi.model;

import java.time.LocalDate;

public class DonHang {
    private Long idDonHang;
    private String tenHang;
    private String hieuBB;
    private String khachHang;
    private String hopDong;
    private String quiTrinh, quiCach, size, ngayHACCP, truyXuat, apsx, chungNhan, ghiChu, nguoiCapNhat;
    private Integer tlsx;
    private LocalDate thoiGianHoanThanh, ngayTao, thoiGianCapNhat;
    private TrangThaiDonHang trangThai = TrangThaiDonHang.DANG_XU_LY;

    public DonHang() {
    }

    public Long getIdDonHang() {
        return idDonHang;
    }

    public void setIdDonHang(Long idDonHang) {
        this.idDonHang = idDonHang;
    }

    public String getTenHang() {
        return tenHang;
    }

    public void setTenHang(String tenHang) {
        this.tenHang = tenHang;
    }

    public String getHieuBB() {
        return hieuBB;
    }

    public void setHieuBB(String hieuBB) {
        this.hieuBB = hieuBB;
    }

    public String getKhachHang() {
        return khachHang;
    }

    public void setKhachHang(String khachHang) {
        this.khachHang = khachHang;
    }

    public String getHopDong() {
        return hopDong;
    }

    public void setHopDong(String hopDong) {
        this.hopDong = hopDong;
    }

    public String getQuiTrinh() {
        return quiTrinh;
    }

    public void setQuiTrinh(String quiTrinh) {
        this.quiTrinh = quiTrinh;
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

    public String getNgayHACCP() {
        return ngayHACCP;
    }

    public void setNgayHACCP(String ngayHACCP) {
        this.ngayHACCP = ngayHACCP;
    }

    public String getTruyXuat() {
        return truyXuat;
    }

    public void setTruyXuat(String truyXuat) {
        this.truyXuat = truyXuat;
    }

    public String getApsx() {
        return apsx;
    }

    public void setApsx(String apsx) {
        this.apsx = apsx;
    }

    public String getChungNhan() {
        return chungNhan;
    }

    public void setChungNhan(String chungNhan) {
        this.chungNhan = chungNhan;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public String getNguoiCapNhat() {
        return nguoiCapNhat;
    }

    public void setNguoiCapNhat(String nguoiCapNhat) {
        this.nguoiCapNhat = nguoiCapNhat;
    }

    public Integer getTlsx() {
        return tlsx;
    }

    public void setTlsx(Integer tlsx) {
        this.tlsx = tlsx;
    }

    public LocalDate getThoiGianHoanThanh() {
        return thoiGianHoanThanh;
    }

    public void setThoiGianHoanThanh(LocalDate thoiGianHoanThanh) {
        this.thoiGianHoanThanh = thoiGianHoanThanh;
    }

    public LocalDate getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(LocalDate ngayTao) {
        this.ngayTao = ngayTao;
    }

    public LocalDate getThoiGianCapNhat() {
        return thoiGianCapNhat;
    }

    public void setThoiGianCapNhat(LocalDate thoiGianCapNhat) {
        this.thoiGianCapNhat = thoiGianCapNhat;
    }

    public TrangThaiDonHang getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiDonHang trangThai) {
        this.trangThai = trangThai;
    }
}
