package com.example.ungdungbanthoitrang.repository;

import java.util.ArrayList;
import java.util.List;

public class QuanLyTimKiemTam {
    private static final List<String> lichSuTimKiem = new ArrayList<>();

    static {
        lichSuTimKiem.add("Áo thun nam");
        lichSuTimKiem.add("Váy nữ");
        lichSuTimKiem.add("Quần jean");
    }

    public static List<String> getLichSuTimKiem() {
        return lichSuTimKiem;
    }

    public static void themTuKhoa(String tuKhoa) {
        if (tuKhoa == null || tuKhoa.trim().isEmpty()) return;
        String clean = tuKhoa.trim();
        lichSuTimKiem.remove(clean); 
        lichSuTimKiem.add(0, clean); 
        if (lichSuTimKiem.size() > 10) {
            lichSuTimKiem.remove(lichSuTimKiem.size() - 1);
        }
    }

    public static void xoaTuKhoa(String tuKhoa) {
        lichSuTimKiem.remove(tuKhoa);
    }

    public static void xoaTatCa() {
        lichSuTimKiem.clear();
    }
}
