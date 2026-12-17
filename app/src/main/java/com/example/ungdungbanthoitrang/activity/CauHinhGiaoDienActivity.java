package com.example.ungdungbanthoitrang.activity;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.ChuDeGiaoDienAdapter;
import com.example.ungdungbanthoitrang.model.ChuDeGiaoDien;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaHttp;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CauHinhGiaoDienActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private LinearLayout khungDangTai;
    private LinearLayout khungLoiMang;
    private TextView tvNoiDungLoi;
    private Button btnThuLai;

    private TextView tvCauHinhHienTai;

    private Button btnMauMacDinh;
    private Button btnMauTet;
    private Button btnMauGiangSinh;

    private RecyclerView rvChuDeDaLuu;
    private TextView tvDanhSachChuDeTrong;
    private ChuDeGiaoDienAdapter adapter;
    private final List<ChuDeGiaoDien> danhSachChuDe = new ArrayList<>();

    private EditText edtTenChuDe;
    private LinearLayout chonMauNen;
    private LinearLayout chonMauChuDao;
    private LinearLayout chonMauChu;
    private View swMauNen;
    private View swMauChuDao;
    private View swMauChu;
    private TextView tvMauNenHex;
    private TextView tvMauChuDaoHex;
    private TextView tvMauChuHex;
    private String mauNenDangChon = "#FFFFFF";
    private String mauChuDaoDangChon = "#006D68";
    private String mauChuDangChon = "#1F2937";
    private TextView tvLoiNhapLieu;

    private LinearLayout previewKhungNen;
    private TextView previewTvTieuDe;
    private TextView previewTvMoTa;
    private Button previewBtnMau;

    private Button btnLuuChuDe;
    private Button btnApDungChuDe;

    private int maChuDeEditing = -1;
    private boolean isSubmitting = false;

    @Override
    protected boolean usesCustomerTheme() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_UngDungBanThoiTrang_Admin);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cau_hinh_giao_dien);

        if (!SupabaseStore.admin) {
            Toast.makeText(this, "Bạn không có quyền quản trị.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        anhXaViews();
        capNhatMauDangChon(mauNenDangChon, mauChuDaoDangChon, mauChuDangChon);
        caiDatSuKien();
        caiDatDanhSach();
        taiToanBoDuLieu();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai_cau_hinh);
        khungDangTai = findViewById(R.id.khung_dang_tai);
        khungLoiMang = findViewById(R.id.khung_loi_mang);
        tvNoiDungLoi = findViewById(R.id.tv_noi_dung_loi);
        btnThuLai = findViewById(R.id.btn_thu_lai);

        tvCauHinhHienTai = findViewById(R.id.tv_cau_hinh_hien_tai);

        btnMauMacDinh = findViewById(R.id.btn_mau_mac_dinh);
        btnMauTet = findViewById(R.id.btn_mau_tet);
        btnMauGiangSinh = findViewById(R.id.btn_mau_giang_sinh);

        rvChuDeDaLuu = findViewById(R.id.rv_chu_de_da_luu);
        tvDanhSachChuDeTrong = findViewById(R.id.tv_danh_sach_chu_de_trong);

        edtTenChuDe = findViewById(R.id.edt_ten_chu_de);
        chonMauNen = findViewById(R.id.chon_mau_nen);
        chonMauChuDao = findViewById(R.id.chon_mau_chu_dao);
        chonMauChu = findViewById(R.id.chon_mau_chu);
        swMauNen = findViewById(R.id.sw_mau_nen);
        swMauChuDao = findViewById(R.id.sw_mau_chu_dao);
        swMauChu = findViewById(R.id.sw_mau_chu);
        tvMauNenHex = findViewById(R.id.tv_mau_nen_hex);
        tvMauChuDaoHex = findViewById(R.id.tv_mau_chu_dao_hex);
        tvMauChuHex = findViewById(R.id.tv_mau_chu_hex);
        tvLoiNhapLieu = findViewById(R.id.tv_loi_nhap_lieu);

        previewKhungNen = findViewById(R.id.preview_khung_nen);
        previewTvTieuDe = findViewById(R.id.preview_tv_tieu_de);
        previewTvMoTa = findViewById(R.id.preview_tv_mo_ta);
        previewBtnMau = findViewById(R.id.preview_btn_mau);

        btnLuuChuDe = findViewById(R.id.btn_luu_chu_de);
        btnApDungChuDe = findViewById(R.id.btn_ap_dung_chu_de);
    }

    private void caiDatDanhSach() {
        adapter = new ChuDeGiaoDienAdapter(danhSachChuDe, chuDe -> {
            maChuDeEditing = chuDe.getMaChuDe();
            edtTenChuDe.setText(chuDe.getTenChuDe());
            capNhatMauDangChon(chuDe.getMauNen(), chuDe.getMauChuDao(), chuDe.getMauChu());
            capNhatKhungXemTruoc();
            Toast.makeText(this, "Đã chọn chủ đề: " + chuDe.getTenChuDe(), Toast.LENGTH_SHORT).show();
        });
        rvChuDeDaLuu.setLayoutManager(new LinearLayoutManager(this));
        rvChuDeDaLuu.setAdapter(adapter);
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());
        btnThuLai.setOnClickListener(v -> taiToanBoDuLieu());

        btnMauMacDinh.setOnClickListener(v -> chonMauGiaoDien("Mặc định", "#FFFFFF", "#006D68", "#1F2937"));
        btnMauTet.setOnClickListener(v -> chonMauGiaoDien("Tết", "#FFF8F0", "#D32F2F", "#212121"));
        btnMauGiangSinh.setOnClickListener(v -> chonMauGiaoDien("Giáng sinh", "#F4F9F4", "#1B5E20", "#1C2826"));

        chonMauNen.setOnClickListener(v -> moBangChonMau("nền"));
        chonMauChuDao.setOnClickListener(v -> moBangChonMau("chủ đạo"));
        chonMauChu.setOnClickListener(v -> moBangChonMau("chữ"));

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                capNhatKhungXemTruoc();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        edtTenChuDe.addTextChangedListener(watcher);

        btnLuuChuDe.setOnClickListener(v -> luuChuDe());
        btnApDungChuDe.setOnClickListener(v -> apDungChuDe());
    }

    private String selectedMaQuangCao = "banner_video_christmas_01";

    private void chonMauGiaoDien(String ten, String hexNen, String hexChuDao, String hexChu) {
        maChuDeEditing = -1;
        if ("Giáng sinh".equals(ten)) {
            selectedMaQuangCao = "banner_video_christmas_01";
        }
        edtTenChuDe.setText(ten);
        capNhatMauDangChon(hexNen, hexChuDao, hexChu);
        capNhatKhungXemTruoc();
    }

    private void capNhatMauDangChon(String nen, String chuDao, String chu) {
        mauNenDangChon = chuanHoaMaHex(nen);
        mauChuDaoDangChon = chuanHoaMaHex(chuDao);
        mauChuDangChon = chuanHoaMaHex(chu);
        if (mauNenDangChon == null) mauNenDangChon = "#FFFFFF";
        if (mauChuDaoDangChon == null) mauChuDaoDangChon = "#006D68";
        if (mauChuDangChon == null) mauChuDangChon = "#1F2937";
        capNhatTheMau(swMauNen, tvMauNenHex, mauNenDangChon);
        capNhatTheMau(swMauChuDao, tvMauChuDaoHex, mauChuDaoDangChon);
        capNhatTheMau(swMauChu, tvMauChuHex, mauChuDangChon);
    }

    private void capNhatTheMau(View swatch, TextView label, String hex) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(Color.parseColor(hex));
        drawable.setStroke(dp(1), 0xFFB8C2C5);
        swatch.setBackground(drawable);
        label.setText("Chạm để chọn màu · " + hex);
    }

    private void moBangChonMau(String loaiMau) {
        String[] palette = {
                "#FFFFFF", "#F5F5F5", "#FFF8F0", "#F4F9F4",
                "#E0F2F1", "#E8F5E9", "#E3F2FD", "#EDE7F6",
                "#FFF3E0", "#FCE4EC", "#B2DFDB", "#C8E6C9",
                "#006D68", "#00897B", "#1B5E20", "#2E7D32",
                "#1565C0", "#1976D2", "#D32F2F", "#C62828",
                "#EF6C00", "#6A1B9A", "#AD1457", "#455A64",
                "#212121", "#37474F", "#424242", "#000000"
        };
        int columns = 4;
        final android.app.AlertDialog[] dialog = new android.app.AlertDialog[1];
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(8), dp(12), dp(8));

        for (int first = 0; first < palette.length; first += columns) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER);
            for (int index = first; index < Math.min(first + columns, palette.length); index++) {
                String color = palette[index];
                LinearLayout option = new LinearLayout(this);
                option.setOrientation(LinearLayout.VERTICAL);
                option.setGravity(android.view.Gravity.CENTER);
                option.setPadding(dp(4), dp(6), dp(4), dp(6));
                option.setContentDescription("Chọn màu " + color);
                option.setClickable(true);
                option.setFocusable(true);

                View swatch = new View(this);
                GradientDrawable swatchBackground = new GradientDrawable();
                swatchBackground.setShape(GradientDrawable.OVAL);
                swatchBackground.setColor(Color.parseColor(color));
                swatchBackground.setStroke(dp(1), 0xFFB8C2C5);
                swatch.setBackground(swatchBackground);
                option.addView(swatch, new LinearLayout.LayoutParams(dp(34), dp(34)));

                TextView colorCode = new TextView(this);
                colorCode.setText(color);
                colorCode.setTextSize(8);
                colorCode.setTextColor(getColor(R.color.mau_chu_phu));
                colorCode.setGravity(android.view.Gravity.CENTER);
                colorCode.setSingleLine(true);
                option.addView(colorCode);

                option.setOnClickListener(v -> {
                    switch (loaiMau) {
                        case "nền":
                            mauNenDangChon = color;
                            break;
                        case "chủ đạo":
                            mauChuDaoDangChon = color;
                            break;
                        default:
                            mauChuDangChon = color;
                            break;
                    }
                    capNhatMauDangChon(mauNenDangChon, mauChuDaoDangChon, mauChuDangChon);
                    capNhatKhungXemTruoc();
                    dialog[0].dismiss();
                });
                row.addView(option, new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            }
            content.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        dialog[0] = new android.app.AlertDialog.Builder(this)
                .setTitle("Chọn màu " + loaiMau)
                .setView(scroll)
                .setNegativeButton("Hủy", null)
                .create();
        dialog[0].show();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    public static String chuanHoaMaHex(String val) {
        if (val == null) return null;
        String s = val.trim();
        if (!s.startsWith("#")) s = "#" + s;
        s = s.toUpperCase(Locale.ROOT);
        if (s.matches("^#([0-9A-F]{6})$")) {
            return s;
        }
        return null;
    }

    private boolean capNhatKhungXemTruoc() {
        String nen = chuanHoaMaHex(mauNenDangChon);
        String chuDao = chuanHoaMaHex(mauChuDaoDangChon);
        String chu = chuanHoaMaHex(mauChuDangChon);

        if (nen == null || chuDao == null || chu == null) {
            tvLoiNhapLieu.setVisibility(View.VISIBLE);
            tvLoiNhapLieu.setText("Vui lòng chọn màu từ bảng màu.");
            return false;
        }

        tvLoiNhapLieu.setVisibility(View.GONE);
        try {
            previewKhungNen.setBackgroundColor(Color.parseColor(nen));
            previewTvTieuDe.setTextColor(Color.parseColor(chu));
            previewTvMoTa.setTextColor(Color.parseColor(chu));

            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.RECTANGLE);
            drawable.setCornerRadius(16);
            drawable.setColor(Color.parseColor(chuDao));
            previewBtnMau.setBackground(drawable);
            previewBtnMau.setTextColor(Color.WHITE);
            return true;
        } catch (Exception e) {
            tvLoiNhapLieu.setVisibility(View.VISIBLE);
            tvLoiNhapLieu.setText("Không thể cập nhật bản xem trước màu.");
            return false;
        }
    }

    private void taiToanBoDuLieu() {
        khungLoiMang.setVisibility(View.GONE);
        khungDangTai.setVisibility(View.VISIBLE);

        SupaHttp.async(() -> {
            // 1. Fetch Cau hinh giao dien hien tai
            String pathConfig = "/rest/v1/cau_hinh_giao_dien?select=ma_cau_hinh,ten_chu_de,mau_nen,mau_chu_dao,mau_chu,ma_quang_cao,ngay_cap_nhat&ma_cau_hinh=eq.1";
            Object resConfig = SupaHttp.request("GET", pathConfig, null, true);

            // 2. Fetch Chu de giao dien list
            String pathThemes = "/rest/v1/chu_de_giao_dien?select=ma_chu_de,ten_chu_de,mau_nen,mau_chu_dao,mau_chu,ngay_tao,ngay_cap_nhat&order=ma_chu_de.asc";
            Object resThemes = SupaHttp.request("GET", pathThemes, null, true);

            Map<String, Object> result = new HashMap<>();
            result.put("config", resConfig);
            result.put("themes", resThemes);
            return result;
        }).addOnCompleteListener(this, task -> {
            khungDangTai.setVisibility(View.GONE);
            if (!task.isSuccessful()) {
                khungLoiMang.setVisibility(View.VISIBLE);
                tvNoiDungLoi.setText(task.getException() != null ? task.getException().getMessage() : "Lỗi kết nối máy chủ");
                return;
            }

            try {
                Map<String, Object> data = task.getResult();
                // 1. Render active theme
                JSONArray configArr = (JSONArray) data.get("config");
                if (configArr != null && configArr.length() > 0) {
                    JSONObject cfg = configArr.getJSONObject(0);
                    String ten = cfg.optString("ten_chu_de", "Mặc định");
                    String nen = cfg.optString("mau_nen", "#FFFFFF");
                    String chuDao = cfg.optString("mau_chu_dao", "#006D68");
                    String chu = cfg.optString("mau_chu", "#1F2937");
                    tvCauHinhHienTai.setText("Tên: " + ten + "\nNền: " + nen + " | Chủ đạo: " + chuDao + " | Chữ: " + chu);

                    // Pre-fill form if empty
                    if (TextUtils.isEmpty(edtTenChuDe.getText().toString().trim())) {
                        chonMauGiaoDien(ten, nen, chuDao, chu);
                    }
                } else {
                    tvCauHinhHienTai.setText("Chưa cấu hình (ma_cau_hinh = 1)");
                }

                // 2. Render saved themes list
                JSONArray themesArr = (JSONArray) data.get("themes");
                danhSachChuDe.clear();
                if (themesArr != null) {
                    for (int i = 0; i < themesArr.length(); i++) {
                        JSONObject row = themesArr.getJSONObject(i);
                        ChuDeGiaoDien item = new ChuDeGiaoDien();
                        item.setMaChuDe(row.optInt("ma_chu_de", -1));
                        item.setTenChuDe(row.optString("ten_chu_de", ""));
                        item.setMauNen(row.optString("mau_nen", "#FFFFFF"));
                        item.setMauChuDao(row.optString("mau_chu_dao", "#006D68"));
                        item.setMauChu(row.optString("mau_chu", "#1F2937"));
                        item.setNgayTao(row.optString("ngay_tao", ""));
                        item.setNgayCapNhat(row.optString("ngay_cap_nhat", ""));
                        danhSachChuDe.add(item);
                    }
                }

                if (danhSachChuDe.isEmpty()) {
                    tvDanhSachChuDeTrong.setVisibility(View.VISIBLE);
                    rvChuDeDaLuu.setVisibility(View.GONE);
                } else {
                    tvDanhSachChuDeTrong.setVisibility(View.GONE);
                    rvChuDeDaLuu.setVisibility(View.VISIBLE);
                }
                adapter.notifyDataSetChanged();

            } catch (Exception e) {
                khungLoiMang.setVisibility(View.VISIBLE);
                tvNoiDungLoi.setText("Không thể đọc phản hồi dữ liệu từ Supabase: " + e.getMessage());
            }
        });
    }

    private void luuChuDe() {
        if (isSubmitting) return;

        String name = edtTenChuDe.getText().toString().trim();
        String nen = chuanHoaMaHex(mauNenDangChon);
        String chuDao = chuanHoaMaHex(mauChuDaoDangChon);
        String chu = chuanHoaMaHex(mauChuDangChon);

        if (TextUtils.isEmpty(name)) {
            Toast.makeText(this, "Vui lòng nhập tên chủ đề", Toast.LENGTH_SHORT).show();
            edtTenChuDe.requestFocus();
            return;
        }

        if (nen == null || chuDao == null || chu == null) {
            Toast.makeText(this, "Vui lòng chọn đủ màu nền, màu chủ đạo và màu chữ", Toast.LENGTH_SHORT).show();
            return;
        }

        isSubmitting = true;
        datTrangThaiNut(false);

        SupaHttp.async(() -> {
            JSONObject body = new JSONObject();
            body.put("ten_chu_de", name);
            body.put("mau_nen", nen);
            body.put("mau_chu_dao", chuDao);
            body.put("mau_chu", chu);
            body.put("ma_quang_cao", selectedMaQuangCao);

            Map<String, String> headers = new HashMap<>();
            headers.put("Prefer", "return=representation");

            if (maChuDeEditing != -1) {
                // UPDATE existing theme
                String path = "/rest/v1/chu_de_giao_dien?ma_chu_de=eq." + maChuDeEditing;
                return SupaHttp.requestWithHeaders("PATCH", path, body, headers, true);
            } else {
                // INSERT new theme
                String path = "/rest/v1/chu_de_giao_dien";
                return SupaHttp.requestWithHeaders("POST", path, body, headers, true);
            }
        }).addOnCompleteListener(this, task -> {
            isSubmitting = false;
            datTrangThaiNut(true);

            if (!task.isSuccessful()) {
                Toast.makeText(this, "Lỗi khi lưu chủ đề: " + (task.getException() != null ? task.getException().getMessage() : "Không thể kết nối"), Toast.LENGTH_LONG).show();
                return;
            }

            try {
                Object response = task.getResult();
                if (!(response instanceof JSONArray) || ((JSONArray) response).length() != 1) {
                    Toast.makeText(this,
                            "Không lưu được: máy chủ không xác nhận đúng một chủ đề.",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                JSONObject saved = ((JSONArray) response).getJSONObject(0);
                boolean idMatches = maChuDeEditing == -1
                        ? saved.optInt("ma_chu_de", -1) > 0
                        : saved.optInt("ma_chu_de", -1) == maChuDeEditing;
                if (!idMatches
                        || !name.equals(saved.optString("ten_chu_de"))
                        || !nen.equalsIgnoreCase(saved.optString("mau_nen"))
                        || !chuDao.equalsIgnoreCase(saved.optString("mau_chu_dao"))
                        || !chu.equalsIgnoreCase(saved.optString("mau_chu"))
                        || !selectedMaQuangCao.equals(saved.optString("ma_quang_cao"))) {
                    Toast.makeText(this,
                            "Không lưu được: dữ liệu máy chủ trả về không khớp chủ đề vừa gửi.",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                Toast.makeText(this, "Đã lưu chủ đề vào máy chủ thành công!", Toast.LENGTH_SHORT).show();
                taiToanBoDuLieu();
            } catch (Exception e) {
                Toast.makeText(this, "Không thể xác nhận chủ đề đã lưu: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void apDungChuDe() {
        if (isSubmitting) return;

        String name = edtTenChuDe.getText().toString().trim();
        String nen = chuanHoaMaHex(mauNenDangChon);
        String chuDao = chuanHoaMaHex(mauChuDaoDangChon);
        String chu = chuanHoaMaHex(mauChuDangChon);

        if (TextUtils.isEmpty(name)) {
            Toast.makeText(this, "Vui lòng nhập tên chủ đề trước khi áp dụng", Toast.LENGTH_SHORT).show();
            edtTenChuDe.requestFocus();
            return;
        }

        if (nen == null || chuDao == null || chu == null) {
            Toast.makeText(this, "Vui lòng chọn đủ màu nền, màu chủ đạo và màu chữ", Toast.LENGTH_SHORT).show();
            return;
        }

        isSubmitting = true;
        datTrangThaiNut(false);

        SupaHttp.async(() -> {
            JSONObject body = new JSONObject();
            body.put("ten_chu_de", name);
            body.put("mau_nen", nen);
            body.put("mau_chu_dao", chuDao);
            body.put("mau_chu", chu);

            Map<String, String> headers = new HashMap<>();
            headers.put("Prefer", "return=representation");

            String path = "/rest/v1/cau_hinh_giao_dien?ma_cau_hinh=eq.1";
            return SupaHttp.requestWithHeaders("PATCH", path, body, headers, true);
        }).addOnCompleteListener(this, task -> {
            isSubmitting = false;
            datTrangThaiNut(true);

            if (!task.isSuccessful()) {
                Toast.makeText(this, "Không thể áp dụng chủ đề (Lỗi quyền truy cập hoặc kết nối): " + (task.getException() != null ? task.getException().getMessage() : "Không thể kết nối"), Toast.LENGTH_LONG).show();
                return;
            }

            try {
                Object res = task.getResult();
                if (!(res instanceof JSONArray) || ((JSONArray) res).length() != 1) {
                    Toast.makeText(this,
                            "Không áp dụng được: máy chủ không xác nhận đúng một bản ghi đã cập nhật.",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                JSONObject updated = ((JSONArray) res).getJSONObject(0);
                if (updated.optInt("ma_cau_hinh", -1) != 1
                        || !name.equals(updated.optString("ten_chu_de"))
                        || !nen.equalsIgnoreCase(updated.optString("mau_nen"))
                        || !chuDao.equalsIgnoreCase(updated.optString("mau_chu_dao"))
                        || !chu.equalsIgnoreCase(updated.optString("mau_chu"))) {
                    Toast.makeText(this,
                            "Không áp dụng được: dữ liệu máy chủ trả về không khớp cấu hình vừa chọn.",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                Toast.makeText(this, "Đã áp dụng chủ đề mới cho ứng dụng thành công!", Toast.LENGTH_SHORT).show();
                com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien.luuMauVaoCache(this, nen, chuDao, chu, name, String.valueOf(System.currentTimeMillis()));
                com.example.ungdungbanthoitrang.supabase.SupaDb.refreshAll();
                taiToanBoDuLieu();
            } catch (Exception e) {
                Toast.makeText(this, "Đã áp dụng chủ đề nhưng có lỗi đọc phản hồi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void datTrangThaiNut(boolean enabled) {
        btnLuuChuDe.setEnabled(enabled);
        btnApDungChuDe.setEnabled(enabled);
        btnMauMacDinh.setEnabled(enabled);
        btnMauTet.setEnabled(enabled);
        btnMauGiangSinh.setEnabled(enabled);
    }
}
