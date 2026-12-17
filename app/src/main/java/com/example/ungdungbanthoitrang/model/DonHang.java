package com.example.ungdungbanthoitrang.model;

import java.util.List;

public class DonHang {
    private String maDonHang;
    private String ngayDat;
    private String trangThai; 
    private List<MucGioHang> danhSachSanPham;
    private double tamTinh;
    private double phiVanChuyen;
    private double tongTien;
    private String tenNguoiNhan;
    private String sdtNguoiNhan;
    private String diaChiNhan;
    private String phuongThucThanhToan;
    private String phuongThucVanChuyen;

    public DonHang(String maDonHang, String ngayDat, String trangThai, List<MucGioHang> danhSachSanPham,
                   double tamTinh, double phiVanChuyen, double tongTien,
                   String tenNguoiNhan, String sdtNguoiNhan, String diaChiNhan,
                   String phuongThucThanhToan, String phuongThucVanChuyen) {
        this.maDonHang = maDonHang;
        this.ngayDat = ngayDat;
        this.trangThai = trangThai;
        this.danhSachSanPham = danhSachSanPham;
        this.tamTinh = tamTinh;
        this.phiVanChuyen = phiVanChuyen;
        this.tongTien = tongTien;
        this.tenNguoiNhan = tenNguoiNhan;
        this.sdtNguoiNhan = sdtNguoiNhan;
        this.diaChiNhan = diaChiNhan;
        this.phuongThucThanhToan = phuongThucThanhToan;
        this.phuongThucVanChuyen = phuongThucVanChuyen;
    }

    public String getMaDonHang() {
        return maDonHang;
    }

    public void setMaDonHang(String maDonHang) {
        this.maDonHang = maDonHang;
    }

    public String getNgayDat() {
        return ngayDat;
    }

    public void setNgayDat(String ngayDat) {
        this.ngayDat = ngayDat;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public List<MucGioHang> getDanhSachSanPham() {
        return danhSachSanPham;
    }

    public void setDanhSachSanPham(List<MucGioHang> danhSachSanPham) {
        this.danhSachSanPham = danhSachSanPham;
    }

    public double getTamTinh() {
        return tamTinh;
    }

    public void setTamTinh(double tamTinh) {
        this.tamTinh = tamTinh;
    }

    public double getPhiVanChuyen() {
        return phiVanChuyen;
    }

    public void setPhiVanChuyen(double phiVanChuyen) {
        this.phiVanChuyen = phiVanChuyen;
    }

    public double getTongTien() {
        return tongTien;
    }

    public void setTongTien(double tongTien) {
        this.tongTien = tongTien;
    }

    public String getTenNguoiNhan() {
        return tenNguoiNhan;
    }

    public void setTenNguoiNhan(String tenNguoiNhan) {
        this.tenNguoiNhan = tenNguoiNhan;
    }

    public String getSdtNguoiNhan() {
        return sdtNguoiNhan;
    }

    public void setSdtNguoiNhan(String sdtNguoiNhan) {
        this.sdtNguoiNhan = sdtNguoiNhan;
    }

    public String getDiaChiNhan() {
        return diaChiNhan;
    }

    public void setDiaChiNhan(String diaChiNhan) {
        this.diaChiNhan = diaChiNhan;
    }

    public String getPhuongThucThanhToan() {
        return phuongThucThanhToan;
    }

    public void setPhuongThucThanhToan(String phuongThucThanhToan) {
        this.phuongThucThanhToan = phuongThucThanhToan;
    }

    public String getPhuongThucVanChuyen() {
        return phuongThucVanChuyen;
    }

    public void setPhuongThucVanChuyen(String phuongThucVanChuyen) {
        this.phuongThucVanChuyen = phuongThucVanChuyen;
    }

    private double giamGia;
    private String trangThaiThanhToan="pending";
    private java.util.List<java.util.Map<String,Object>> lichSu=new java.util.ArrayList<>();
    public double getGiamGia(){return giamGia;}
    public void setGiamGia(double d){giamGia=d;}
    public String getTrangThaiThanhToan(){return trangThaiThanhToan;}
    public void setTrangThaiThanhToan(String s){trangThaiThanhToan=s;}
    public java.util.List<java.util.Map<String,Object>> getLichSu(){return lichSu;}
    public void setLichSu(java.util.List<java.util.Map<String,Object>> s){lichSu=s;}

    private long createdAt;
    public long getCreatedAt(){return createdAt;}
    public void setCreatedAt(long n){createdAt=n;}
}
