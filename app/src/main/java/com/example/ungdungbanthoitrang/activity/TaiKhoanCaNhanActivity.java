package com.example.ungdungbanthoitrang.activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

public class TaiKhoanCaNhanActivity extends DataActivity {

    private TextView btnChinhSuaHoSo;
    private TextView btnDonHangCuaToi;
    private TextView btnSanPhamYeuThich;
    private TextView btnTrungTamTroGiup;
    private TextView btnCaiDat;
    private TextView btnDangXuat;

    private LinearLayout navTrangChu;
    private LinearLayout navDanhMuc;
    private LinearLayout navYeuThich;
    private LinearLayout navGioHang;
    private LinearLayout navTaiKhoan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tai_khoan_ca_nhan);

        anhXaViews();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnChinhSuaHoSo = findViewById(R.id.btn_chinh_sua_ho_so);
        btnDonHangCuaToi = findViewById(R.id.btn_don_hang_cua_toi);
        btnSanPhamYeuThich = findViewById(R.id.btn_san_pham_yeu_thich);
        btnTrungTamTroGiup = findViewById(R.id.btn_trung_tam_tro_giup);
        btnCaiDat = findViewById(R.id.btn_cai_dat);
        btnDangXuat = findViewById(R.id.btn_dang_xuat);

        navTrangChu = findViewById(R.id.nav_trang_chu);
        navDanhMuc = findViewById(R.id.nav_danh_muc);
        navYeuThich = findViewById(R.id.nav_yeu_thich);
        navGioHang = findViewById(R.id.nav_gio_hang);
        navTaiKhoan = findViewById(R.id.nav_tai_khoan);
    }

    private void caiDatSuKien() {
        btnChinhSuaHoSo.setOnClickListener(v -> {
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, ChinhSuaHoSoActivity.class);
            startActivity(intent);
        });

        btnDonHangCuaToi.setOnClickListener(v -> {
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, DonHangCuaToiActivity.class);
            startActivity(intent);
        });

        btnSanPhamYeuThich.setOnClickListener(v -> {
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, YeuThichActivity.class);
            startActivity(intent);
        });

        btnTrungTamTroGiup.setOnClickListener(v -> {
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, TrungTamTroGiupActivity.class);
            startActivity(intent);
        });

        btnCaiDat.setOnLongClickListener(v -> {if(SupabaseStore.admin){startActivity(new Intent(this,AdminActivity.class));return true;}return false;});
        if(SupabaseStore.admin){btnCaiDat.setText("Quản trị cửa hàng");btnCaiDat.setOnClickListener(v->startActivity(new Intent(this,AdminActivity.class)));}else btnCaiDat.setOnClickListener(v -> {
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, CaiDatTaiKhoanActivity.class);
            startActivity(intent);
        });

        btnDangXuat.setOnClickListener(v -> hienThiXacNhanDangXuat());

        
        navTrangChu.setOnClickListener(v -> {
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, TrangChuActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        navDanhMuc.setOnClickListener(v -> {
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, DanhMucActivity.class);
            startActivity(intent);
        });

        navYeuThich.setOnClickListener(v -> {
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, YeuThichActivity.class);
            startActivity(intent);
        });

        navGioHang.setOnClickListener(v -> {
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, GioHangActivity.class);
            startActivity(intent);
        });

        navTaiKhoan.setOnClickListener(v -> Toast.makeText(this, "Bạn đang ở mục Tài khoản", Toast.LENGTH_SHORT).show());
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
            Intent intent = new Intent(TaiKhoanCaNhanActivity.this, DangNhapActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    @Override protected void onResume(){
        super.onResume();
        android.widget.TextView name=findViewById(R.id.tv_ten_tai_khoan);if(name!=null)name.setText(com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam.getHoTen());
        android.widget.TextView email=findViewById(R.id.tv_email_tai_khoan);if(email!=null)email.setText(com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam.getEmail());
        android.widget.ImageView avatar=findViewById(R.id.img_avatar_tai_khoan);
        String avatarUrl=com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam.getAnhDaiDien();
        if(avatar!=null&&avatarUrl!=null&&!avatarUrl.isEmpty()){
            avatar.setPadding(0,0,0,0);
            Object target = avatarUrl.startsWith("/") ? new java.io.File(avatarUrl) : avatarUrl;
            com.bumptech.glide.Glide.with(this).load(target).circleCrop().placeholder(R.drawable.ic_tai_khoan).into(avatar);
        }
    }


    @Override public boolean onCreateOptionsMenu(android.view.Menu menu){if(SupabaseStore.admin)menu.add("Quản trị cửa hàng").setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);return true;}
    @Override public boolean onOptionsItemSelected(android.view.MenuItem item){if(SupabaseStore.admin&&"Quản trị cửa hàng".contentEquals(item.getTitle())){startActivity(new Intent(this,AdminActivity.class));return true;}return super.onOptionsItemSelected(item);}

}
