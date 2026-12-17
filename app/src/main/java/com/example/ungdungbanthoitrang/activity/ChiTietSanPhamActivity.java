package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.KhoDuLieuMau;
import com.example.ungdungbanthoitrang.repository.QuanLyGioHang;
import com.example.ungdungbanthoitrang.repository.QuanLyYeuThich;
import com.example.ungdungbanthoitrang.supabase.SupaDocument;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChiTietSanPhamActivity extends DataActivity {

    private static final String DEMO_REVIEW_PREFIX = "[Đánh giá mẫu]";
    private static final int REVIEW_STAR_COLOR = Color.rgb(245, 166, 35);
    private static final String[] DEMO_REVIEW_COMMENTS = {
            "Form áo vừa vặn, vai đứng đẹp; mình mặc size M thấy thoải mái.",
            "Chất vải mềm và khá thoáng, mặc cả ngày không bị bí.",
            "Mình chọn size L, form rộng vừa phải; đường may nhìn gọn gàng.",
            "Áo lên dáng đẹp, chất liệu dày vừa phải mà không quá nóng.",
            "Size đúng như mô tả, phần cổ giữ form tốt sau vài lần giặt.",
            "Vải mịn, co giãn nhẹ; mặc đi làm nhìn gọn gàng."
    };

    private ImageButton btnQuayLaiChiTiet;
    private ImageButton btnYeuThichSanPham;
    private ImageView imgSanPhamChiTiet;
    private TextView tvTenSanPham;
    private TextView tvGiaSanPham;
    private TextView tvGiaNiemYet;
    private TextView tvPhanTramGiam;
    private TextView tvMoTaSanPham;
    private TextView tvTongQuanDanhGia;
    private LinearLayout khungDanhSachDanhGia;

    private LinearLayout nhomKichCo;
    private LinearLayout nhomMauSac;
    private final List<TextView> sizeChips = new ArrayList<>();
    private final List<TextView> colorChips = new ArrayList<>();

    private TextView btnGiamSoLuong;
    private TextView tvSoLuong;
    private TextView btnTangSoLuong;
    private Button btnThemVaoGio;

    private SanPham sanPhamHienTai;
    private String selectedSize = "";
    private String selectedColor = "";
    private int soLuongHienTai = 1;
    private int variantPriceRequestVersion;
    private double selectedUnitPrice;
    private double selectedOriginalPrice;
    private boolean variantPriceReady;
    private boolean variantPriceLoading;
    private int selectedVariantStock = -1;
    private boolean addingToCart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_san_pham);

        layDuLieuIntent();
        anhXaViews();
        hienThiThongTin();
        caiDatChonKichCo();
        caiDatChonMauSac();
        caiDatTangGiamSoLuong();
        caiDatSuKien();
        taiDanhGiaSanPham();
    }

    private void layDuLieuIntent() {
        Intent intent = getIntent();
        String maSp = "SP001";
        if (intent != null && intent.hasExtra("MA_SAN_PHAM")) {
            maSp = intent.getStringExtra("MA_SAN_PHAM");
        }
        sanPhamHienTai = KhoDuLieuMau.timSanPhamTheoId(maSp);
    }

    private void anhXaViews() {
        btnQuayLaiChiTiet = findViewById(R.id.btn_quay_lai_chi_tiet);
        btnYeuThichSanPham = findViewById(R.id.btn_yeu_thich_san_pham);
        imgSanPhamChiTiet = findViewById(R.id.img_san_pham_chi_tiet);
        tvTenSanPham = findViewById(R.id.tv_ten_san_pham);
        tvGiaSanPham = findViewById(R.id.tv_gia_san_pham);
        tvGiaNiemYet = findViewById(R.id.tv_gia_niem_yet_chi_tiet);
        tvPhanTramGiam = findViewById(R.id.tv_phan_tram_giam_chi_tiet);
        tvMoTaSanPham = findViewById(R.id.tv_mo_ta_san_pham);
        tvTongQuanDanhGia = findViewById(R.id.tv_tong_quan_danh_gia);
        khungDanhSachDanhGia = findViewById(R.id.khung_danh_sach_danh_gia);

        nhomKichCo = findViewById(R.id.nhom_kich_co);
        nhomMauSac = findViewById(R.id.nhom_mau_sac);

        btnGiamSoLuong = findViewById(R.id.btn_giam_so_luong);
        tvSoLuong = findViewById(R.id.tv_so_luong);
        btnTangSoLuong = findViewById(R.id.btn_tang_so_luong);
        btnThemVaoGio = findViewById(R.id.btn_them_vao_gio);
    }

    private void hienThiThongTin() {
        if (sanPhamHienTai != null) {
            tvTenSanPham.setText(sanPhamHienTai.getTenSanPham());
            hienThiGia(sanPhamHienTai.getGiaSo(), sanPhamHienTai.getGiaNiemYetSo());
            if (sanPhamHienTai.getMoTa() != null && !sanPhamHienTai.getMoTa().isEmpty()) {
                tvMoTaSanPham.setText(moTaKhongHienThiNguonShopee(sanPhamHienTai.getMoTa()));
            }
            com.bumptech.glide.Glide.with(this).load(sanPhamHienTai.getHinhAnh()).placeholder(sanPhamHienTai.getAnhResId()).into(imgSanPhamChiTiet);
            capNhatIconYeuThich();
        }
    }

    private void capNhatIconYeuThich() {
        if (QuanLyYeuThich.isYeuThich(sanPhamHienTai)) {
            btnYeuThichSanPham.setImageResource(R.drawable.ic_yeu_thich_day);
        } else {
            btnYeuThichSanPham.setImageResource(R.drawable.ic_yeu_thich);
        }
    }

    private void caiDatChonKichCo() {
        nhomKichCo.removeAllViews();
        sizeChips.clear();
        if (sanPhamHienTai == null) return;
        for (String size : sanPhamHienTai.getKichCoChoPhep()) {
            TextView chip = taoChipVariant(size);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(40));
            params.setMargins(0, 0, dp(8), 0);
            nhomKichCo.addView(chip, params);
            sizeChips.add(chip);
            chip.setOnClickListener(v -> {
                selectedSize = size.equals(selectedSize) ? "" : size;
                capNhatGiaBienThe();
            });
        }
    }

    private void caiDatChonMauSac() {
        nhomMauSac.removeAllViews();
        colorChips.clear();
        if (sanPhamHienTai == null) return;
        for (String color : sanPhamHienTai.getMauSacChoPhep()) {
            TextView chip = taoChipVariant(color);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(40));
            params.setMargins(0, 0, dp(8), 0);
            nhomMauSac.addView(chip, params);
            colorChips.add(chip);
            chip.setOnClickListener(v -> {
                selectedColor = color.equals(selectedColor) ? "" : color;
                capNhatGiaBienThe();
            });
        }
    }

    private TextView taoChipVariant(String label) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextSize(14);
        chip.setTypeface(null, android.graphics.Typeface.BOLD);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(16), 0, dp(16), 0);
        chip.setClickable(true);
        chip.setFocusable(true);
        return chip;
    }

    private void capNhatChipVariant(List<TextView> chips, boolean kichCo) {
        for (TextView chip : chips) {
            String label = chip.getText().toString();
            boolean isSelected = label.equals(kichCo ? selectedSize : selectedColor);
            boolean conHang = sanPhamHienTai != null && sanPhamHienTai.coTheChonBienThe(
                    kichCo ? label : selectedSize, kichCo ? selectedColor : label);
            chip.setSelected(isSelected);
            chip.setEnabled(!addingToCart && (conHang || isSelected));
            chip.setAlpha(conHang ? 1f : 0.4f);
            chip.setContentDescription(conHang ? label : label + ", hết hàng hoặc không có biến thể phù hợp");
            chip.setBackgroundResource(isSelected ? R.drawable.bg_chip_chon : R.drawable.bg_chip_khong_chon);
            chip.setTextColor(isSelected ? Color.WHITE
                    : ContextCompat.getColor(this, R.color.mau_chu_chinh));
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void caiDatTangGiamSoLuong() {
        btnGiamSoLuong.setOnClickListener(v -> {
            if (soLuongHienTai > 1) {
                soLuongHienTai--;
                capNhatTrangThaiSoLuong();
            }
        });

        btnTangSoLuong.setOnClickListener(v -> {
            if (soLuongHienTai < gioiHanSoLuong()) {
                soLuongHienTai++;
                capNhatTrangThaiSoLuong();
            }
        });
        capNhatTrangThaiBienThe();
    }

    private boolean daChonBienThe() {
        return !selectedSize.isEmpty() && !selectedColor.isEmpty();
    }

    private int gioiHanSoLuong() {
        if (sanPhamHienTai == null || selectedVariantStock < 0) return 0;
        int trongGio = QuanLyGioHang.soLuongCuaBienThe(sanPhamHienTai.getId(), selectedSize, selectedColor);
        return SanPham.soLuongCoTheThem(selectedVariantStock, trongGio);
    }

    private void capNhatTrangThaiBienThe() {
        capNhatChipVariant(sizeChips, true);
        capNhatChipVariant(colorChips, false);
        capNhatTrangThaiSoLuong();
    }

    private void capNhatTrangThaiSoLuong() {
        int gioiHan = gioiHanSoLuong();
        boolean conBienThe = sanPhamHienTai != null && sanPhamHienTai.coTheChonBienThe("", "");
        boolean bietTonKho = selectedVariantStock >= 0;
        if (!conBienThe || bietTonKho) {
            soLuongHienTai = Math.min(Math.max(1, soLuongHienTai), gioiHan);
        } else {
            soLuongHienTai = Math.max(1, soLuongHienTai);
        }

        tvSoLuong.setText(String.valueOf(soLuongHienTai));
        boolean chinhSoLuong = !addingToCart && variantPriceReady && gioiHan > 0;
        capNhatNut(btnGiamSoLuong, chinhSoLuong && soLuongHienTai > 1);
        capNhatNut(btnTangSoLuong, chinhSoLuong && soLuongHienTai < gioiHan);
        capNhatNut(btnThemVaoGio, conBienThe && !addingToCart
                && (!daChonBienThe() || variantPriceReady && gioiHan > 0));
        if (sanPhamHienTai != null && (!conBienThe || selectedVariantStock == 0)) {
            btnThemVaoGio.setText("Hết hàng");
        } else if (bietTonKho && gioiHan == 0) {
            btnThemVaoGio.setText("Đã đạt giới hạn trong giỏ");
        } else {
            btnThemVaoGio.setText(R.string.them_vao_gio);
        }
    }

    private void capNhatNut(View button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.4f);
    }

    private void capNhatGiaBienThe() {
        int requestVersion = ++variantPriceRequestVersion;
        variantPriceReady = false;
        variantPriceLoading = false;
        selectedVariantStock = -1;
        if (sanPhamHienTai == null || !daChonBienThe()) {
            if (sanPhamHienTai != null) {
                hienThiGia(sanPhamHienTai.getGiaSo(), sanPhamHienTai.getGiaNiemYetSo());
            }
            capNhatTrangThaiBienThe();
            return;
        }
        hienThiGia(sanPhamHienTai.getGiaSo(), sanPhamHienTai.getGiaNiemYetSo());
        Map<String, Object> variant = sanPhamHienTai.getVariantPrice(selectedSize, selectedColor);
        if (variant != null) {
            double salePrice = SupabaseStore.num(variant, "price");
            if (salePrice <= 0) salePrice = SupabaseStore.num(variant, "salePrice");
            if (salePrice <= 0) salePrice = SupabaseStore.num(variant, "regularPrice");
            double originalPrice = SupabaseStore.num(variant, "originalPrice");
            if (originalPrice <= 0) originalPrice = SupabaseStore.num(variant, "regularPrice");
            if (salePrice > 0) {
                hienThiGia(salePrice, originalPrice > 0
                        ? originalPrice : sanPhamHienTai.getGiaNiemYetSo());
            }
        }
        variantPriceLoading = true;
        capNhatTrangThaiBienThe();
        SupabaseStore.variantPrice(sanPhamHienTai.getId(), selectedSize, selectedColor)
                .addOnSuccessListener(this, result -> {
                    if (isFinishing() || isDestroyed() || requestVersion != variantPriceRequestVersion) return;
                    double salePrice = SupabaseStore.num(result, "price");
                    double originalPrice = SupabaseStore.num(result, "originalPrice");
                    variantPriceLoading = false;
                    if (!(result.get("stock") instanceof Number)) {
                        capNhatTrangThaiBienThe();
                        SupabaseStore.message("Không thể kiểm tra tồn kho của biến thể đã chọn.");
                        return;
                    }
                    selectedVariantStock = Math.max(0, ((Number) result.get("stock")).intValue());
                    sanPhamHienTai.capNhatTonKhoBienThe(selectedSize, selectedColor, selectedVariantStock);
                    variantPriceReady = salePrice > 0;
                    if (variantPriceReady) {
                        hienThiGia(salePrice, originalPrice);
                    } else if (selectedVariantStock > 0) {
                        SupabaseStore.message("Không thể cập nhật giá của biến thể đã chọn.");
                    }
                    capNhatTrangThaiBienThe();
                })
                .addOnFailureListener(this, error -> {
                    if (isFinishing() || isDestroyed() || requestVersion != variantPriceRequestVersion) return;
                    variantPriceLoading = false;
                    variantPriceReady = false;
                    capNhatTrangThaiBienThe();
                    SupabaseStore.error(error);
                });
    }

    private void hienThiGia(double salePrice, double listPrice) {
        selectedUnitPrice = salePrice;
        selectedOriginalPrice = listPrice;
        tvGiaSanPham.setText(SanPham.formatGia(salePrice));
        if (listPrice > salePrice && listPrice > 0) {
            tvGiaNiemYet.setText(SanPham.formatGia(listPrice));
            tvGiaNiemYet.setPaintFlags(tvGiaNiemYet.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tvGiaNiemYet.setVisibility(android.view.View.VISIBLE);
            tvPhanTramGiam.setText("-" + Math.round((listPrice - salePrice) * 100 / listPrice) + "%");
            tvPhanTramGiam.setVisibility(android.view.View.VISIBLE);
        } else {
            tvGiaNiemYet.setVisibility(android.view.View.GONE);
            tvPhanTramGiam.setVisibility(android.view.View.GONE);
        }
    }

    private void caiDatSuKien() {
        btnQuayLaiChiTiet.setOnClickListener(v -> finish());

        btnYeuThichSanPham.setOnClickListener(v -> {
            if(!SupabaseStore.ready){startActivity(new Intent(this,DangNhapActivity.class));return;}
            QuanLyYeuThich.toggleYeuThich(sanPhamHienTai).addOnSuccessListener(this, favorite -> {
                capNhatIconYeuThich();
                Toast.makeText(this, favorite ? "Đã thêm vào danh sách yêu thích"
                        : "Đã xóa khỏi danh sách yêu thích", Toast.LENGTH_SHORT).show();
            });
        });

        btnThemVaoGio.setOnClickListener(v -> xuLyThemVaoGio());
    }

    private void xuLyThemVaoGio() {
        if(!SupabaseStore.ready){startActivity(new Intent(this,DangNhapActivity.class));return;}
        if(sanPhamHienTai==null){SupabaseStore.message("Sản phẩm không còn bán.");return;}
        if (selectedSize.isEmpty() || selectedColor.isEmpty()||!sanPhamHienTai.getKichCoChoPhep().contains(selectedSize)||!sanPhamHienTai.getMauSacChoPhep().contains(selectedColor)) {
            Toast.makeText(this, getString(R.string.loi_chua_chon_size_mau), Toast.LENGTH_SHORT).show();
            return;
        }
        if (variantPriceLoading || !variantPriceReady) {
            SupabaseStore.message("Đang cập nhật giá biến thể. Vui lòng thử lại.");
            return;
        }
        if (soLuongHienTai < 1 || soLuongHienTai > gioiHanSoLuong()) {
            capNhatTrangThaiSoLuong();
            SupabaseStore.message("Số lượng trong giỏ đã đạt tồn kho của size/màu này.");
            return;
        }
        if (addingToCart) return;
        SanPham sanPham = sanPhamHienTai;
        String size = selectedSize;
        String color = selectedColor;
        String uid = SupabaseStore.auth.getUid();
        int soLuong = soLuongHienTai;
        double gia = selectedUnitPrice;
        double giaNiemYet = selectedOriginalPrice;
        addingToCart = true;
        capNhatTrangThaiBienThe();
        SupabaseStore.addCartItem(sanPham.getId(), size, color, soLuong)
                .addOnCompleteListener(task -> {
                    addingToCart = false;
                    boolean cungTaiKhoan = uid != null && uid.equals(SupabaseStore.auth.getUid());
                    if (task.isSuccessful() && cungTaiKhoan) {
                        QuanLyGioHang.apDungThemVaoGio(sanPham, size, color, soLuong, gia, giaNiemYet);
                        SupabaseStore.changed();
                    }
                    if (isFinishing() || isDestroyed()) return;
                    if (!cungTaiKhoan || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)) return;
                    if (!task.isSuccessful()) {
                        capNhatGiaBienThe();
                        return;
                    }
                    Toast.makeText(this, getString(R.string.them_gio_hang_thanh_cong),
                            Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(this, GioHangActivity.class));
                });
    }

    @Override protected boolean requiresLogin(){return false;}

    @Override
    protected void onResume() {
        super.onResume();
        capNhatGiaBienThe();
    }

    @Override
    protected void onCloudChanged() {
        if (tvTenSanPham == null) return;
        SanPham previous = sanPhamHienTai;
        layDuLieuIntent();
        if (sanPhamHienTai == previous) {
            if (sanPhamHienTai != null) capNhatIconYeuThich();
            capNhatTrangThaiBienThe();
            return;
        }
        if (sanPhamHienTai != null) {
            if (!sanPhamHienTai.getKichCoChoPhep().contains(selectedSize)) selectedSize = "";
            if (!sanPhamHienTai.getMauSacChoPhep().contains(selectedColor)) selectedColor = "";
            hienThiThongTin();
        } else {
            selectedSize = "";
            selectedColor = "";
            SupabaseStore.message("Sản phẩm không còn bán.");
        }
        caiDatChonKichCo();
        caiDatChonMauSac();
        capNhatGiaBienThe();
    }


    private void taiDanhGiaSanPham() {
        if (sanPhamHienTai == null) {
            tvTongQuanDanhGia.setText("Không tìm thấy sản phẩm.");
            return;
        }

        SupabaseStore.db.collection("DanhGia")
                .whereEqualTo("productId", sanPhamHienTai.getId())
                .whereEqualTo("visible", true)
                .get()
                .addOnSuccessListener(this, reviews -> {
                    if (isFinishing() || isDestroyed()) return;
                    List<SupaDocument> danhSach = new ArrayList<>();
                    double tongSao = 0;
                    for (SupaDocument review : reviews) {
                        danhSach.add(review);
                        tongSao += SupabaseStore.num(review.getData(), "stars");
                    }

                    khungDanhSachDanhGia.removeAllViews();
                    if (danhSach.isEmpty()) {
                        tvTongQuanDanhGia.setText("Chưa có đánh giá cho sản phẩm này.");
                        return;
                    }

                    String tongQuan = String.format(Locale.getDefault(),
                            "★ %.1f/5  ·  %d đánh giá", tongSao / danhSach.size(), danhSach.size());
                    tvTongQuanDanhGia.setText(toMauSao(tongQuan));
                    int demoReviewIndex = 0;
                    for (SupaDocument review : danhSach) {
                        themTheDanhGia(review, demoReviewIndex++);
                    }
                })
                .addOnFailureListener(this, error -> {
                    if (isFinishing() || isDestroyed()) return;
                    tvTongQuanDanhGia.setText("Không thể tải đánh giá: " + error.getMessage());
                });
    }

    private void themTheDanhGia(SupaDocument review, int demoReviewIndex) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(12);
        card.setPadding(padding, padding, padding, padding);

        GradientDrawable background = new GradientDrawable();
        background.setColor(android.graphics.Color.WHITE);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), ContextCompat.getColor(this, R.color.mau_duong_vien));
        card.setBackground(background);

        String text = review.getString("text");
        String reviewText = text == null ? "" : text.trim();
        boolean isDemo = reviewText.regionMatches(true, 0, DEMO_REVIEW_PREFIX, 0, DEMO_REVIEW_PREFIX.length());
        if (isDemo) {
            reviewText = reviewText.substring(DEMO_REVIEW_PREFIX.length()).trim();
            reviewText = DEMO_REVIEW_COMMENTS[demoReviewIndex % DEMO_REVIEW_COMMENTS.length];
        }

        LinearLayout reviewHeader = new LinearLayout(this);
        reviewHeader.setOrientation(LinearLayout.HORIZONTAL);
        reviewHeader.setGravity(Gravity.CENTER_VERTICAL);

        TextView stars = new TextView(this);
        stars.setText(toMauSao((int) SupabaseStore.num(review.getData(), "stars") + " ★"));
        stars.setTextColor(Color.parseColor("#4B5563"));
        stars.setTextSize(15);
        stars.setTypeface(null, android.graphics.Typeface.BOLD);
        reviewHeader.addView(stars);

        if (isDemo) {
            TextView demoLabel = new TextView(this);
            demoLabel.setText("Demo");
            demoLabel.setTextColor(Color.parseColor("#4B5563"));
            demoLabel.setTextSize(11);
            demoLabel.setTypeface(null, android.graphics.Typeface.BOLD);
            demoLabel.setPadding(dp(7), dp(3), dp(7), dp(3));
            GradientDrawable demoBackground = new GradientDrawable();
            demoBackground.setColor(Color.parseColor("#F3F4F6"));
            demoBackground.setCornerRadius(dp(10));
            demoLabel.setBackground(demoBackground);
            LinearLayout.LayoutParams demoParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            demoParams.leftMargin = dp(8);
            reviewHeader.addView(demoLabel, demoParams);
        }
        card.addView(reviewHeader);

        TextView content = new TextView(this);
        content.setText(reviewText.isEmpty()
                ? "Không có nội dung đánh giá."
                : reviewText);
        content.setTextColor(ContextCompat.getColor(this, R.color.mau_chu_chinh));
        content.setTextSize(14);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        contentParams.topMargin = dp(6);
        card.addView(content, contentParams);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(10);
        khungDanhSachDanhGia.addView(card, cardParams);
    }

    private CharSequence toMauSao(String text) {
        SpannableString styledText = new SpannableString(text);
        int starIndex = text.indexOf('★');
        if (starIndex >= 0) {
            styledText.setSpan(new ForegroundColorSpan(REVIEW_STAR_COLOR), starIndex, starIndex + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return styledText;
    }

    private String moTaKhongHienThiNguonShopee(String description) {
        String[] lines = description.split("\\r\\n|\\n|\\r", -1);
        StringBuilder visibleDescription = new StringBuilder();
        boolean firstLine = true;
        for (String line : lines) {
            if (line.trim().toLowerCase(Locale.ROOT).startsWith("nguồn: https://shopee.vn/")) {
                continue;
            }
            if (!firstLine) {
                visibleDescription.append('\n');
            }
            visibleDescription.append(line);
            firstLine = false;
        }
        return visibleDescription.toString();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

}
