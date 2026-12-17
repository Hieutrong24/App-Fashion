package com.example.ungdungbanthoitrang.repository;

import com.example.ungdungbanthoitrang.model.DonHang;

import java.util.List;

public class QuanLyDonHang {

    public static List<DonHang> getDanhSachDonHang() {
        return SupabaseStore.orders;
    }

    public static void themDonHang(DonHang donHang) {
        if (donHang != null) {
            SupabaseStore.orders.add(0, donHang);
        }
    }

    public static DonHang timDonHangTheoMa(String id) {
        for (DonHang donHang : SupabaseStore.orders) {
            if (donHang.getMaDonHang().equals(id)) {
                return donHang;
            }
        }

        return null;
    }
}