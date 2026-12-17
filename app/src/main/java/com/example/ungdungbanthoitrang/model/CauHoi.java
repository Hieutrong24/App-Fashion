package com.example.ungdungbanthoitrang.model;

public class CauHoi {
    private final String danhMuc;
    private final String cauHoi;
    private final String cauTraLoi;
    private boolean moRong;

    public CauHoi(String danhMuc, String cauHoi, String cauTraLoi) {
        this.danhMuc = danhMuc;
        this.cauHoi = cauHoi;
        this.cauTraLoi = cauTraLoi;
        this.moRong = false;
    }

    public String getDanhMuc() {
        return danhMuc;
    }

    public String getCauHoi() {
        return cauHoi;
    }

    public String getCauTraLoi() {
        return cauTraLoi;
    }

    public boolean isMoRong() {
        return moRong;
    }

    public void setMoRong(boolean moRong) {
        this.moRong = moRong;
    }
}
