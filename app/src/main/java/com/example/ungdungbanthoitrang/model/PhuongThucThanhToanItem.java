package com.example.ungdungbanthoitrang.model;

public class PhuongThucThanhToanItem {
    private final String id;
    private final String tenPhuongThuc;
    private final String thongTinChe;
    private final boolean macDinh;

    public PhuongThucThanhToanItem(String id, String tenPhuongThuc, String bonSoCuoi, boolean macDinh) {
        this.id = id;
        this.tenPhuongThuc = tenPhuongThuc;
        this.thongTinChe = bonSoCuoi.isEmpty() ? "" : "•••• " + bonSoCuoi;
        this.macDinh = macDinh;
    }

    public String getId() {
        return id;
    }

    public String getTenPhuongThuc() {
        return tenPhuongThuc;
    }

    public String getThongTinChe() {
        return thongTinChe;
    }

    public boolean isMacDinh() {
        return macDinh;
    }

}
