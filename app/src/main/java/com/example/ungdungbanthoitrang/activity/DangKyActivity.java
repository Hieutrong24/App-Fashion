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
import com.example.ungdungbanthoitrang.supabase.SupaAuth;

public class DangKyActivity extends DataActivity {

    private EditText edtHoTen;
    private EditText edtEmailDangKy;
    private EditText edtSoDienThoaiDangKy;
    private EditText edtMatKhauDangKy;
    private ImageButton btnHienMatKhauDangKy;
    private Button btnDangKy;
    private TextView tvChuyenDangNhap;

    private boolean isMatKhauHien = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dang_ky);

        anhXaViews();
        caiDatSuKien();
    }

    private void anhXaViews() {
        edtHoTen = findViewById(R.id.edt_ho_ten);
        edtEmailDangKy = findViewById(R.id.edt_email_dang_ky);
        edtSoDienThoaiDangKy = findViewById(R.id.edt_so_dien_thoai_dang_ky);
        edtMatKhauDangKy = findViewById(R.id.edt_mat_khau_dang_ky);
        btnHienMatKhauDangKy = findViewById(R.id.btn_hien_mat_khau_dang_ky);
        btnDangKy = findViewById(R.id.btn_dang_ky);
        tvChuyenDangNhap = findViewById(R.id.tv_chuyen_dang_nhap);
    }

    private void caiDatSuKien() {
        btnHienMatKhauDangKy.setOnClickListener(v -> toggleMatKhau());

        btnDangKy.setOnClickListener(v -> xuLyDangKy());

        tvChuyenDangNhap.setOnClickListener(v -> {
            Intent intent = new Intent(DangKyActivity.this, DangNhapActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void toggleMatKhau() {
        if (isMatKhauHien) {
            edtMatKhauDangKy.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            btnHienMatKhauDangKy.setImageResource(R.drawable.ic_mat_khau_an);
            isMatKhauHien = false;
        } else {
            edtMatKhauDangKy.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            btnHienMatKhauDangKy.setImageResource(R.drawable.ic_mat_khau_hien);
            isMatKhauHien = true;
        }
        edtMatKhauDangKy.setSelection(edtMatKhauDangKy.getText().length());
    }

    private void xuLyDangKy() {
        String hoTen = edtHoTen.getText().toString().trim();
        String email = edtEmailDangKy.getText().toString().trim();
        String sdt = edtSoDienThoaiDangKy.getText().toString().trim();
        String matKhau = edtMatKhauDangKy.getText().toString();

        if (hoTen.isEmpty()) {
            Toast.makeText(this, getString(R.string.loi_trong_ho_ten), Toast.LENGTH_SHORT).show();
            edtHoTen.requestFocus();
            return;
        }

        if (email.isEmpty()) {
            Toast.makeText(this, getString(R.string.loi_trong_email), Toast.LENGTH_SHORT).show();
            edtEmailDangKy.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, getString(R.string.loi_dinh_dang_email), Toast.LENGTH_SHORT).show();
            edtEmailDangKy.requestFocus();
            return;
        }

        if (!sdt.matches("[+]?[0-9]{9,15}")) {
            Toast.makeText(this, getString(R.string.loi_trong_sdt), Toast.LENGTH_SHORT).show();
            edtSoDienThoaiDangKy.requestFocus();
            return;
        }

        if (matKhau.isEmpty()) {
            Toast.makeText(this, getString(R.string.loi_trong_mat_khau), Toast.LENGTH_SHORT).show();
            edtMatKhauDangKy.requestFocus();
            return;
        }

        if (matKhau.length() < 8) {
            Toast.makeText(this, "Mật khẩu phải có ít nhất 8 ký tự", Toast.LENGTH_SHORT).show();
            edtMatKhauDangKy.requestFocus();
            return;
        }


        btnDangKy.setEnabled(false);
        // Supabase Auth: user chưa có session khi bật Confirm email.
        // Gửi metadata name/phone khi signUp để Edge ensureProfile khởi tạo hồ sơ sau xác minh.
        SupabaseStore.auth.signUp(email,matKhau,hoTen,sdt).addOnCompleteListener(this,t->{
            btnDangKy.setEnabled(true);
            boolean alreadyRegistered = t.isSuccessful()
                    ? t.getResult() == SupaAuth.SignupResult.ALREADY_REGISTERED
                    : SupaAuth.isAlreadyRegistered(t.getException());
            if (alreadyRegistered) {
                edtEmailDangKy.setError(getString(R.string.loi_email_da_dang_ky));
                edtEmailDangKy.requestFocus();
                return;
            }
            if (!t.isSuccessful()) {
                SupabaseStore.error(t.getException());
                return;
            }
            getSharedPreferences("supabase_signup",MODE_PRIVATE).edit()
                .putString("pending_email",email).apply();
            SupabaseStore.message(getString(R.string.mo_ta_xac_thuc_otp));
            startActivity(new Intent(this,XacThucOtpActivity.class));finish();
        });
    }

    @Override protected boolean requiresLogin(){return false;}
}
