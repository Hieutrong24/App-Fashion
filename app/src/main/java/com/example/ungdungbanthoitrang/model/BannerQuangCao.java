package com.example.ungdungbanthoitrang.model;

public class BannerQuangCao {
    private String id = "";
    private String tieuDe = "";
    private String moTa = "";
    private String duongDanAnh = "";
    private String duongDanVideo = "";
    private int thuTu = 0;
    private boolean hoatDong = true;
    private String linkLienKet = "";

    public BannerQuangCao() {}

    public BannerQuangCao(String id, String tieuDe, String moTa, String duongDanAnh, String duongDanVideo, int thuTu, boolean hoatDong) {
        this.id = id;
        this.tieuDe = tieuDe;
        this.moTa = moTa;
        this.duongDanAnh = duongDanAnh;
        this.duongDanVideo = duongDanVideo;
        this.thuTu = thuTu;
        this.hoatDong = hoatDong;
    }

    public boolean isVideo() {
        return duongDanVideo != null && !duongDanVideo.trim().isEmpty();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTieuDe() {
        return tieuDe;
    }

    public void setTieuDe(String tieuDe) {
        this.tieuDe = tieuDe;
    }

    public String getMoTa() {
        return moTa;
    }

    public void setMoTa(String moTa) {
        this.moTa = moTa;
    }

    public String getDuongDanAnh() {
        return duongDanAnh;
    }

    public void setDuongDanAnh(String duongDanAnh) {
        this.duongDanAnh = duongDanAnh;
    }

    public String getDuongDanVideo() {
        return duongDanVideo;
    }

    public void setDuongDanVideo(String duongDanVideo) {
        this.duongDanVideo = duongDanVideo;
    }

    public int getThuTu() {
        return thuTu;
    }

    public void setThuTu(int thuTu) {
        this.thuTu = thuTu;
    }

    public boolean isHoatDong() {
        return hoatDong;
    }

    public void setHoatDong(boolean hoatDong) {
        this.hoatDong = hoatDong;
    }

    public String getLinkLienKet() {
        return linkLienKet;
    }

    public void setLinkLienKet(String linkLienKet) {
        this.linkLienKet = linkLienKet;
    }
}
