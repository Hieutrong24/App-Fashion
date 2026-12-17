package com.example.ungdungbanthoitrang.model;
public class HoaDon {
    private String maHoaDon;
    private String maDonHang;
    private long ngayLap;
    private double tongTien;
    private double thue;
    public HoaDon(){}
    public String getMaHoaDon(){return maHoaDon;}
    public void setMaHoaDon(String value){maHoaDon=value;}
    public String getMaDonHang(){return maDonHang;}
    public void setMaDonHang(String value){maDonHang=value;}
    public long getNgayLap(){return ngayLap;}
    public void setNgayLap(long value){ngayLap=value;}
    public double getTongTien(){return tongTien;}
    public void setTongTien(double value){tongTien=value;}
    public double getThue(){return thue;}
    public void setThue(double value){thue=value;}
}
