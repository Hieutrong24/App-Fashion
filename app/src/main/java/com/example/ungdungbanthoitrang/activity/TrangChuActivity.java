package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.BannerAdapter;
import com.example.ungdungbanthoitrang.adapter.DanhMucAdapter;
import com.example.ungdungbanthoitrang.adapter.SanPhamAdapter;
import com.example.ungdungbanthoitrang.model.BannerQuangCao;
import com.example.ungdungbanthoitrang.model.DanhMuc;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.KhoDuLieuMau;
import com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien;
import com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam;
import com.example.ungdungbanthoitrang.repository.QuanLyYeuThich;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaHttp;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class TrangChuActivity extends DataActivity {

    private TextView tvLoiChao;
    private ImageButton btnThongBao;
    private EditText edtTimKiem;

    private ViewPager2 viewPagerBanner;
    private LinearLayout layoutDotsIndicator;
    private BannerAdapter bannerAdapter;
    private final List<BannerQuangCao> danhSachBanner = new ArrayList<>();

    private RecyclerView dsDanhMuc;
    private RecyclerView dsSanPham;

    private LinearLayout btnTrangChu;
    private LinearLayout btnDanhMuc;
    private LinearLayout btnYeuThich;
    private LinearLayout btnGioHang;
    private LinearLayout btnTaiKhoan;

    private final Handler autoSlideHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoSlideRunnable = new Runnable() {
        @Override
        public void run() {
            if (viewPagerBanner == null || danhSachBanner.isEmpty()) return;
            int currentItem = viewPagerBanner.getCurrentItem();
            int nextItem = (currentItem + 1) % danhSachBanner.size();
            viewPagerBanner.setCurrentItem(nextItem, true);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trang_chu);

        anhXaViews();
        hienThiLoiChao();
        caiDatCarouselBanner();
        caiDatDanhMuc();
        caiDatSanPham();
        caiDatSuKien();
        taiDanhSachBanner();
    }

    private void anhXaViews() {
        tvLoiChao = findViewById(R.id.tv_loi_chao);
        btnThongBao = findViewById(R.id.btn_thong_bao);
        edtTimKiem = findViewById(R.id.edt_tim_kiem);

        viewPagerBanner = findViewById(R.id.view_pager_banner);
        layoutDotsIndicator = findViewById(R.id.layout_dots_indicator);

        dsDanhMuc = findViewById(R.id.ds_danh_muc);
        dsSanPham = findViewById(R.id.ds_san_pham);

        btnTrangChu = findViewById(R.id.btn_trang_chu);
        btnDanhMuc = findViewById(R.id.btn_danh_muc);
        btnYeuThich = findViewById(R.id.btn_yeu_thich);
        btnGioHang = findViewById(R.id.btn_gio_hang);
        btnTaiKhoan = findViewById(R.id.btn_tai_khoan);

        TextView btnXemThemDanhMuc = findViewById(R.id.btn_xem_them_danh_muc);
        if (btnXemThemDanhMuc != null) {
            btnXemThemDanhMuc.setOnClickListener(v -> {
                Intent intent = new Intent(TrangChuActivity.this, DanhMucActivity.class);
                startActivity(intent);
            });
        }
    }

    private void caiDatCarouselBanner() {
        bannerAdapter = new BannerAdapter(danhSachBanner, new BannerAdapter.OnBannerClickListener() {
            @Override
            public void onBannerClick(BannerQuangCao banner) {
                Intent intent = new Intent(TrangChuActivity.this, DanhSachSanPhamActivity.class);
                startActivity(intent);
            }

            @Override
            public void onVideoCompleted(int position) {
                if (viewPagerBanner != null && !danhSachBanner.isEmpty()) {
                    int next = (position + 1) % danhSachBanner.size();
                    viewPagerBanner.setCurrentItem(next, true);
                }
            }
        });

        viewPagerBanner.setAdapter(bannerAdapter);
        viewPagerBanner.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                capNhatDotsIndicator(position);
                datLichAutoSlide(position);
            }
        });
    }

    private void datLichAutoSlide(int currentPosition) {
        autoSlideHandler.removeCallbacks(autoSlideRunnable);
        if (danhSachBanner.isEmpty()) return;

        BannerQuangCao currentBanner = danhSachBanner.get(currentPosition);
        if (!currentBanner.isVideo()) {
            autoSlideHandler.postDelayed(autoSlideRunnable, 4000);
        }
    }

    private void caiDatDotsIndicator(int count) {
        if (layoutDotsIndicator == null) return;
        layoutDotsIndicator.removeAllViews();
        if (count <= 1) return;

        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(18, 18);
            params.setMargins(6, 0, 6, 0);
            dot.setLayoutParams(params);

            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(Color.parseColor("#88FFFFFF"));
            dot.setBackground(shape);

            layoutDotsIndicator.addView(dot);
        }
        capNhatDotsIndicator(0);
    }

    private void capNhatDotsIndicator(int activePosition) {
        if (layoutDotsIndicator == null) return;
        int count = layoutDotsIndicator.getChildCount();
        int activeColor = QuanLyGiaoDien.getMauChuDaoInt();

        for (int i = 0; i < count; i++) {
            View dot = layoutDotsIndicator.getChildAt(i);
            if (dot != null) {
                GradientDrawable shape = new GradientDrawable();
                shape.setShape(GradientDrawable.OVAL);
                if (i == activePosition) {
                    shape.setColor(activeColor);
                } else {
                    shape.setColor(Color.parseColor("#88FFFFFF"));
                }
                dot.setBackground(shape);
            }
        }
    }

    private void taiDanhSachBanner() {
        SupaHttp.async(() -> {
            String path = "/rest/v1/anh_quang_cao?select=ma_quang_cao,ten_quang_cao,duong_dan_anh,thu_tu_hien_thi,trang_thai&trang_thai=eq.true&order=thu_tu_hien_thi.asc";
            return SupaHttp.request("GET", path, null, false);
        }).addOnCompleteListener(this, task -> {
            danhSachBanner.clear();

            // Slide 1: 3D 4K Christmas Video Banner
            danhSachBanner.add(new BannerQuangCao(
                    "banner_video_christmas_01",
                    "Bộ Sưu Tập Giáng Sinh 3D 4K",
                    "Khám phá bộ sưu tập thời trang Giáng Sinh đỉnh cao 2026",
                    "https://xiomtbvgxfpmbtumlpoy.supabase.co/storage/v1/object/public/video-banner/cover_christmas_red.jpg",
                    "https://xiomtbvgxfpmbtumlpoy.supabase.co/storage/v1/object/public/video-banner/Christmas_Fashion_3D_4K.mp4",
                    1, true
            ));

            if (task.isSuccessful() && task.getResult() != null) {
                try {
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
                } catch (Exception ignored) {}
            }

            // Fallback image banners if server returns no extra image banners
            if (danhSachBanner.size() <= 1) {
                danhSachBanner.add(new BannerQuangCao(
                        "banner_image_christmas_02",
                        "Ưu Đãi Giáng Sinh",
                        "Giảm giá cực sốc lên tới 50% cho các mẫu trang phục đỏ lễ hội",
                        "https://xiomtbvgxfpmbtumlpoy.supabase.co/storage/v1/object/public/video-banner/cover_christmas_red.jpg?anh=noel-do",
                        "", 2, true
                ));
                danhSachBanner.add(new BannerQuangCao(
                        "banner_image_christmas_03",
                        "Quà Tặng Giáng Sinh",
                        "Nhận ngay bộ quà tặng độc quyền cho mỗi đơn hàng từ 1.000.000đ",
                        "https://xiomtbvgxfpmbtumlpoy.supabase.co/storage/v1/object/public/video-banner/cover_christmas_cream.jpg?anh=noel-kem",
                        "", 3, true
                ));
            }

            bannerAdapter.notifyDataSetChanged();
            caiDatDotsIndicator(danhSachBanner.size());
            datLichAutoSlide(0);
        });
    }

    private void hienThiLoiChao() {
        if (tvLoiChao == null) return;
        String tenUser = QuanLyTaiKhoanTam.getHoTen();
        if (tenUser == null || tenUser.trim().isEmpty()) {
            String email = SupabaseStore.auth != null ? SupabaseStore.auth.getEmail() : null;
            if (email != null && email.contains("@")) {
                tenUser = email.split("@")[0];
            }
        }

        if (tenUser != null && !tenUser.trim().isEmpty()) {
            tvLoiChao.setText("Xin chào, " + tenUser.trim() + " 👋");
        } else {
            tvLoiChao.setText("Xin chào 👋");
        }

        ImageView logoHhd = findViewById(R.id.khung_avatar);
        if (logoHhd != null) {
            logoHhd.setImageResource(R.drawable.launcher_logo);
            logoHhd.setScaleType(ImageView.ScaleType.FIT_CENTER);
        }
    }

    private void caiDatDanhMuc() {
        List<DanhMuc> listDanhMuc = KhoDuLieuMau.getDanhSachDanhMuc();

        DanhMucAdapter adapter = new DanhMucAdapter(listDanhMuc, true, danhMuc -> {
            Intent intent = new Intent(TrangChuActivity.this, DanhSachSanPhamActivity.class);
            intent.putExtra("TEN_DANH_MUC", danhMuc.getTenDanhMuc());
            intent.putExtra("MA_DANH_MUC", danhMuc.getMaDanhMuc());
            startActivity(intent);
        });
        dsDanhMuc.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        dsDanhMuc.setAdapter(adapter);
    }

    private void caiDatSanPham() {
        List<SanPham> listSanPham = KhoDuLieuMau.getDanhSachSanPham();

        SanPhamAdapter adapter = new SanPhamAdapter(listSanPham, new SanPhamAdapter.OnSanPhamClickListener() {
            @Override
            public void onSanPhamClick(SanPham sanPham) {
                Intent intent = new Intent(TrangChuActivity.this, ChiTietSanPhamActivity.class);
                intent.putExtra("MA_SAN_PHAM", sanPham.getId());
                startActivity(intent);
            }

            @Override
            public void onYeuThichClick(SanPham sanPham, int position) {
                if (QuanLyYeuThich.isYeuThich(sanPham)) {
                    Toast.makeText(TrangChuActivity.this, "Đã thêm vào yêu thích", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(TrangChuActivity.this, "Đã xóa khỏi yêu thích", Toast.LENGTH_SHORT).show();
                }
            }
        });
        dsSanPham.setLayoutManager(new GridLayoutManager(this, 2));
        dsSanPham.setAdapter(adapter);
    }

    private void caiDatSuKien() {
        btnThongBao.setOnClickListener(v -> {
            Intent intent = new Intent(TrangChuActivity.this, ThongBaoActivity.class);
            startActivity(intent);
        });

        if (edtTimKiem != null) {
            edtTimKiem.setOnClickListener(v -> {
                Intent intent = new Intent(TrangChuActivity.this, TimKiemSanPhamActivity.class);
                startActivity(intent);
            });
        }

        btnTrangChu.setOnClickListener(v -> Toast.makeText(this, "Bạn đang ở Trang chủ", Toast.LENGTH_SHORT).show());
        btnDanhMuc.setOnClickListener(v -> {
            Intent intent = new Intent(TrangChuActivity.this, DanhMucActivity.class);
            startActivity(intent);
        });
        btnYeuThich.setOnClickListener(v -> {
            Intent intent = new Intent(TrangChuActivity.this, YeuThichActivity.class);
            startActivity(intent);
        });
        btnGioHang.setOnClickListener(v -> {
            Intent intent = new Intent(TrangChuActivity.this, GioHangActivity.class);
            startActivity(intent);
        });
        btnTaiKhoan.setOnClickListener(v -> {
            Intent intent = new Intent(TrangChuActivity.this, TaiKhoanCaNhanActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onPause() {
        autoSlideHandler.removeCallbacks(autoSlideRunnable);
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hienThiLoiChao();
        if (viewPagerBanner != null) {
            datLichAutoSlide(viewPagerBanner.getCurrentItem());
        }
        if (dsSanPham != null && dsSanPham.getAdapter() != null) {
            dsSanPham.getAdapter().notifyDataSetChanged();
        }
    }

    @Override
    protected void onDestroy() {
        autoSlideHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    protected boolean requiresLogin() {
        return false;
    }

    @Override
    protected void onCloudChanged() {
        hienThiLoiChao();
        taiDanhSachBanner();
        if (dsSanPham != null) {
            caiDatSanPham();
            caiDatDanhMuc();
        }
    }
}
