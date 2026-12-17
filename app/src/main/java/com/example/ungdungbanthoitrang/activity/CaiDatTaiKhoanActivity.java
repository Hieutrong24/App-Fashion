package com.example.ungdungbanthoitrang.activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien;
import com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam;

public class CaiDatTaiKhoanActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private TextView itemChinhSuaHoSo;
    private TextView itemDoiMatKhau;
    private TextView itemQuanLyDiaChi;
    private TextView itemPhuongThucThanhToan;
    private TextView itemGiaoDien;
    private SwitchCompat switchNhanThongBao;
    private Button btnDangXuat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cai_dat_tai_khoan);

        anhXaViews();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        itemChinhSuaHoSo = findViewById(R.id.item_chinh_sua_ho_so);
        itemDoiMatKhau = findViewById(R.id.item_doi_mat_khau);
        itemQuanLyDiaChi = findViewById(R.id.item_quan_ly_dia_chi);
        itemPhuongThucThanhToan = findViewById(R.id.item_phuong_thuc_thanh_toan);
        itemGiaoDien = findViewById(R.id.item_giao_dien);
        switchNhanThongBao = findViewById(R.id.switch_nhan_thong_bao);
        btnDangXuat = findViewById(R.id.btn_dang_xuat);

        switchNhanThongBao.setChecked(QuanLyTaiKhoanTam.isNhanThongBao());
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        itemChinhSuaHoSo.setOnClickListener(v -> {
            Intent intent = new Intent(CaiDatTaiKhoanActivity.this, ChinhSuaHoSoActivity.class);
            startActivity(intent);
        });

        itemDoiMatKhau.setOnClickListener(v -> {
            Intent intent = new Intent(CaiDatTaiKhoanActivity.this, DoiMatKhauActivity.class);
            startActivity(intent);
        });

        itemQuanLyDiaChi.setOnClickListener(v -> {
            Intent intent = new Intent(CaiDatTaiKhoanActivity.this, QuanLyDiaChiActivity.class);
            startActivity(intent);
        });

        itemPhuongThucThanhToan.setOnClickListener(v -> {
            Intent intent = new Intent(CaiDatTaiKhoanActivity.this, PhuongThucThanhToanDaLuuActivity.class);
            startActivity(intent);
        });

        itemGiaoDien.setOnClickListener(v -> hienThiChonGiaoDien());

        switchNhanThongBao.setOnCheckedChangeListener((buttonView, isChecked) -> {
            QuanLyTaiKhoanTam.setNhanThongBao(isChecked);
            Toast.makeText(this, isChecked ? "Đã bật nhận thông báo" : "Đã tắt nhận thông báo", Toast.LENGTH_SHORT).show();
        });

        
        switchNhanThongBao.setOnClickListener(v -> {
            Intent intent = new Intent(CaiDatTaiKhoanActivity.this, CaiDatThongBaoActivity.class);
            startActivity(intent);
        });

        btnDangXuat.setOnClickListener(v -> hienThiXacNhanDangXuat());
    }

    private void hienThiChonGiaoDien() {
        String[] options = {"Sáng (Light Mode)", "Tối (Dark Mode)", "Theo hệ thống (System)"};
        int current = QuanLyGiaoDien.layGiaoDien(this);
        new AlertDialog.Builder(this)
                .setTitle("Chọn chế độ giao diện")
                .setSingleChoiceItems(options, current, (dialog, which) -> {
                    QuanLyGiaoDien.luuVaApDungGiaoDien(this, which);
                    dialog.dismiss();
                    recreate();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void hienThiXacNhanDangXuat() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_xac_nhan_dang_xuat, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        dialogView.findViewById(R.id.btn_huy_dang_xuat).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_xac_nhan_dang_xuat).setOnClickListener(v -> {
            dialog.dismiss();
            SupabaseStore.signOut();
            Toast.makeText(this, "Đã đăng xuất tài khoản", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(CaiDatTaiKhoanActivity.this, DangNhapActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    @Override protected void onPause(){super.onPause();if(SupabaseStore.ready)SupabaseStore.saveProfile();}

}