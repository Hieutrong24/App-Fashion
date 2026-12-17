package com.example.ungdungbanthoitrang.repository;

import android.content.Context;

import com.example.ungdungbanthoitrang.model.DiaChiItem;

import java.util.ArrayList;
import java.util.List;

public class QuanLyTaiKhoanTam {

    private static String hoTen = "";
    private static String soDienThoai = "";
    private static String email = "";
    private static String ngaySinh = "";
    private static String gioiTinh = "";
    private static String anhDaiDien = "";
    private static boolean nhanThongBao = true;

    private static final List<DiaChiItem> danhSachDiaChi = new ArrayList<>();

    public static String getAnhDaiDien() {
        return anhDaiDien;
    }

    public static void setAnhDaiDien(String url) {
        QuanLyTaiKhoanTam.anhDaiDien = url != null ? url : "";
    }

    public static void setAnhDaiDien(Context context, String url) {
        QuanLyTaiKhoanTam.anhDaiDien = url != null ? url : "";

        if (context != null) {
            context.getSharedPreferences("user_profile_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("user_avatar", QuanLyTaiKhoanTam.anhDaiDien)
                    .apply();
        }
    }

    public static void restoreAvatar(Context context) {
        if (context != null && (anhDaiDien == null || anhDaiDien.isEmpty())) {
            anhDaiDien = context
                    .getSharedPreferences("user_profile_prefs", Context.MODE_PRIVATE)
                    .getString("user_avatar", "");
        }
    }

    public static void clearAvatar(Context context) {
        anhDaiDien = "";

        if (context != null) {
            context.getSharedPreferences("user_profile_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .remove("user_avatar")
                    .apply();
        }
    }

    public static String getHoTen() {
        return hoTen;
    }

    public static void setHoTen(String hoTen) {
        QuanLyTaiKhoanTam.hoTeng(hoTen);
    }

    private static void hoTeng(String hoTen) {
        QuanLyTaiKhoanTam.hoTen = hoTen;
    }

    public static String getSoDienThoai() {
        return soDienThoai;
    }

    public static void setSoDienThoai(String soDienThoai) {
        QuanLyTaiKhoanTam.soDienThoai = soDienThoai;
    }

    public static String getEmail() {
        return email;
    }

    public static void setEmail(String email) {
        QuanLyTaiKhoanTam.email = email;
    }

    public static String getNgaySinh() {
        return ngaySinh;
    }

    public static void setNgaySinh(String ngaySinh) {
        QuanLyTaiKhoanTam.ngaySinh = ngaySinh;
    }

    public static String getGioiTinh() {
        return gioiTinh;
    }

    public static void setGioiTinh(String gioiTinh) {
        QuanLyTaiKhoanTam.gioiTinh = gioiTinh;
    }

    public static boolean isNhanThongBao() {
        return nhanThongBao;
    }

    public static void setNhanThongBao(boolean nhanThongBao) {
        QuanLyTaiKhoanTam.nhanThongBao = nhanThongBao;
    }

    public static List<DiaChiItem> getDanhSachDiaChi() {
        return danhSachDiaChi;
    }

}
