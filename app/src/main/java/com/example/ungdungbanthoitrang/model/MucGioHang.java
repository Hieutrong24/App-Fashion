package com.example.ungdungbanthoitrang.model;

public class MucGioHang {
    private final SanPham sanPham;
    private final String kichCo;
    private final String mauSac;
    private int soLuong;
    private double giaDonVi;
    private double giaNiemYetDonVi;
    private boolean selectedForCheckout = true;

    public MucGioHang(SanPham sanPham, String kichCo, String mauSac, int soLuong) {
        this.sanPham = sanPham;
        this.kichCo = kichCo;
        this.mauSac = mauSac;
        this.soLuong = soLuong;
        this.giaDonVi = sanPham.getGiaSo();
        this.giaNiemYetDonVi = sanPham.getGiaNiemYetSo();
    }

    public SanPham getSanPham() {
        return sanPham;
    }

    public String getKichCo() {
        return kichCo;
    }

    public String getMauSac() {
        return mauSac;
    }

    public int getSoLuong() {
        return soLuong;
    }

    public void setSoLuong(int soLuong) {
        this.soLuong = soLuong;
    }

    public double getGiaDonVi() {
        return giaDonVi;
    }

    public double getGiaNiemYetDonVi() {
        return giaNiemYetDonVi;
    }

    public void setPrices(double giaDonVi, double giaNiemYetDonVi) {
        this.giaDonVi = giaDonVi;
        this.giaNiemYetDonVi = giaNiemYetDonVi;
    }

    public boolean isSelectedForCheckout() {
        return selectedForCheckout;
    }

    public void setSelectedForCheckout(boolean selectedForCheckout) {
        this.selectedForCheckout = selectedForCheckout;
    }

    public double getTongGia() {
        return giaDonVi * soLuong;
    }
}
