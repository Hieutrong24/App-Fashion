package com.example.ungdungbanthoitrang.model;

public class DiaChiItem {
    private String maDiaChi;
    private String tenNguoiNhan;
    private String soDienThoai;
    private String diaChiChiTiet;
    private String loaiDiaChi; 
    private boolean macDinh;

    public DiaChiItem(String tenNguoiNhan, String soDienThoai, String diaChiChiTiet, String loaiDiaChi, boolean macDinh) {
        this("", tenNguoiNhan, soDienThoai, diaChiChiTiet, loaiDiaChi, macDinh);
    }

    public DiaChiItem(String maDiaChi, String tenNguoiNhan, String soDienThoai, String diaChiChiTiet, String loaiDiaChi, boolean macDinh) {
        this.maDiaChi = maDiaChi == null ? "" : maDiaChi;
        this.tenNguoiNhan = tenNguoiNhan;
        this.soDienThoai = soDienThoai;
        this.diaChiChiTiet = diaChiChiTiet;
        this.loaiDiaChi = loaiDiaChi;
        this.macDinh = macDinh;
    }

    public String getMaDiaChi() {
        return maDiaChi;
    }

    public void setMaDiaChi(String maDiaChi) {
        this.maDiaChi = maDiaChi == null ? "" : maDiaChi;
    }

    public String getTenNguoiNhan() {
        return tenNguoiNhan;
    }

    public void setTenNguoiNhan(String tenNguoiNhan) {
        this.tenNguoiNhan = tenNguoiNhan;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public String getDiaChiChiTiet() {
        return diaChiChiTiet;
    }

    public void setDiaChiChiTiet(String diaChiChiTiet) {
        this.diaChiChiTiet = diaChiChiTiet;
    }

    public String getLoaiDiaChi() {
        return loaiDiaChi;
    }

    public void setLoaiDiaChi(String loaiDiaChi) {
        this.loaiDiaChi = loaiDiaChi;
    }

    public boolean isMacDinh() {
        return macDinh;
    }

    public void setMacDinh(boolean macDinh) {
        this.macDinh = macDinh;
    }
}
