package com.example.ungdungbanthoitrang.model;

public class ChuDeGiaoDien {
    private int maChuDe = -1;
    private String tenChuDe = "";
    private String mauNen = "#FFFFFF";
    private String mauChuDao = "#006D68";
    private String mauChu = "#1F2937";
    private String ngayTao = "";
    private String ngayCapNhat = "";

    public ChuDeGiaoDien() {}

    public ChuDeGiaoDien(int maChuDe, String tenChuDe, String mauNen, String mauChuDao, String mauChu) {
        this.maChuDe = maChuDe;
        this.tenChuDe = tenChuDe;
        this.mauNen = mauNen;
        this.mauChuDao = mauChuDao;
        this.mauChu = mauChu;
    }

    public int getMaChuDe() {
        return maChuDe;
    }

    public void setMaChuDe(int maChuDe) {
        this.maChuDe = maChuDe;
    }

    public String getTenChuDe() {
        return tenChuDe;
    }

    public void setTenChuDe(String tenChuDe) {
        this.tenChuDe = tenChuDe;
    }

    public String getMauNen() {
        return mauNen;
    }

    public void setMauNen(String mauNen) {
        this.mauNen = mauNen;
    }

    public String getMauChuDao() {
        return mauChuDao;
    }

    public void setMauChuDao(String mauChuDao) {
        this.mauChuDao = mauChuDao;
    }

    public String getMauChu() {
        return mauChu;
    }

    public void setMauChu(String mauChu) {
        this.mauChu = mauChu;
    }

    public String getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(String ngayTao) {
        this.ngayTao = ngayTao;
    }

    public String getNgayCapNhat() {
        return ngayCapNhat;
    }

    public void setNgayCapNhat(String ngayCapNhat) {
        this.ngayCapNhat = ngayCapNhat;
    }
}
