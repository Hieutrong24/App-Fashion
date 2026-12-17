package com.example.ungdungbanthoitrang.model;
public class TinNhan {
    private String maTinNhan;
    private String maYeuCau;
    private String maTaiKhoanGui;
    private String noiDung;
    private long thoiGianGui;
    private boolean daDoc;
    public TinNhan(){}
    public String getMaTinNhan(){return maTinNhan;}
    public void setMaTinNhan(String value){maTinNhan=value;}
    public String getMaYeuCau(){return maYeuCau;}
    public void setMaYeuCau(String value){maYeuCau=value;}
    public String getMaTaiKhoanGui(){return maTaiKhoanGui;}
    public void setMaTaiKhoanGui(String value){maTaiKhoanGui=value;}
    public String getNoiDung(){return noiDung;}
    public void setNoiDung(String value){noiDung=value;}
    public long getThoiGianGui(){return thoiGianGui;}
    public void setThoiGianGui(long value){thoiGianGui=value;}
    public boolean getDaDoc(){return daDoc;}
    public void setDaDoc(boolean value){daDoc=value;}
}
