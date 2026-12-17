package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

public class DangNhapActivity extends DataActivity {

    private EditText edtEmailDangNhap;
    private EditText edtMatKhauDangNhap;
    private ImageButton btnHienMatKhauDangNhap;
    private ImageButton btnQuayLaiCuaHang;
    private Button btnDangNhap;
    private TextView tvQuenMatKhau;
    private TextView tvChuyenDangKy;

    private boolean isMatKhauHien = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dang_nhap);

        anhXaViews();
        caiDatSuKien();
        findViewById(R.id.tv_nhan_dang_nhap_khac).setVisibility(android.view.View.GONE);
        findViewById(R.id.nhom_mang_xa_hoi_dang_nhap).setVisibility(android.view.View.GONE);
    }

    private void anhXaViews() {
        edtEmailDangNhap = findViewById(R.id.edt_email_dang_nhap);
        edtMatKhauDangNhap = findViewById(R.id.edt_mat_khau_dang_nhap);
        btnHienMatKhauDangNhap = findViewById(R.id.btn_hien_mat_khau_dang_nhap);
        btnQuayLaiCuaHang = findViewById(R.id.btn_quay_lai_cua_hang);
        btnDangNhap = findViewById(R.id.btn_dang_nhap);
        tvQuenMatKhau = findViewById(R.id.tv_quen_mat_khau);
        tvChuyenDangKy = findViewById(R.id.tv_chuyen_dang_ky);
    }

    private void caiDatSuKien() {
        btnQuayLaiCuaHang.setOnClickListener(v ->
                startActivity(new Intent(this, TrangChuActivity.class)));
        btnHienMatKhauDangNhap.setOnClickListener(v -> toggleMatKhau());

        btnDangNhap.setOnClickListener(v -> xuLyDangNhap());

        tvQuenMatKhau.setOnClickListener(v -> {
            Intent intent = new Intent(DangNhapActivity.this, QuenMatKhauActivity.class);
            startActivity(intent);
        });

        tvChuyenDangKy.setOnClickListener(v -> {
            Intent intent = new Intent(DangNhapActivity.this, DangKyActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void toggleMatKhau() {
        if (isMatKhauHien) {
            edtMatKhauDangNhap.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            btnHienMatKhauDangNhap.setImageResource(R.drawable.ic_mat_khau_an);
            isMatKhauHien = false;
        } else {
            edtMatKhauDangNhap.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            btnHienMatKhauDangNhap.setImageResource(R.drawable.ic_mat_khau_hien);
            isMatKhauHien = true;
        }
        edtMatKhauDangNhap.setSelection(edtMatKhauDangNhap.getText().length());
    }

    private void xuLyDangNhap() {

        String email=edtEmailDangNhap.getText().toString().trim();
        String password=edtMatKhauDangNhap.getText().toString();
        if(!Patterns.EMAIL_ADDRESS.matcher(email).matches()||password.isEmpty()){SupabaseStore.message("Nhập email hợp lệ và mật khẩu.");return;}
        btnDangNhap.setEnabled(false);
        SupabaseStore.auth.signInWithEmailAndPassword(email,password).addOnCompleteListener(this,t->{
            if(!t.isSuccessful()){btnDangNhap.setEnabled(true);SupabaseStore.error(t.getException());return;}
            com.example.ungdungbanthoitrang.supabase.SupaUser u=SupabaseStore.auth.getCurrentUser();
            if(u==null){btnDangNhap.setEnabled(true);return;}
            u.reload().addOnCompleteListener(this,reloaded->{
                if(!reloaded.isSuccessful()){btnDangNhap.setEnabled(true);SupabaseStore.error(reloaded.getException());return;}
                if(!u.isEmailVerified()){btnDangNhap.setEnabled(true);startActivity(new Intent(this,XacThucOtpActivity.class));return;}
                u.getIdToken(true).continueWithTask(token->{
                    if(!token.isSuccessful())throw java.util.Objects.requireNonNull(token.getException());
                    return SupabaseStore.loadSession();
                }).addOnCompleteListener(this,loaded->{
                    btnDangNhap.setEnabled(true);
                    if(!loaded.isSuccessful()){SupabaseStore.error(loaded.getException());SupabaseStore.signOut();return;}
                    Intent i=new Intent(this,SupabaseStore.admin?AdminActivity.class:TrangChuActivity.class);
                    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();
                });
            });
        });
    }

    @Override protected boolean requiresLogin(){return false;}

    @Override protected void onStart(){
        super.onStart();
        if(!SupabaseStore.ready&&SupabaseStore.auth.getCurrentUser()!=null&&SupabaseStore.auth.getCurrentUser().isEmailVerified()){
            btnDangNhap.setEnabled(false);
            SupabaseStore.auth.getCurrentUser().reload().continueWithTask(t->{if(!t.isSuccessful())throw java.util.Objects.requireNonNull(t.getException());return SupabaseStore.loadSession();}).addOnCompleteListener(this,t->{
                btnDangNhap.setEnabled(true);if(!t.isSuccessful()){SupabaseStore.error(t.getException());SupabaseStore.signOut();return;}
                Intent i=new Intent(this,SupabaseStore.admin?AdminActivity.class:TrangChuActivity.class);i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();
            });
        }
        if(SupabaseStore.ready&&SupabaseStore.auth.getCurrentUser()!=null){
            Intent i=new Intent(this,SupabaseStore.admin?AdminActivity.class:TrangChuActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();
        }

    }

}
