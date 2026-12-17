package com.example.ungdungbanthoitrang.repository;

public class QuanLyDatHangTam {
    private static String tenNguoiNhan = "";
    private static String soDienThoaiNhan = "";
    private static String diaChiChiTiet = "";
    private static String maDiaChi = "";
    private static boolean diaChiDuocChonTuongMinh;

    private static String tenVanChuyen = "Giao hàng tiêu chuẩn (3–5 ngày)";
    private static double phiVanChuyen = 15000;

    private static String tenThanhToan = "Thanh toán khi nhận hàng (COD)";

    private static String maDonHengDaDat = "";

    public static String getTenNguoiNhan() {
        return tenNguoiNhan;
    }

    public static void setTenNguoiNhan(String tenNguoiNhan) {
        QuanLyDatHangTam.tenNguoiNhan = tenNguoiNhan;
    }

    public static String getSoDienThoaiNhan() {
        return soDienThoaiNhan;
    }

    public static void setSoDienThoaiNhan(String soDienThoaiNhan) {
        QuanLyDatHangTam.soDienThoaiNhan = soDienThoaiNhan;
    }

    public static String getDiaChiChiTiet() {
        return diaChiChiTiet;
    }

    public static void setDiaChiChiTiet(String diaChiChiTiet) {
        QuanLyDatHangTam.diaChiChiTiet = diaChiChiTiet;
    }

    public static String getMaDiaChi() {
        return maDiaChi;
    }

    public static void setMaDiaChi(String maDiaChi) {
        QuanLyDatHangTam.maDiaChi = maDiaChi == null ? "" : maDiaChi;
        diaChiDuocChonTuongMinh = !QuanLyDatHangTam.maDiaChi.isEmpty();
    }

    public static void setMaDiaChiMacDinh(String maDiaChi) {
        QuanLyDatHangTam.maDiaChi = maDiaChi == null ? "" : maDiaChi;
        diaChiDuocChonTuongMinh = false;
    }

    public static boolean isDiaChiDuocChonTuongMinh() {
        return diaChiDuocChonTuongMinh && !maDiaChi.isEmpty();
    }

    public static String getTenVanChuyen() {
        return tenVanChuyen;
    }

    public static void setTenVanChuyen(String tenVanChuyen) {
        QuanLyDatHangTam.tenVanChuyen = tenVanChuyen;
    }

    public static double getPhiVanChuyen() {
        return phiVanChuyen;
    }

    public static void setPhiVanChuyen(double phiVanChuyen) {
        QuanLyDatHangTam.phiVanChuyen = phiVanChuyen;
    }

    public static String getTenThanhToan() {
        return tenThanhToan;
    }

    public static void setTenThanhToan(String tenThanhToan) {
        QuanLyDatHangTam.tenThanhToan = tenThanhToan;
    }

    public static String getMaDonHengDaDat() {
        return maDonHengDaDat;
    }

    public static void setMaDonHengDaDat(String maDonHengDaDat) {
        QuanLyDatHangTam.maDonHengDaDat = maDonHengDaDat;
    }
}
