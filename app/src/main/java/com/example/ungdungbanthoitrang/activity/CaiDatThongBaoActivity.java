package com.example.ungdungbanthoitrang.activity;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam;

public class CaiDatThongBaoActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private SwitchCompat switchTrangThaiDonHang;
    private SwitchCompat switchGiaoHang;
    private SwitchCompat switchHoanThanhDon;
    private SwitchCompat switchKhuyenMai;
    private SwitchCompat switchSanPhamMoi;
    private SwitchCompat switchGoiYSanPham;
    private SwitchCompat switchTinNhanHoTro;
    private SwitchCompat switchThongBaoChung;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cai_dat_thong_bao);

        anhXaViews();
        caiDatTrangThaiBanDau();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        switchTrangThaiDonHang = findViewById(R.id.switch_trang_thai_don_hang);
        switchGiaoHang = findViewById(R.id.switch_giao_hang);
        switchHoanThanhDon = findViewById(R.id.switch_hoan_thanh_don);
        switchKhuyenMai = findViewById(R.id.switch_khuyen_mai);
        switchSanPhamMoi = findViewById(R.id.switch_san_pham_moi);
        switchGoiYSanPham = findViewById(R.id.switch_goi_y_san_pham);
        switchTinNhanHoTro = findViewById(R.id.switch_tin_nhan_ho_tro);
        switchThongBaoChung = findViewById(R.id.switch_thong_bao_chung);
    }

    private void caiDatTrangThaiBanDau() {
        boolean chung = QuanLyTaiKhoanTam.isNhanThongBao();
        switchTrangThaiDonHang.setChecked(chung);
        switchGiaoHang.setChecked(chung);
        switchHoanThanhDon.setChecked(chung);
        switchKhuyenMai.setChecked(chung);
        switchSanPhamMoi.setChecked(chung);
        switchGoiYSanPham.setChecked(chung);
        switchTinNhanHoTro.setChecked(chung);
        switchThongBaoChung.setChecked(chung);
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        SwitchCompat[] switches = {
                switchTrangThaiDonHang, switchGiaoHang, switchHoanThanhDon,
                switchKhuyenMai, switchSanPhamMoi, switchGoiYSanPham,
                switchTinNhanHoTro, switchThongBaoChung
        };

        for (SwitchCompat sw : switches) {
            sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                Toast.makeText(this, "Đã cập nhật cài đặt thông báo", Toast.LENGTH_SHORT).show();
            });
        }
    }
}
