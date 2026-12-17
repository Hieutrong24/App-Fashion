package com.example.ungdungbanthoitrang.model;
public class DanhGia {
    private String maDanhGia;
    private String maTaiKhoan;
    private String maSanPham;
    private String maChiTietDonHang;
    private int soSao;
    private String noiDung;
    private long ngayDanhGia;
    private boolean trangThaiHienThi;
    public DanhGia(){}
    public String getMaDanhGia(){return maDanhGia;}
    public void setMaDanhGia(String value){maDanhGia=value;}
    public String getMaTaiKhoan(){return maTaiKhoan;}
    public void setMaTaiKhoan(String value){maTaiKhoan=value;}
    public String getMaSanPham(){return maSanPham;}
    public void setMaSanPham(String value){maSanPham=value;}
    public String getMaChiTietDonHang(){return maChiTietDonHang;}
    public void setMaChiTietDonHang(String value){maChiTietDonHang=value;}
    public int getSoSao(){return soSao;}
    public void setSoSao(int value){soSao=value;}
    public String getNoiDung(){return noiDung;}
    public void setNoiDung(String value){noiDung=value;}
    public long getNgayDanhGia(){return ngayDanhGia;}
    public void setNgayDanhGia(long value){ngayDanhGia=value;}
    public boolean getTrangThaiHienThi(){return trangThaiHienThi;}
    public void setTrangThaiHienThi(boolean value){trangThaiHienThi=value;}
}
