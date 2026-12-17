package com.example.ungdungbanthoitrang.repository;

import com.example.ungdungbanthoitrang.model.VoucherItem;

import java.util.List;

public class QuanLyVoucher {

    private static VoucherItem selected;

    public static List<VoucherItem> getDanhSachVoucher() {
        return SupabaseStore.vouchers;
    }

    public static VoucherItem timVoucher(String code) {
        for (VoucherItem voucher : SupabaseStore.vouchers) {
            if (voucher.getMaGiamGia().equalsIgnoreCase(code.trim())) {
                return voucher;
            }
        }

        return null;
    }

    public static VoucherItem getVoucherDangChon() {
        return selected;
    }

    public static void setVoucherDangChon(VoucherItem voucher) {
        selected = voucher;
    }

    public static double tinhTienGiam(double total, VoucherItem voucher) {
        if (voucher == null || total < voucher.getMinDonHang()) {
            return 0;
        }

        double tienGiam;

        if (voucher.isLaPhanTram()) {
            tienGiam = total * voucher.getGiaTriGiam();
        } else {
            tienGiam = voucher.getGiaTriGiam();
        }

        return Math.min(total, tienGiam);
    }
}