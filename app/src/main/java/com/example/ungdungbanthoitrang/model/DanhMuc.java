package com.example.ungdungbanthoitrang.model;

public class DanhMuc {
    private final String tenDanhMuc;
    private final int iconResId;
    private String imageUrl = "";

    public DanhMuc(String tenDanhMuc, int iconResId) {
        this.tenDanhMuc = tenDanhMuc;
        this.iconResId = iconResId;
    }

    public String getTenDanhMuc() {
        return tenDanhMuc;
    }

    public String getNhomDanhMuc() {
        if (tenDanhMuc != null && tenDanhMuc.contains(" - ")) {
            return tenDanhMuc.split(" - ")[0].trim();
        }
        return "Khác";
    }

    public String getTenHienThi() {
        if (tenDanhMuc != null && tenDanhMuc.contains(" - ")) {
            String[] parts = tenDanhMuc.split(" - ");
            if (parts.length > 1) {
                return parts[1].trim();
            }
        }
        return tenDanhMuc != null ? tenDanhMuc : "";
    }

    public int getIconResId() {
        return iconResId;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl == null ? "" : imageUrl;
    }

    private String maDanhMuc;
    private String moTa;
    private boolean trangThai=true;
    public String getMaDanhMuc(){return maDanhMuc;}
    public void setMaDanhMuc(String id){maDanhMuc=id;}
    public String getMoTa(){return moTa;}
    public void setMoTa(String value){moTa=value;}
    public boolean getTrangThai(){return trangThai;}
    public void setTrangThai(boolean value){trangThai=value;}
}
