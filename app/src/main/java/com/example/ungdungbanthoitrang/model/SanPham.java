package com.example.ungdungbanthoitrang.model;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SanPham {
    private String id;
    private String maDanhMuc;
    private String maDanhMucId;
    private final String tenSanPham;
    private final String giaSanPham;
    private double giaSo;
    private double giaNiemYetSo;
    private double diemDanhGiaTrungBinh;
    private int soLuotDanhGia;
    private int soLuongDaBan;
    private java.util.List<java.util.Map<String, Object>> variantPricing = new java.util.ArrayList<>();
    private final Map<String, Map<String, Integer>> tonKhoBienThe = new HashMap<>();
    private boolean daTaiTonKhoBienThe;
    private final int anhResId;
    private String moTa;
    private boolean isYeuThich;

    
    public SanPham(String tenSanPham, String giaSanPham, int anhResId, boolean isYeuThich) {
        this.id = String.valueOf(tenSanPham.hashCode());
        this.maDanhMuc = "NAM";
        this.tenSanPham = tenSanPham;
        this.giaSanPham = giaSanPham;
        this.giaSo = parseGia(giaSanPham);
        this.anhResId = anhResId;
        this.moTa = "Sản phẩm thời trang cao cấp, thiết kế hiện đại, chất liệu thoáng mát và độ bền cao.";
        this.isYeuThich = isYeuThich;
    }

    
    public SanPham(String id, String maDanhMuc, String tenSanPham, double giaSo, int anhResId, String moTa) {
        this.id = id;
        this.maDanhMuc = maDanhMuc;
        this.tenSanPham = tenSanPham;
        this.giaSo = giaSo;
        this.giaSanPham = formatGia(giaSo);
        this.anhResId = anhResId;
        this.moTa = moTa;
        this.isYeuThich = false;
    }

    private static double parseGia(String giaStr) {
        try {
            String clean = giaStr.replaceAll("[^0-9]", "");
            return Double.parseDouble(clean);
        } catch (Exception e) {
            return 200000;
        }
    }

    public static String formatGia(double gia) {
        long giaLong = (long) gia;
        return String.format(Locale.getDefault(), "%,d đ", giaLong).replace(',', '.');
    }

    public String getId() {
        return id != null ? id : String.valueOf(tenSanPham.hashCode());
    }

    public String getMaDanhMuc() {
        return maDanhMuc;
    }

    public String getMaDanhMucId() {
        return maDanhMucId;
    }

    public void setMaDanhMucId(String maDanhMucId) {
        this.maDanhMucId = maDanhMucId;
    }

    public String getTenSanPham() {
        return tenSanPham;
    }

    public String getGiaSanPham() {
        return giaSanPham;
    }

    public double getGiaSo() {
        return giaSo;
    }

    public double getGiaNiemYetSo() {
        return giaNiemYetSo;
    }

    public void setGiaNiemYetSo(double giaNiemYetSo) {
        this.giaNiemYetSo = giaNiemYetSo;
    }

    public double getDiemDanhGiaTrungBinh() {
        return diemDanhGiaTrungBinh;
    }

    public void setDiemDanhGiaTrungBinh(double diemDanhGiaTrungBinh) {
        this.diemDanhGiaTrungBinh = diemDanhGiaTrungBinh;
    }

    public int getSoLuotDanhGia() {
        return soLuotDanhGia;
    }

    public void setSoLuotDanhGia(int soLuotDanhGia) {
        this.soLuotDanhGia = soLuotDanhGia;
    }

    public int getSoLuongDaBan() {
        return soLuongDaBan;
    }

    public void setSoLuongDaBan(int soLuongDaBan) {
        this.soLuongDaBan = soLuongDaBan;
    }

    public java.util.List<java.util.Map<String, Object>> getVariantPricing() {
        return variantPricing;
    }

    public void setVariantPricing(java.util.List<java.util.Map<String, Object>> variantPricing) {
        this.variantPricing = variantPricing == null
                ? new java.util.ArrayList<>() : new java.util.ArrayList<>(variantPricing);
    }

    public java.util.Map<String, Object> getVariantPrice(String size, String color) {
        for (java.util.Map<String, Object> variant : variantPricing) {
            Object variantSize = variant.get("size");
            Object variantColor = variant.get("color");
            if (variantSize != null && variantColor != null
                    && size.equalsIgnoreCase(variantSize.toString())
                    && color.equalsIgnoreCase(variantColor.toString())) {
                return variant;
            }
        }
        return null;
    }

    public void setTonKhoBienThe(List<Map<String, Object>> variants) {
        tonKhoBienThe.clear();
        daTaiTonKhoBienThe = true;
        for (Map<String, Object> variant : variants) {
            Object size = variant.get("size");
            Object color = variant.get("color");
            Object stock = variant.get("stock");
            if (size instanceof String && color instanceof String && stock instanceof Number) {
                capNhatTonKhoBienThe((String) size, (String) color, ((Number) stock).intValue());
            } else {
                daTaiTonKhoBienThe = false;
            }
        }
    }

    public void capNhatTonKhoBienThe(String size, String color, int stock) {
        tonKhoBienThe.computeIfAbsent(size, key -> new HashMap<>()).put(color, stock);
    }

    public boolean coTheChonBienThe(String size, String color) {
        if (!size.isEmpty() && !color.isEmpty()) {
            Map<String, Integer> colors = tonKhoBienThe.get(size);
            Integer stock = colors == null ? null : colors.get(color);
            return stock == null ? !daTaiTonKhoBienThe : stock > 0;
        }
        if (!daTaiTonKhoBienThe) return true;
        for (Map.Entry<String, Map<String, Integer>> variants : tonKhoBienThe.entrySet()) {
            if (!size.isEmpty() && !size.equals(variants.getKey())) continue;
            for (Map.Entry<String, Integer> variant : variants.getValue().entrySet()) {
                if ((color.isEmpty() || color.equals(variant.getKey())) && variant.getValue() > 0) return true;
            }
        }
        return false;
    }

    public static int soLuongCoTheThem(int tonKho, int soLuongTrongGio) {
        return Math.max(0, Math.min(99, tonKho) - soLuongTrongGio);
    }

    public int getAnhResId() {
        return anhResId;
    }

    public String getMoTa() {
        return moTa;
    }

    public boolean isYeuThich() {
        return isYeuThich;
    }

    public void setYeuThich(boolean yeuThich) {
        isYeuThich = yeuThich;
    }

    private int soLuongTon;
    private String hinhAnh="";
    public int getSoLuongTon(){return soLuongTon;}
    public void setSoLuongTon(int n){soLuongTon=n;}
    public String getHinhAnh(){return hinhAnh;}
    public void setHinhAnh(String s){hinhAnh=s;}
    private java.util.List<String> kichCoChoPhep=java.util.Arrays.asList("S","M","L","XL");
    private java.util.List<String> mauSacChoPhep=java.util.Arrays.asList("Đen","Trắng","Xanh ngọc","Be");
    private int nguongCanhBaoTon=5;
    public java.util.List<String> getKichCoChoPhep(){return kichCoChoPhep;}
    public void setKichCoChoPhep(java.util.List<String> values){kichCoChoPhep=values;}
    public java.util.List<String> getMauSacChoPhep(){return mauSacChoPhep;}
    public void setMauSacChoPhep(java.util.List<String> values){mauSacChoPhep=values;}
    public int getNguongCanhBaoTon(){return nguongCanhBaoTon;}
    public void setNguongCanhBaoTon(int n){nguongCanhBaoTon=n;}
}
