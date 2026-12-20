package com.stapimex.baobi.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class TheoDoiBaoBiFull {

    // 1 - 8: Thông tin hàng hóa & hợp đồng
    private String tenHang;              // 1_ten_hang
    private String hieuBaoBi;            // 2_hieu_bao_bi
    private String khachHang;            // 3_khach_hang
    private String hopDong;              // 4_hop_dong
    private String quiCach;              // 5_qui_cach
    private String size;                 // 6_size
    private BigDecimal apsx;             // 7_apsx
    private BigDecimal tlsx;             // 8_tlsx

    // 9 - 17: Tiến độ giao đợt, tồn kiểm, nhập/xuất & chứng nhận
    private String dot1Ngay;          // 9_dot_1_ngay
    private BigDecimal dot1SoLuong;      // 9_dot_1_so_luong
    private String dot2Ngay;          // 9_dot_2_ngay
    private BigDecimal dot2SoLuong;      // 9_dot_2_so_luong
    private String dot3Ngay;          // 9_dot_3_ngay
    private BigDecimal dot3SoLuong;      // 9_dot_3_so_luong
    private BigDecimal tonRaKiem;        // 10_ton_ra_kiem
    private BigDecimal nhap;             // 11_nhap
    private BigDecimal xuat;             // 12_xuat
    private BigDecimal slChuyenAnPhu;    // 13_sl_chuyen_an_phu
    private BigDecimal slThungCanBaoGoiThem; // 14_sl_thung_can_bao_goi_them
    private BigDecimal slThungCanNhanThem;    // 15_sl_thung_can_nhan_them
    private String chungNhan;            // 16_chung_nhan
    private String thoiGianHoanThanh;    // 17_thoi_gian_hoan_thanh

    // 18 - 36: Vật tư, định mức, phân bổ, phiếu lãnh & tồn kho
    private String maVatTu;              // 18_ma_vat_tu
    private String tenVatTu;             // 19_ten_vat_tu
    private String dvt;                  // 20_dvt
    private BigDecimal soLuongTheoDinhMuc;  // 21_so_luong_theo_dinh_muc
    private BigDecimal soLuongLanhTheoHd;    // 22_so_luong_lanh_theo_hd
    private BigDecimal tonNgam;              // 23_ton_ngam
    private BigDecimal slPhanBoMoi;        // 24_sl_phan_bo_moi
    private BigDecimal slPhanBo;           // 25_sl_phan_bo
    private BigDecimal lxh;                  // 26_lxh
    private BigDecimal tbb;                  // 27_tbb
    private BigDecimal khPhanBo;             // 28_kh_phan_bo
    private BigDecimal tongSlGoiYLanhBb;   // 29_tong_sl_goi_y_lanh_bb
    private BigDecimal soLuongCanLay;        // 30_so_luong_can_lay
    private String loaiPhieu;              // 31_loai_phieu
    private String chuaThayBaoBi;          // 32_chua_thay_bao_bi
    private String ghiChu;                 // 33_ghi_chu
    private String trangThai;              // 34_trang_thai
    private BigDecimal tonKhoVatTu;        // 35_ton_kho_vat_tu
    private BigDecimal tonKhoTong;         // 36_ton_kho_tong

    private long id;
    private long idDonHang;
    private long idVatTu;

    private long version = 1;
    private String updatedBy;
    private java.sql.Timestamp updatedAt;

    private long pbVersion = 1;
    private String pbUpdatedBy;
    private long clVersion = 0;
    private String clUpdatedBy;

    public String getTenHang() { return tenHang; }
    public void setTenHang(String tenHang) { this.tenHang = tenHang; }

    public String getHieuBaoBi() { return hieuBaoBi; }
    public void setHieuBaoBi(String hieuBaoBi) { this.hieuBaoBi = hieuBaoBi; }

    public String getKhachHang() { return khachHang; }
    public void setKhachHang(String khachHang) { this.khachHang = khachHang; }

    public String getHopDong() { return hopDong; }
    public void setHopDong(String hopDong) { this.hopDong = hopDong; }

    public String getQuiCach() { return quiCach; }
    public void setQuiCach(String quiCach) { this.quiCach = quiCach; }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    public BigDecimal getApsx() { return apsx; }
    public void setApsx(BigDecimal apsx) { this.apsx = apsx; }

    public BigDecimal getTlsx() { return tlsx; }
    public void setTlsx(BigDecimal tlsx) { this.tlsx = tlsx; }

    public String getDot1Ngay() { return dot1Ngay; }
    public void setDot1Ngay(String dot1Ngay) { this.dot1Ngay = dot1Ngay; }

    public BigDecimal getDot1SoLuong() { return dot1SoLuong; }
    public void setDot1SoLuong(BigDecimal dot1SoLuong) { this.dot1SoLuong = dot1SoLuong; }

    public String getDot2Ngay() { return dot2Ngay; }
    public void setDot2Ngay(String dot2Ngay) { this.dot2Ngay = dot2Ngay; }

    public BigDecimal getDot2SoLuong() { return dot2SoLuong; }
    public void setDot2SoLuong(BigDecimal dot2SoLuong) { this.dot2SoLuong = dot2SoLuong; }

    public String getDot3Ngay() { return dot3Ngay; }
    public void setDot3Ngay(String dot3Ngay) { this.dot3Ngay = dot3Ngay; }

    public BigDecimal getDot3SoLuong() { return dot3SoLuong; }
    public void setDot3SoLuong(BigDecimal dot3SoLuong) { this.dot3SoLuong = dot3SoLuong; }

    public BigDecimal getTonRaKiem() { return tonRaKiem; }
    public void setTonRaKiem(BigDecimal tonRaKiem) { this.tonRaKiem = tonRaKiem; }

    public BigDecimal getNhap() { return nhap; }
    public void setNhap(BigDecimal nhap) { this.nhap = nhap; }

    public BigDecimal getXuat() { return xuat; }
    public void setXuat(BigDecimal xuat) { this.xuat = xuat; }

    public BigDecimal getSlChuyenAnPhu() { return slChuyenAnPhu; }
    public void setSlChuyenAnPhu(BigDecimal slChuyenAnPhu) { this.slChuyenAnPhu = slChuyenAnPhu; }

    public BigDecimal getSlThungCanBaoGoiThem() { return slThungCanBaoGoiThem; }
    public void setSlThungCanBaoGoiThem(BigDecimal slThungCanBaoGoiThem) { this.slThungCanBaoGoiThem = slThungCanBaoGoiThem; }

    public BigDecimal getSlThungCanNhanThem() { return slThungCanNhanThem; }
    public void setSlThungCanNhanThem(BigDecimal slThungCanNhanThem) { this.slThungCanNhanThem = slThungCanNhanThem; }

    public String getChungNhan() { return chungNhan; }
    public void setChungNhan(String chungNhan) { this.chungNhan = chungNhan; }

    public String getThoiGianHoanThanh() { return thoiGianHoanThanh; }
    public void setThoiGianHoanThanh(String thoiGianHoanThanh) { this.thoiGianHoanThanh = thoiGianHoanThanh; }

    public String getMaVatTu() { return maVatTu; }
    public void setMaVatTu(String maVatTu) { this.maVatTu = maVatTu; }

    public String getTenVatTu() { return tenVatTu; }
    public void setTenVatTu(String tenVatTu) { this.tenVatTu = tenVatTu; }

    public String getDvt() { return dvt; }
    public void setDvt(String dvt) { this.dvt = dvt; }

    public BigDecimal getSoLuongTheoDinhMuc() { return soLuongTheoDinhMuc; }
    public void setSoLuongTheoDinhMuc(BigDecimal soLuongTheoDinhMuc) { this.soLuongTheoDinhMuc = soLuongTheoDinhMuc; }

    public BigDecimal getSoLuongLanhTheoHd() { return soLuongLanhTheoHd; }
    public void setSoLuongLanhTheoHd(BigDecimal soLuongLanhTheoHd) { this.soLuongLanhTheoHd = soLuongLanhTheoHd; }

    public BigDecimal getTonNgam() { return tonNgam; }
    public void setTonNgam(BigDecimal tonNgam) { this.tonNgam = tonNgam; }

    public BigDecimal getSlPhanBoMoi() { return slPhanBoMoi; }
    public void setSlPhanBoMoi(BigDecimal slPhanBoMoi) { this.slPhanBoMoi = slPhanBoMoi; }

    public BigDecimal getSlPhanBo() { return slPhanBo; }
    public void setSlPhanBo(BigDecimal slPhanBo) { this.slPhanBo = slPhanBo; }

    public BigDecimal getLxh() { return lxh; }
    public void setLxh(BigDecimal lxh) { this.lxh = lxh; }

    public BigDecimal getTbb() { return tbb; }
    public void setTbb(BigDecimal tbb) { this.tbb = tbb; }

    public BigDecimal getKhPhanBo() { return khPhanBo; }
    public void setKhPhanBo(BigDecimal khPhanBo) { this.khPhanBo = khPhanBo; }

    public BigDecimal getTongSlGoiYLanhBb() { return tongSlGoiYLanhBb; }
    public void setTongSlGoiYLanhBb(BigDecimal tongSlGoiYLanhBb) { this.tongSlGoiYLanhBb = tongSlGoiYLanhBb; }

    public BigDecimal getSoLuongCanLay() { return soLuongCanLay; }
    public void setSoLuongCanLay(BigDecimal soLuongCanLay) { this.soLuongCanLay = soLuongCanLay; }

    public String getLoaiPhieu() { return loaiPhieu; }
    public void setLoaiPhieu(String loaiPhieu) { this.loaiPhieu = loaiPhieu; }

    public String getChuaThayBaoBi() { return chuaThayBaoBi; }
    public void setChuaThayBaoBi(String chuaThayBaoBi) { this.chuaThayBaoBi = chuaThayBaoBi; }

    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }

    public BigDecimal getTonKhoVatTu() { return tonKhoVatTu; }
    public void setTonKhoVatTu(BigDecimal tonKhoVatTu) { this.tonKhoVatTu = tonKhoVatTu; }

    public BigDecimal getTonKhoTong() { return tonKhoTong; }
    public void setTonKhoTong(BigDecimal tonKhoTong) { this.tonKhoTong = tonKhoTong; }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getIdDonHang() { return idDonHang; }
    public void setIdDonHang(long idDonHang) { this.idDonHang = idDonHang; }

    public long getIdVatTu() { return idVatTu; }
    public void setIdVatTu(long idVatTu) { this.idVatTu = idVatTu; }

    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }

    public java.sql.Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(java.sql.Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public long getPbVersion() { return pbVersion; }
    public void setPbVersion(long pbVersion) { this.pbVersion = pbVersion; }

    public String getPbUpdatedBy() { return pbUpdatedBy; }
    public void setPbUpdatedBy(String pbUpdatedBy) { this.pbUpdatedBy = pbUpdatedBy; }

    public long getClVersion() { return clVersion; }
    public void setClVersion(long clVersion) { this.clVersion = clVersion; }

    public String getClUpdatedBy() { return clUpdatedBy; }
    public void setClUpdatedBy(String clUpdatedBy) { this.clUpdatedBy = clUpdatedBy; }
}

class ViewXuatHopDong {
    private Long idChuyen;
    private String soPhieu;
    private Long idNhatKyNguon;
    private Long idNhatKyDich;
    private Long idDonHangNguon;
    private String hopDongNguon;
    private String tenHangNguon;
    private String quiCachNguon;
    private String sizeNguon;
    private Long idDonHangDich;
    private String hopDongDich;
    private String tenHangDich;
    private String quiCachDich;
    private String sizeDich;
    private Long idVatTu;
    private String maVatTu;
    private BigDecimal soLuongChuyen;
    private String nguoiThucHien;
    private String ghiChu;
    private LocalDateTime thoiGianChuyen;

    public Long getIdChuyen() { return idChuyen; }
    public void setIdChuyen(Long idChuyen) { this.idChuyen = idChuyen; }
    public String getSoPhieu() { return soPhieu; }
    public void setSoPhieu(String soPhieu) { this.soPhieu = soPhieu; }
    public Long getIdNhatKyNguon() { return idNhatKyNguon; }
    public void setIdNhatKyNguon(Long idNhatKyNguon) { this.idNhatKyNguon = idNhatKyNguon; }
    public Long getIdNhatKyDich() { return idNhatKyDich; }
    public void setIdNhatKyDich(Long idNhatKyDich) { this.idNhatKyDich = idNhatKyDich; }
    public Long getIdDonHangNguon() { return idDonHangNguon; }
    public void setIdDonHangNguon(Long idDonHangNguon) { this.idDonHangNguon = idDonHangNguon; }
    public String getHopDongNguon() { return hopDongNguon; }
    public void setHopDongNguon(String hopDongNguon) { this.hopDongNguon = hopDongNguon; }
    public String getTenHangNguon() { return tenHangNguon; }
    public void setTenHangNguon(String tenHangNguon) { this.tenHangNguon = tenHangNguon; }
    public String getQuiCachNguon() { return quiCachNguon; }
    public void setQuiCachNguon(String quiCachNguon) { this.quiCachNguon = quiCachNguon; }
    public String getSizeNguon() { return sizeNguon; }
    public void setSizeNguon(String sizeNguon) { this.sizeNguon = sizeNguon; }
    public Long getIdDonHangDich() { return idDonHangDich; }
    public void setIdDonHangDich(Long idDonHangDich) { this.idDonHangDich = idDonHangDich; }
    public String getHopDongDich() { return hopDongDich; }
    public void setHopDongDich(String hopDongDich) { this.hopDongDich = hopDongDich; }
    public String getTenHangDich() { return tenHangDich; }
    public void setTenHangDich(String tenHangDich) { this.tenHangDich = tenHangDich; }
    public String getQuiCachDich() { return quiCachDich; }
    public void setQuiCachDich(String quiCachDich) { this.quiCachDich = quiCachDich; }
    public String getSizeDich() { return sizeDich; }
    public void setSizeDich(String sizeDich) { this.sizeDich = sizeDich; }
    public Long getIdVatTu() { return idVatTu; }
    public void setIdVatTu(Long idVatTu) { this.idVatTu = idVatTu; }
    public String getMaVatTu() { return maVatTu; }
    public void setMaVatTu(String maVatTu) { this.maVatTu = maVatTu; }
    public BigDecimal getSoLuongChuyen() { return soLuongChuyen; }
    public void setSoLuongChuyen(BigDecimal soLuongChuyen) { this.soLuongChuyen = soLuongChuyen; }
    public String getNguoiThucHien() { return nguoiThucHien; }
    public void setNguoiThucHien(String nguoiThucHien) { this.nguoiThucHien = nguoiThucHien; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
    public LocalDateTime getThoiGianChuyen() { return thoiGianChuyen; }
    public void setThoiGianChuyen(LocalDateTime thoiGianChuyen) { this.thoiGianChuyen = thoiGianChuyen; }


}