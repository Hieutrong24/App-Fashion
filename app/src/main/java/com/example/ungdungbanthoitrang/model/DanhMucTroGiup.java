package com.example.ungdungbanthoitrang.model;

public class DanhMucTroGiup {
    private final String maDanhMuc;
    private final String tieuDe;
    private final String moTa;

    public DanhMucTroGiup(String maDanhMuc, String tieuDe, String moTa) {
        this.maDanhMuc = maDanhMuc;
        this.tieuDe = tieuDe;
        this.moTa = moTa;
    }

    public String getMaDanhMuc() {
        return maDanhMuc;
    }

    public String getTieuDe() {
        return tieuDe;
    }

    public String getMoTa() {
        return moTa;
    }
}
