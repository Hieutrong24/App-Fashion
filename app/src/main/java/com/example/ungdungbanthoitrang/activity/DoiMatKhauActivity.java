package com.example.ungdungbanthoitrang.activity;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

public class DoiMatKhauActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private EditText edtMatKhauHienTai;
    private EditText edtMatKhauMoi;
    private EditText edtXacNhanMatKhau;
    private ImageButton btnHienMatKhauHienTai;
    private ImageButton btnHienMatKhauMoi;
    private ImageButton btnHienXacNhanMatKhau;
    private TextView txtThongBaoLoi;
    private Button btnCapNhatMatKhau;

    private boolean isHienHienTai = false;
    private boolean isHienMoi = false;
    private boolean isHienXacNhan = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doi_mat_khau);

        anhXaViews();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        edtMatKhauHienTai = findViewById(R.id.edt_mat_khau_hien_tai);
        edtMatKhauMoi = findViewById(R.id.edt_mat_khau_moi);
        edtXacNhanMatKhau = findViewById(R.id.edt_xac_nhan_mat_khau);
        btnHienMatKhauHienTai = findViewById(R.id.btn_hien_mat_khau_hien_tai);
        btnHienMatKhauMoi = findViewById(R.id.btn_hien_mat_khau_moi);
        btnHienXacNhanMatKhau = findViewById(R.id.btn_hien_xac_nhan_mat_khau);
        txtThongBaoLoi = findViewById(R.id.txt_thong_bao_loi);
        btnCapNhatMatKhau = findViewById(R.id.btn_cap_nhat_mat_khau);
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        btnHienMatKhauHienTai.setOnClickListener(v -> {
            isHienHienTai = !isHienHienTai;
            togglePasswordVisibility(edtMatKhauHienTai, btnHienMatKhauHienTai, isHienHienTai);
        });

        btnHienMatKhauMoi.setOnClickListener(v -> {
            isHienMoi = !isHienMoi;
            togglePasswordVisibility(edtMatKhauMoi, btnHienMatKhauMoi, isHienMoi);
        });

        btnHienXacNhanMatKhau.setOnClickListener(v -> {
            isHienXacNhan = !isHienXacNhan;
            togglePasswordVisibility(edtXacNhanMatKhau, btnHienXacNhanMatKhau, isHienXacNhan);
        });

        btnCapNhatMatKhau.setOnClickListener(v -> xuLyCapNhat());
    }

    private void togglePasswordVisibility(EditText editText, ImageButton button, boolean hien) {
        if (hien) {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            button.setImageResource(R.drawable.ic_mat_khau_hien);
        } else {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            button.setImageResource(R.drawable.ic_mat_khau_an);
        }
        editText.setSelection(editText.getText().length());
    }

    private void xuLyCapNhat() {

        String old=edtMatKhauHienTai.getText().toString(),password=edtMatKhauMoi.getText().toString();
        String confirm=edtXacNhanMatKhau.getText().toString();
        if(old.isEmpty()||password.length()<8||!password.equals(confirm)){hienThiLoi("Mật khẩu mới ít nhất 8 ký tự và xác nhận phải trùng khớp.");return;}
        com.example.ungdungbanthoitrang.supabase.SupaUser u=SupabaseStore.auth.getCurrentUser();if(u==null||u.getEmail()==null)return;
        btnCapNhatMatKhau.setEnabled(false);
        SupabaseStore.auth.reauthenticate(old)
            .continueWithTask(t->{if(!t.isSuccessful())throw java.util.Objects.requireNonNull(t.getException());return u.updatePassword(password);})
            .addOnCompleteListener(this,t->{btnCapNhatMatKhau.setEnabled(true);if(t.isSuccessful()){SupabaseStore.message("Đã đổi mật khẩu.");finish();}else SupabaseStore.error(t.getException());});
    }

    private void hienThiLoi(String thongBao) {
        txtThongBaoLoi.setText(thongBao);
        txtThongBaoLoi.setVisibility(View.VISIBLE);
    }

    private void anLoi() {
        txtThongBaoLoi.setVisibility(View.GONE);
    }
}
