package com.example.ungdungbanthoitrang.activity;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.bumptech.glide.Glide;
import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Calendar;
import java.util.UUID;

public class ChinhSuaHoSoActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private ImageView imgAnhDaiDien;
    private ImageButton btnThayAnh;
    private TextView tvNhanThayAnh;
    private EditText edtHoTen;
    private EditText edtSoDienThoai;
    private EditText edtEmail;
    private EditText edtNgaySinh;
    private Spinner spnGioiTinh;
    private Button btnChonAnhTuThietBi;
    private Button btnLuuThayDoi;
    private File anhDaiDienChoLuu;
    private String loaiAnhDaiDienChoLuu;

    private final ActivityResultLauncher<String> moThuVienAnh = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    try {
                        String mimeType = getContentResolver().getType(uri);
                        if ("image/jpg".equalsIgnoreCase(mimeType)) {
                            mimeType = "image/jpeg";
                        }
                        if (!"image/jpeg".equalsIgnoreCase(mimeType)
                                && !"image/png".equalsIgnoreCase(mimeType)
                                && !"image/webp".equalsIgnoreCase(mimeType)) {
                            throw new IOException("Chỉ hỗ trợ ảnh JPG, PNG hoặc WebP.");
                        }
                        File file = new File(getCacheDir(),
                                "avatar-pending-" + UUID.randomUUID() + extensionFor(mimeType));
                        try (InputStream inputStream = getContentResolver().openInputStream(uri);
                             FileOutputStream outputStream = new FileOutputStream(file)) {
                            if (inputStream == null) {
                                throw new IOException("Không đọc được ảnh đã chọn.");
                            }
                            byte[] buffer = new byte[8192];
                            int length;
                            while ((length = inputStream.read(buffer)) > 0) {
                                outputStream.write(buffer, 0, length);
                            }
                        }
                        long fileSize = file.length();
                        if (fileSize == 0 || fileSize > 5L * 1024L * 1024L) {
                            file.delete();
                            throw new IOException(fileSize == 0
                                    ? "Ảnh đã chọn không hợp lệ."
                                    : "Ảnh đại diện không được vượt quá 5 MB.");
                        }
                        if (anhDaiDienChoLuu != null) {
                            anhDaiDienChoLuu.delete();
                        }
                        anhDaiDienChoLuu = file;
                        loaiAnhDaiDienChoLuu = mimeType.toLowerCase(java.util.Locale.ROOT);
                        Glide.with(this)
                                .load(file)
                                .circleCrop()
                                .placeholder(R.drawable.ic_tai_khoan)
                                .into(imgAnhDaiDien);
                        Toast.makeText(this, "Đã chọn ảnh. Nhấn Lưu thay đổi để tải lên.", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        SupabaseStore.message("Không thể đọc ảnh đại diện: " + errorMessage(e));
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chinh_sua_ho_so);

        anhXaViews();
        hienThiThongTin();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        imgAnhDaiDien = findViewById(R.id.img_anh_dai_dien);
        btnThayAnh = findViewById(R.id.btn_thay_anh);
        tvNhanThayAnh = findViewById(R.id.tv_nhan_thay_anh);
        edtHoTen = findViewById(R.id.edt_ho_ten);
        edtSoDienThoai = findViewById(R.id.edt_so_dien_thoai);
        edtEmail = findViewById(R.id.edt_email);
        edtNgaySinh = findViewById(R.id.edt_ngay_sinh);
        spnGioiTinh = findViewById(R.id.spn_gioi_tinh);
        btnChonAnhTuThietBi = findViewById(R.id.btn_chon_anh_tu_thiet_bi);
        btnLuuThayDoi = findViewById(R.id.btn_luu_ho_so);

        String[] gioiTinhs = {"Nam", "Nữ", "Khác"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, gioiTinhs);
        spnGioiTinh.setAdapter(adapter);
    }

    private void hienThiThongTin() {
        edtHoTen.setText(QuanLyTaiKhoanTam.getHoTen());
        edtSoDienThoai.setText(QuanLyTaiKhoanTam.getSoDienThoai());
        edtEmail.setText(QuanLyTaiKhoanTam.getEmail());
        edtEmail.setEnabled(false);
        edtNgaySinh.setText(QuanLyTaiKhoanTam.getNgaySinh());

        hienThiAnhDaLuu();

        String gt = QuanLyTaiKhoanTam.getGioiTinh();
        if ("Nữ".equals(gt)) {
            spnGioiTinh.setSelection(1);
        } else if ("Khác".equals(gt)) {
            spnGioiTinh.setSelection(2);
        } else {
            spnGioiTinh.setSelection(0);
        }
    }

    private void hienThiAnhDaLuu() {
        String avatarUrl = QuanLyTaiKhoanTam.getAnhDaiDien();
        if (avatarUrl != null && !avatarUrl.isEmpty()) {
            imgAnhDaiDien.setPadding(0, 0, 0, 0);
            Object target = avatarUrl.startsWith("/") ? new File(avatarUrl) : avatarUrl;
            Glide.with(this)
                    .load(target)
                    .circleCrop()
                    .placeholder(R.drawable.ic_tai_khoan)
                    .into(imgAnhDaiDien);
        } else {
            Glide.with(this).clear(imgAnhDaiDien);
            imgAnhDaiDien.setImageResource(R.drawable.ic_tai_khoan);
        }
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        btnThayAnh.setOnClickListener(v -> moThuVienAnh.launch("image/*"));
        imgAnhDaiDien.setOnClickListener(v -> moThuVienAnh.launch("image/*"));
        if (tvNhanThayAnh != null) {
            tvNhanThayAnh.setOnClickListener(v -> moThuVienAnh.launch("image/*"));
        }
        if (btnChonAnhTuThietBi != null) {
            btnChonAnhTuThietBi.setOnClickListener(v -> moThuVienAnh.launch("image/*"));
        }

        edtNgaySinh.setOnClickListener(v -> chucNangChonNgaySinh());

        btnLuuThayDoi.setOnClickListener(v -> xuLyLuu());
    }

    private void chucNangChonNgaySinh() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, year1, month1, dayOfMonth) -> {
            String ngay = String.format(java.util.Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, (month1 + 1), year1);
            edtNgaySinh.setText(ngay);
        }, year, month, day);
        datePickerDialog.show();
    }

    private void xuLyLuu() {
        String name = edtHoTen.getText().toString().trim();
        String phone = edtSoDienThoai.getText().toString().trim();
        if (name.isEmpty() || !phone.matches("[+]?[0-9]{9,15}")) {
            SupabaseStore.message("Nhập họ tên và số điện thoại hợp lệ.");
            return;
        }
        String birthday = edtNgaySinh.getText().toString();
        String gender = spnGioiTinh.getSelectedItem().toString();
        btnLuuThayDoi.setEnabled(false);
        if (anhDaiDienChoLuu == null) {
            luuHoSo(name, phone, birthday, gender, "", false);
            return;
        }
        SupabaseStore.uploadAvatar(anhDaiDienChoLuu, loaiAnhDaiDienChoLuu)
                .addOnCompleteListener(this, upload -> {
                    if (!upload.isSuccessful()) {
                        btnLuuThayDoi.setEnabled(true);
                        boAnhChoLuu();
                        SupabaseStore.message("Không tải được ảnh đại diện lên: "
                                + errorMessage(upload.getException()));
                        return;
                    }
                    luuHoSo(name, phone, birthday, gender, upload.getResult(), true);
                });
    }

    private void luuHoSo(String name, String phone, String birthday, String gender,
                         String avatarUrl, boolean avatarChanged) {
        SupabaseStore.saveProfile(name, phone, birthday, gender, avatarUrl)
                .addOnCompleteListener(this, task -> {
                    btnLuuThayDoi.setEnabled(true);
                    if (!task.isSuccessful()) {
                        if (avatarChanged) {
                            boAnhChoLuu();
                        }
                        SupabaseStore.message("Không thể lưu hồ sơ lên Supabase: "
                                + errorMessage(task.getException()));
                        return;
                    }
                    QuanLyTaiKhoanTam.setHoTen(name);
                    QuanLyTaiKhoanTam.setSoDienThoai(phone);
                    QuanLyTaiKhoanTam.setNgaySinh(birthday);
                    QuanLyTaiKhoanTam.setGioiTinh(gender);
                    if (avatarChanged) {
                        QuanLyTaiKhoanTam.setAnhDaiDien(this, avatarUrl);
                        if (anhDaiDienChoLuu != null) {
                            anhDaiDienChoLuu.delete();
                        }
                        anhDaiDienChoLuu = null;
                        loaiAnhDaiDienChoLuu = null;
                    }
                    SupabaseStore.message("Đã lưu hồ sơ.");
                    finish();
                });
    }

    private void boAnhChoLuu() {
        if (anhDaiDienChoLuu != null) {
            anhDaiDienChoLuu.delete();
        }
        anhDaiDienChoLuu = null;
        loaiAnhDaiDienChoLuu = null;
        hienThiAnhDaLuu();
    }

    private String extensionFor(String mimeType) {
        if ("image/png".equalsIgnoreCase(mimeType)) return ".png";
        if ("image/webp".equalsIgnoreCase(mimeType)) return ".webp";
        return ".jpg";
    }

    private String errorMessage(Exception error) {
        return error == null || error.getLocalizedMessage() == null
                ? "Vui lòng thử lại." : error.getLocalizedMessage();
    }
}
