package com.stapimex.baobi.model;

import java.util.Objects;

public class VaiTro {
    private Integer idVaiTro;
    private String maVaiTro;
    private String tenVaiTro;
    private String moTa;

    public VaiTro() {
    }

    public VaiTro(Integer idVaiTro, String maVaiTro, String tenVaiTro, String moTa) {
        this.idVaiTro = idVaiTro;
        this.maVaiTro = maVaiTro;
        this.tenVaiTro = tenVaiTro;
        this.moTa = moTa;
    }

    public Integer getIdVaiTro() { return idVaiTro; }
    public void setIdVaiTro(Integer idVaiTro) { this.idVaiTro = idVaiTro; }

    public String getMaVaiTro() { return maVaiTro; }
    public void setMaVaiTro(String maVaiTro) { this.maVaiTro = maVaiTro; }

    public String getTenVaiTro() { return tenVaiTro; }
    public void setTenVaiTro(String tenVaiTro) { this.tenVaiTro = tenVaiTro; }

    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }

    public boolean isAdminRole() {
        return maVaiTro != null && "ADMIN".equalsIgnoreCase(maVaiTro.trim());
    }

    @Override
    public String toString() {
        if (tenVaiTro != null && !tenVaiTro.isBlank()) {
            return (maVaiTro != null && !maVaiTro.isBlank())
                    ? tenVaiTro + " (" + maVaiTro + ")"
                    : tenVaiTro;
        }
        return maVaiTro == null ? "" : maVaiTro;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VaiTro other)) return false;
        return Objects.equals(idVaiTro, other.idVaiTro);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(idVaiTro);
    }
}
