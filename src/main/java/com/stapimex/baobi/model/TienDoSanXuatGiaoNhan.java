package com.stapimex.baobi.model;

import java.math.BigDecimal;

public class TienDoSanXuatGiaoNhan {
    private Integer idTienDo;
    private Integer idDonHang;
    private BigDecimal tonRaKiem;
    private BigDecimal slChuyenAnPhu;
    private BigDecimal tonNgam;
    private BigDecimal slPhanBoMoi;
    private BigDecimal slPhanBo;
    private String lxh;
    private String tbb;
    private String khPhanBo;
    private String chuaThayBaoBi;

    public Integer getIdTienDo() { return idTienDo; }
    public void setIdTienDo(Integer idTienDo) { this.idTienDo = idTienDo; }
    public Integer getIdDonHang() { return idDonHang; }
    public void setIdDonHang(Integer idDonHang) { this.idDonHang = idDonHang; }
    public BigDecimal getTonRaKiem() { return tonRaKiem; }
    public void setTonRaKiem(BigDecimal tonRaKiem) { this.tonRaKiem = tonRaKiem; }
    public BigDecimal getSlChuyenAnPhu() { return slChuyenAnPhu; }
    public void setSlChuyenAnPhu(BigDecimal slChuyenAnPhu) { this.slChuyenAnPhu = slChuyenAnPhu; }
    public BigDecimal getTonNgam() { return tonNgam; }
    public void setTonNgam(BigDecimal tonNgam) { this.tonNgam = tonNgam; }
    public BigDecimal getSlPhanBoMoi() { return slPhanBoMoi; }
    public void setSlPhanBoMoi(BigDecimal slPhanBoMoi) { this.slPhanBoMoi = slPhanBoMoi; }
    public BigDecimal getSlPhanBo() { return slPhanBo; }
    public void setSlPhanBo(BigDecimal slPhanBo) { this.slPhanBo = slPhanBo; }
    public String getLxh() { return lxh; }
    public void setLxh(String lxh) { this.lxh = lxh; }
    public String getTbb() { return tbb; }
    public void setTbb(String tbb) { this.tbb = tbb; }
    public String getKhPhanBo() { return khPhanBo; }
    public void setKhPhanBo(String khPhanBo) { this.khPhanBo = khPhanBo; }
    public String getChuaThayBaoBi() { return chuaThayBaoBi; }
    public void setChuaThayBaoBi(String chuaThayBaoBi) { this.chuaThayBaoBi = chuaThayBaoBi; }
}
