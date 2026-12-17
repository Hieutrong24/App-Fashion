package com.example.ungdungbanthoitrang.activity;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.BannerAdminAdapter;
import com.example.ungdungbanthoitrang.model.BannerQuangCao;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaHttp;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QuanLyBannerAdminActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private Button btnThemMoi;
    private RecyclerView rvDanhSachBanner;
    private TextView tvDanhSachTrong;

    private BannerAdminAdapter adapter;
    private final List<BannerQuangCao> danhSachBanner = new ArrayList<>();

    private EditText edtDialogDuongDanVideo;

    private final ActivityResultLauncher<String> videoPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    taiUpVideoLenSupabase(uri);
                }
            }
    );

    @Override
    protected boolean usesCustomerTheme() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_UngDungBanThoiTrang_Admin);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_banner_admin);

        if (!SupabaseStore.admin) {
            Toast.makeText(this, "Bạn không có quyền quản trị.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        anhXaViews();
        caiDatSuKien();
        caiDatDanhSach();
        taiDanhSachBanner();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai_banner_admin);
        btnThemMoi = findViewById(R.id.btn_them_banner_moi);
        rvDanhSachBanner = findViewById(R.id.rv_danh_sach_banner_admin);
        tvDanhSachTrong = findViewById(R.id.tv_danh_sach_banner_trong);
    }

    private void caiDatDanhSach() {
        adapter = new BannerAdminAdapter(danhSachBanner, this::hienDialogBanner);
        rvDanhSachBanner.setLayoutManager(new LinearLayoutManager(this));
        rvDanhSachBanner.setAdapter(adapter);
    }

    private void caiDatSuKien() {
        btnQuayLai.setContentDescription("Quay lại");
        btnThemMoi.setContentDescription("Thêm banner");
        btnQuayLai.setOnClickListener(v -> finish());
        btnThemMoi.setOnClickListener(v -> hienDialogBanner(null));
    }

    private void taiDanhSachBanner() {
        SupaHttp.async(() -> {
            String path = "/rest/v1/anh_quang_cao?select=ma_quang_cao,ten_quang_cao,duong_dan_anh,thu_tu_hien_thi,trang_thai&order=thu_tu_hien_thi.asc";
            return SupaHttp.request("GET", path, null, true);
        }).addOnCompleteListener(this, task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                Toast.makeText(this, "Không thể tải danh sách banner", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                danhSachBanner.clear();
                Object res = task.getResult();
                if (res instanceof JSONArray) {
                    JSONArray arr = (JSONArray) res;
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.getJSONObject(i);
                        BannerQuangCao b = new BannerQuangCao();
                        b.setId(obj.optString("ma_quang_cao", obj.optString("id", "")));
                        b.setTieuDe(obj.optString("ten_quang_cao", obj.optString("tieu_de", "")));
                        b.setMoTa("");
                        b.setDuongDanAnh(obj.optString("duong_dan_anh", ""));
                        b.setDuongDanVideo("");
                        b.setThuTu(obj.optInt("thu_tu_hien_thi", obj.optInt("thu_tu", 0)));
                        b.setHoatDong(obj.optBoolean("trang_thai", true));
                        danhSachBanner.add(b);
                    }
                }

                if (danhSachBanner.isEmpty()) {
                    tvDanhSachTrong.setVisibility(View.VISIBLE);
                    rvDanhSachBanner.setVisibility(View.GONE);
                } else {
                    tvDanhSachTrong.setVisibility(View.GONE);
                    rvDanhSachBanner.setVisibility(View.VISIBLE);
                }
                adapter.notifyDataSetChanged();

            } catch (Exception e) {
                Toast.makeText(this, "Lỗi đọc dữ liệu banner: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void hienDialogBanner(BannerQuangCao banner) {
        boolean isEdit = banner != null;

        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.VERTICAL);
        f.setPadding(32, 16, 32, 16);

        EditText edtTieuDe = taoFieldInput(f, "Tên quảng cáo", isEdit ? banner.getTieuDe() : "");
        EditText edtDuongDanAnh = taoFieldInput(f, "URL Ảnh bìa / Banner", isEdit ? banner.getDuongDanAnh() : "");

        EditText edtThuTu = taoFieldInput(f, "Thứ tự hiển thị (Số)", isEdit ? String.valueOf(banner.getThuTu()) : "1");

        CheckBox cbHoatDong = new CheckBox(this);
        cbHoatDong.setText("Đang hoạt động");
        cbHoatDong.setChecked(!isEdit || banner.isHoatDong());
        f.addView(cbHoatDong);

        new AlertDialog.Builder(this)
                .setTitle(isEdit ? "Sửa Banner" : "Thêm Banner Mới")
                .setView(f)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String tieuDe = edtTieuDe.getText().toString().trim();
                    String anh = edtDuongDanAnh.getText().toString().trim();
                    int thuTu = 1;
                    try { thuTu = Integer.parseInt(edtThuTu.getText().toString().trim()); } catch (Exception ignored) {}

                    if (TextUtils.isEmpty(tieuDe) || TextUtils.isEmpty(anh)) {
                        Toast.makeText(this, "Vui lòng điền Tên quảng cáo và URL Ảnh bìa", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    luuBannerLenSupabase(isEdit ? banner.getId() : null, tieuDe, anh, thuTu, cbHoatDong.isChecked());
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private EditText taoFieldInput(LinearLayout container, String label, String value) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13);
        container.addView(tv);

        EditText edt = new EditText(this);
        edt.setText(value);
        container.addView(edt);
        return edt;
    }

    private void taiUpVideoLenSupabase(Uri uri) {
        try {
            long fileSize = 0;
            Cursor cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null) {
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                cursor.moveToFirst();
                fileSize = cursor.getLong(sizeIndex);
                cursor.close();
            }

            if (fileSize > 10 * 1024 * 1024) {
                Toast.makeText(this, "Tệp video vượt quá giới hạn 10 MiB cho phép!", Toast.LENGTH_LONG).show();
                return;
            }

            InputStream inputStream = getContentResolver().openInputStream(uri);
            if (inputStream == null) return;

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] data = new byte[8192];
            int nRead;
            while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
            byte[] bytes = buffer.toByteArray();
            inputStream.close();

            ProgressDialog dialog = new ProgressDialog(this);
            dialog.setMessage("Đang tải video MP4 lên máy chủ Storage...");
            dialog.setCancelable(false);
            dialog.show();

            String fileName = "video_" + System.currentTimeMillis() + ".mp4";
            String storagePath = "/storage/v1/object/video-banner/" + fileName;

            Map<String, String> headers = new HashMap<>();
            headers.put("Content-Type", "video/mp4");

            SupaHttp.async(() -> {
                return SupaHttp.requestWithHeaders("POST", storagePath, bytes, headers, true);
            }).addOnCompleteListener(this, task -> {
                dialog.dismiss();
                if (!task.isSuccessful()) {
                    Toast.makeText(this, "Lỗi tải video: " + (task.getException() != null ? task.getException().getMessage() : "Thất bại"), Toast.LENGTH_LONG).show();
                    return;
                }

                String publicUrl = SupaHttp.url() + "/storage/v1/object/public/video-banner/" + fileName;
                if (edtDialogDuongDanVideo != null) {
                    edtDialogDuongDanVideo.setText(publicUrl);
                }
                Toast.makeText(this, "Đã tải video lên thành công!", Toast.LENGTH_SHORT).show();
            });

        } catch (Exception e) {
            Toast.makeText(this, "Không thể đọc tệp video: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void luuBannerLenSupabase(String bannerId, String tieuDe, String anh, int thuTu, boolean hoatDong) {
        SupaHttp.async(() -> {
            JSONObject body = new JSONObject();
            body.put("ten_quang_cao", tieuDe);
            body.put("duong_dan_anh", anh);
            body.put("thu_tu_hien_thi", thuTu);
            body.put("trang_thai", hoatDong);

            Map<String, String> headers = new HashMap<>();
            headers.put("Prefer", "return=representation");

            if (bannerId != null && !bannerId.isEmpty()) {
                String path = "/rest/v1/anh_quang_cao?ma_quang_cao=eq." + bannerId;
                return SupaHttp.requestWithHeaders("PATCH", path, body, headers, true);
            } else {
                String path = "/rest/v1/anh_quang_cao";
                return SupaHttp.requestWithHeaders("POST", path, body, headers, true);
            }
        }).addOnCompleteListener(this, task -> {
            if (!task.isSuccessful()) {
                Toast.makeText(this, "Lỗi lưu banner: " + (task.getException() != null ? task.getException().getMessage() : "Thất bại"), Toast.LENGTH_LONG).show();
                return;
            }

            Toast.makeText(this, "Đã lưu banner thành công!", Toast.LENGTH_SHORT).show();
            taiDanhSachBanner();
        });
    }
}
