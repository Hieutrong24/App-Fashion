package com.example.ungdungbanthoitrang.model;

public class VoucherItem {
    private final String maGiamGia;
    private final String tenVoucher;
    private final double giaTriGiam; 
    private final boolean laPhanTram; 
    private final double minDonHang;
    private final String hanSuDung;

    public VoucherItem(String maGiamGia, String tenVoucher, double giaTriGiam, boolean laPhanTram, double minDonHang, String hanSuDung) {
        this.maGiamGia = maGiamGia;
        this.tenVoucher = tenVoucher;
        this.giaTriGiam = giaTriGiam;
        this.laPhanTram = laPhanTram;
        this.minDonHang = minDonHang;
        this.hanSuDung = hanSuDung;
    }

    public String getMaGiamGia() {
        return maGiamGia;
    }

    public String getTenVoucher() {
        return tenVoucher;
    }

    public double getGiaTriGiam() {
        return giaTriGiam;
    }

    public boolean isLaPhanTram() {
        return laPhanTram;
    }

    public double getMinDonHang() {
        return minDonHang;
    }

    public String getHanSuDung() {
        return hanSuDung;
    }
}
