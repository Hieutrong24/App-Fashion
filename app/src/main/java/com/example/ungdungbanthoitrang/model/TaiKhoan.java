package com.example.ungdungbanthoitrang.model;
public class TaiKhoan {
    private String maTaiKhoan;
    private String tenDangNhap;
    private String hoTen;
    private String email;
    private String soDienThoai;
    private boolean trangThai;
    private String maVaiTro;
    public TaiKhoan(){}
    public String getMaTaiKhoan(){return maTaiKhoan;}
    public void setMaTaiKhoan(String value){maTaiKhoan=value;}
    public String getTenDangNhap(){return tenDangNhap;}
    public void setTenDangNhap(String value){tenDangNhap=value;}
    public String getHoTen(){return hoTen;}
    public void setHoTen(String value){hoTen=value;}
    public String getEmail(){return email;}
    public void setEmail(String value){email=value;}
    public String getSoDienThoai(){return soDienThoai;}
    public void setSoDienThoai(String value){soDienThoai=value;}
    public boolean getTrangThai(){return trangThai;}
    public void setTrangThai(boolean value){trangThai=value;}
    public String getMaVaiTro(){return maVaiTro;}
    public void setMaVaiTro(String value){maVaiTro=value;}
}
