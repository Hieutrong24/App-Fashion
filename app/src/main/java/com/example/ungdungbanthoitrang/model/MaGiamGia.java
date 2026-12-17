package com.example.ungdungbanthoitrang.model;
public class MaGiamGia {
    private String maGiamGia;
    private String maCode;
    private String loaiGiam;
    private double giaTriGiam;
    private long ngayBatDau;
    private long ngayKetThuc;
    private int soLanSuDung;
    private boolean trangThai;
    public MaGiamGia(){}
    public String getMaGiamGia(){return maGiamGia;}
    public void setMaGiamGia(String value){maGiamGia=value;}
    public String getMaCode(){return maCode;}
    public void setMaCode(String value){maCode=value;}
    public String getLoaiGiam(){return loaiGiam;}
    public void setLoaiGiam(String value){loaiGiam=value;}
    public double getGiaTriGiam(){return giaTriGiam;}
    public void setGiaTriGiam(double value){giaTriGiam=value;}
    public long getNgayBatDau(){return ngayBatDau;}
    public void setNgayBatDau(long value){ngayBatDau=value;}
    public long getNgayKetThuc(){return ngayKetThuc;}
    public void setNgayKetThuc(long value){ngayKetThuc=value;}
    public int getSoLanSuDung(){return soLanSuDung;}
    public void setSoLanSuDung(int value){soLanSuDung=value;}
    public boolean getTrangThai(){return trangThai;}
    public void setTrangThai(boolean value){trangThai=value;}
}
