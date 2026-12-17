package com.example.ungdungbanthoitrang.model;
public class GioHang {
    private String maGioHang;
    private String maTaiKhoan;
    private long ngayTao;
    private double tongTien;
    public GioHang(){}
    public String getMaGioHang(){return maGioHang;}
    public void setMaGioHang(String value){maGioHang=value;}
    public String getMaTaiKhoan(){return maTaiKhoan;}
    public void setMaTaiKhoan(String value){maTaiKhoan=value;}
    public long getNgayTao(){return ngayTao;}
    public void setNgayTao(long value){ngayTao=value;}
    public double getTongTien(){return tongTien;}
    public void setTongTien(double value){tongTien=value;}
}
