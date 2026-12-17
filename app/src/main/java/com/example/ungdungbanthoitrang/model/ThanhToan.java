package com.example.ungdungbanthoitrang.model;
public class ThanhToan {
    private String maThanhToan;
    private String maDonHang;
    private String phuongThuc;
    private String maGiaoDich;
    private double soTien;
    private long ngayThanhToan;
    private String trangThai;
    public ThanhToan(){}
    public String getMaThanhToan(){return maThanhToan;}
    public void setMaThanhToan(String value){maThanhToan=value;}
    public String getMaDonHang(){return maDonHang;}
    public void setMaDonHang(String value){maDonHang=value;}
    public String getPhuongThuc(){return phuongThuc;}
    public void setPhuongThuc(String value){phuongThuc=value;}
    public String getMaGiaoDich(){return maGiaoDich;}
    public void setMaGiaoDich(String value){maGiaoDich=value;}
    public double getSoTien(){return soTien;}
    public void setSoTien(double value){soTien=value;}
    public long getNgayThanhToan(){return ngayThanhToan;}
    public void setNgayThanhToan(long value){ngayThanhToan=value;}
    public String getTrangThai(){return trangThai;}
    public void setTrangThai(String value){trangThai=value;}
}
