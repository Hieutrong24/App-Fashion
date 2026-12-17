package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.QuanLyDatHangTam;
import com.example.ungdungbanthoitrang.repository.QuanLyGioHang;

public class DatHangThanhCongActivity extends DataActivity {

    private TextView tvMaDonHang;
    private TextView tvTongTienDonHang;
    private Button btnTiepTucMuaSam;
    private Button btnVeTrangChu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dat_hang_thanh_cong);

        anhXaViews();
        hienThiThongTinDonHang();
        caiDatSuKien();
        caiDatHanhViNutBack();
    }

    private void anhXaViews() {
        tvMaDonHang = findViewById(R.id.tv_ma_don_hang);
        tvTongTienDonHang = findViewById(R.id.tv_tong_tien_don_hang);
        btnTiepTucMuaSam = findViewById(R.id.btn_tiep_tuc_mua_sam);
        btnVeTrangChu = findViewById(R.id.btn_ve_trang_chu);
        
        btnTiepTucMuaSam.setText("Xem đơn hàng của tôi");
    }

    private void hienThiThongTinDonHang() {
        String maDon = QuanLyDatHangTam.getMaDonHengDaDat();
        if (maDon == null || maDon.isEmpty()) {
            maDon = "BT2026102399";
        }
        tvMaDonHang.setText(getString(R.string.ma_don_hang_f, maDon));
        
        double tamTinh = QuanLyGioHang.tinhTongTien();
        double phiShip = QuanLyDatHangTam.getPhiVanChuyen();
        double tong = tamTinh + phiShip;
        if (tong <= 0) {
            tong = 365000; 
        }
        tvTongTienDonHang.setText(getString(R.string.tong_tien_f, SanPham.formatGia(tong)));
    }

    private void caiDatSuKien() {
        btnTiepTucMuaSam.setOnClickListener(v -> {
            Intent intent = new Intent(DatHangThanhCongActivity.this, DonHangCuaToiActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        btnVeTrangChu.setOnClickListener(v -> {
            Intent intent = new Intent(DatHangThanhCongActivity.this, TrangChuActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void caiDatHanhViNutBack() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Intent intent = new Intent(DatHangThanhCongActivity.this, TrangChuActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });
    }
}
