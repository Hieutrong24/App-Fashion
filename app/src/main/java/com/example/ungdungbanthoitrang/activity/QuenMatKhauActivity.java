package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

public class QuenMatKhauActivity extends DataActivity {

    private ImageButton btnQuayLaiDangNhap;
    private EditText edtEmailKhoiPhuc;
    private Button btnGuiMaXacThuc;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quen_mat_khau);

        anhXaViews();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLaiDangNhap = findViewById(R.id.btn_quay_lai_dang_nhap);
        edtEmailKhoiPhuc = findViewById(R.id.edt_email_khoi_phuc);
        btnGuiMaXacThuc = findViewById(R.id.btn_gui_ma_xac_thuc);
    }

    private void caiDatSuKien() {
        btnQuayLaiDangNhap.setOnClickListener(v -> finish());

        btnGuiMaXacThuc.setOnClickListener(v -> xuLyGuiMa());
    }

    private void xuLyGuiMa() {

        String email=edtEmailKhoiPhuc.getText().toString().trim();
        if(!Patterns.EMAIL_ADDRESS.matcher(email).matches()){SupabaseStore.message("Email không hợp lệ.");return;}
        btnGuiMaXacThuc.setEnabled(false);
        SupabaseStore.auth.sendPasswordResetEmail(email).addOnCompleteListener(this,t->{
            btnGuiMaXacThuc.setEnabled(true);
            if(t.isSuccessful()){SupabaseStore.message("Hãy kiểm tra email để đặt lại mật khẩu.");finish();}else SupabaseStore.error(t.getException());
        });
    }

    @Override protected boolean requiresLogin(){return false;}
}
