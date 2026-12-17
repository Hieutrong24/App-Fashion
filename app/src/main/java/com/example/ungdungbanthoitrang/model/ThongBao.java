package com.example.ungdungbanthoitrang.model;
public class ThongBao {
    private String maThongBao;
    private String maTaiKhoan;
    private String maTaiKhoanGui;
    private String tieuDe;
    private String noiDung;
    private String maDonHang;
    private long ngayTao;
    private long ngayDoc;
    private boolean daDoc;
    public ThongBao(){}
    public String getMaThongBao(){return maThongBao;}
    public void setMaThongBao(String value){maThongBao=value;}
    public String getMaTaiKhoan(){return maTaiKhoan;}
    public void setMaTaiKhoan(String value){maTaiKhoan=value;}
    public String getMaTaiKhoanGui(){return maTaiKhoanGui;}
    public void setMaTaiKhoanGui(String value){maTaiKhoanGui=value;}
    public String getTieuDe(){return tieuDe;}
    public void setTieuDe(String value){tieuDe=value;}
    public String getNoiDung(){return noiDung;}
    public void setNoiDung(String value){noiDung=value;}
    public String getMaDonHang(){return maDonHang;}
    public void setMaDonHang(String value){maDonHang=value;}
    public long getNgayTao(){return ngayTao;}
    public void setNgayTao(long value){ngayTao=value;}
    public long getNgayDoc(){return ngayDoc;}
    public void setNgayDoc(long value){ngayDoc=value;}
    public boolean getDaDoc(){return daDoc;}
    public void setDaDoc(boolean value){daDoc=value;}
}
