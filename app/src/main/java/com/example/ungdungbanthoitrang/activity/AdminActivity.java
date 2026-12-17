package com.example.ungdungbanthoitrang.activity;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.SwitchCompat;
import androidx.core.widget.TextViewCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaDocument;
import com.example.ungdungbanthoitrang.supabase.SupaDb;
import com.example.ungdungbanthoitrang.supabase.SupaSubscription;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.Arrays;
import java.util.Deque;
import java.util.Set;
import java.nio.charset.StandardCharsets;
import java.io.File;

public class AdminActivity extends DataActivity {

    private ImageButton btnMoCuaHangIcon;
    private ImageButton btnQuayLaiAdmin;
    private View btnDangXuatAdmin;
    private ImageView imgAvatarAdmin;
    private TextView tvAvatarAdminInitial;
    private View viewChamThongBao;
    private TextView tvTieuDeAdmin;
    private TextView tvPhuDeAdmin;
    private View layoutBrandAdmin;
    private View layoutTieuDeAdmin;

    private LinearLayout layoutTabsAdmin;
    private LinearLayout khungBoLocAdmin;
    private EditText edtTimKiemAdmin;
    private ImageButton btnChuyenDanhSachLuoi;
    private Button btnThemMoiAdmin;
    private LinearLayout khungDanhSachRowsAdmin;

    private SupaSubscription subscription;
    private SupaSubscription notificationSubscription;
    private SupaSubscription supportMessagesSubscription;
    private SupaSubscription supportAccountsSubscription;
    private final List<SupaDocument> supportMessages = new ArrayList<>();
    private final Map<String, Map<String, Object>> supportAccounts = new HashMap<>();
    private final Map<String, String> reviewProductNames = new HashMap<>();
    private final Map<String, String> reviewCustomerNames = new HashMap<>();
    private final Map<String, Boolean> reviewVisibilityOverrides = new HashMap<>();
    private final Set<String> reviewsModerating = new HashSet<>();
    private String reviewLookupError;
    private int reviewLookupRequestsRemaining;
    private int reviewLookupRequestId;
    private String supportMessagesError;
    private String supportAccountsError;
    private String section = "overview";
    private final Deque<String> sectionHistory = new ArrayDeque<>();
    private boolean restoringSectionHistory;
    private String queryText = "";
    private String sectionLoadError;
    private boolean sectionDataLoaded;
    private boolean isGridView = true; // Default to 2-column grid layout for Products
    private final List<SupaDocument> documents = new ArrayList<>();
    private String inventoryStatusFilter = "ALL";
    private LinearLayout inventorySummary;
    private LinearLayout inventoryList;
    private LinearLayout inventoryChart;
    private EditText inventoryStartDate;
    private EditText inventoryEndDate;
    private final Map<String, Map<String, Double>> inventoryDailyMovement = new HashMap<>();
    private boolean inventoryReportHasInbound;
    private boolean inventoryReportLoaded;
    private String inventoryReportError;
    private String orderStatusFilter = "Tất cả";
    private boolean overviewLoaded;
    private String overviewError;
    private String productCategoryFilter = "";
    private String productStockFilter = "Tất cả";
    private long overviewStart;
    private long overviewEnd;
    private int overviewRevenueRequestId;
    private int unreadAdminNotificationCount;
    private String overviewPeriodLabel = "7 ngày qua";
    private Double overviewPreviousRevenue;
    private Double overviewPreviousOrders;
    private TextView overviewRevenueValue;
    private TextView overviewOrderValue;
    private TextView overviewRevenueCompare;
    private TextView overviewOrderCompare;
    private final Map<String, Object> overviewRevenue = new HashMap<>();
    private LinearLayout overviewContainer;
    private static final int REQUEST_EXPORT_CSV = 7104;
    private static final int REQUEST_VOUCHER_EDITOR = 7105;
    private String latestReportCsv;

    private final String[] names = {
            "Tổng quan", "Sản phẩm", "Đơn hàng", "Báo cáo", "Quản trị"
    };

    private final String[] keys = {
            "overview", "SanPham", "DonHang", "BaoCaoDoanhThu", "More"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_UngDungBanThoiTrang_Admin);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        if (!SupabaseStore.admin) {
            Toast.makeText(this, "Bạn không có quyền quản trị.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        anhXaViews();
        caiDatSuKien();
        caiDatTabs();
        openSection(initialSection());
    }

    protected String initialSection() {
        return "overview";
    }

    private void anhXaViews() {
        btnMoCuaHangIcon = findViewById(R.id.btn_mo_cua_hang_icon);
        btnQuayLaiAdmin = findViewById(R.id.btn_quay_lai_admin);
        btnDangXuatAdmin = findViewById(R.id.btn_dang_xuat_admin);
        imgAvatarAdmin = findViewById(R.id.img_avatar_admin);
        tvAvatarAdminInitial = findViewById(R.id.tv_avatar_admin_initial);
        viewChamThongBao = findViewById(R.id.view_cham_thong_bao);
        tvTieuDeAdmin = findViewById(R.id.tv_tieu_de_admin);
        tvPhuDeAdmin = findViewById(R.id.tv_phu_de_admin);
        layoutBrandAdmin = findViewById(R.id.layout_brand_admin);
        layoutTieuDeAdmin = findViewById(R.id.layout_tieu_de_admin);

        layoutTabsAdmin = findViewById(R.id.layout_tabs_admin);
        khungBoLocAdmin = findViewById(R.id.khung_bo_loc_admin);
        edtTimKiemAdmin = findViewById(R.id.edt_tim_kiem_admin);
        btnChuyenDanhSachLuoi = findViewById(R.id.btn_chuyen_danh_sach_luoi);
        btnThemMoiAdmin = findViewById(R.id.btn_them_moi_admin);
        khungDanhSachRowsAdmin = findViewById(R.id.khung_danh_sach_rows_admin);
    }

    private void caiDatSuKien() {
        btnQuayLaiAdmin.setOnClickListener(v -> quayLaiMucTruoc());
        btnMoCuaHangIcon.setOnClickListener(v -> startActivity(new Intent(this, ThongBaoActivity.class)));
        renderAdminAvatar();
        btnDangXuatAdmin.setOnClickListener(v -> startActivity(new Intent(this, TaiKhoanCaNhanActivity.class)));

        btnChuyenDanhSachLuoi.setOnClickListener(v -> {
            isGridView = !isGridView;
            btnChuyenDanhSachLuoi.setImageResource(isGridView ? R.drawable.ic_danh_sach : R.drawable.ic_luoi);
            render();
        });

        edtTimKiemAdmin.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                queryText = s.toString().toLowerCase(Locale.ROOT);
                render();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!isFinishing() && !isDestroyed()) {
            updateAdminNotificationDot();
            subscribeAdminNotifications();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderAdminAvatar();
    }

    @Override
    protected void onStop() {
        if (notificationSubscription != null) {
            notificationSubscription.remove();
            notificationSubscription = null;
        }
        super.onStop();
    }

    private void renderAdminAvatar() {
        if (imgAvatarAdmin == null || tvAvatarAdminInitial == null) return;
        String adminName = QuanLyTaiKhoanTam.getHoTen();
        String normalizedAdminName = adminName == null ? "" : adminName.trim();
        tvAvatarAdminInitial.setText(normalizedAdminName.isEmpty() ? "A"
                : normalizedAdminName.substring(0, 1).toUpperCase(Locale.ROOT));
        String avatarUrl = QuanLyTaiKhoanTam.getAnhDaiDien();
        if (TextUtils.isEmpty(avatarUrl)) {
            imgAvatarAdmin.setVisibility(View.GONE);
            tvAvatarAdminInitial.setVisibility(View.VISIBLE);
            return;
        }
        tvAvatarAdminInitial.setVisibility(View.GONE);
        imgAvatarAdmin.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(avatarUrl)
                .circleCrop()
                .placeholder(R.drawable.ic_avatar_placeholder)
                .error(R.drawable.ic_avatar_placeholder)
                .into(imgAvatarAdmin);
    }

    private void subscribeAdminNotifications() {
        if (notificationSubscription != null || SupabaseStore.auth == null
                || TextUtils.isEmpty(SupabaseStore.auth.getUid())) return;
        notificationSubscription = SupabaseStore.db.collection("ThongBao")
                .whereEqualTo("userId", SupabaseStore.auth.getUid())
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        SupabaseStore.error(error);
                        return;
                    }
                    int unreadCount = 0;
                    if (snapshot != null) {
                        for (SupaDocument document : snapshot.getDocuments()) {
                            if (!SupabaseStore.bool(document.getData(), "read")) unreadCount++;
                        }
                    }
                    unreadAdminNotificationCount = unreadCount;
                    updateAdminNotificationDot();
                });
    }

    private void updateAdminNotificationDot() {
        if (viewChamThongBao != null) {
            viewChamThongBao.setVisibility(unreadAdminNotificationCount > 0 ? View.VISIBLE : View.GONE);
        }
    }

    private void caiDatTabs() {
        layoutTabsAdmin.removeAllViews();
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            boolean selected = key.equals(section)
                    || ("More".equals(key) && !Arrays.asList(keys).contains(section));
            LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setMinimumHeight(dp(56));
            tab.setBackground(navTabBackground(selected));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(58), 1f);
            params.setMargins(dp(2), 0, dp(2), 0);
            tab.setLayoutParams(params);

            ImageView icon = new ImageView(this);
            int[] iconIds = {R.drawable.ic_trang_chu, R.drawable.ic_danh_muc,
                    R.drawable.ic_gio_hang, R.drawable.ic_admin_chart, R.drawable.ic_luoi};
            icon.setImageResource(iconIds[i]);
            icon.setColorFilter(selected ? 0xFF4F46E5 : 0xFF64748B);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(22), dp(22));
            tab.addView(icon, iconParams);

            TextView label = new TextView(this);
            label.setText(names[i]);
            label.setTextSize(10);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            label.setTextColor(selected ? 0xFF4F46E5 : 0xFF64748B);
            label.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            tab.addView(label);
            tab.setOnClickListener(v -> openSection(key));
            layoutTabsAdmin.addView(tab);
        }
    }

    private void openSection(String key) {
        openSection(key, 0, 0);
    }

    private void openSection(String key, long reportStart, long reportEnd) {
        if (!restoringSectionHistory && !section.equals(key)) {
            if (isPrimarySection(key)) {
                sectionHistory.clear();
            } else {
                sectionHistory.push(section);
            }
        }
        section = key;
        if (!"DanhGia".equals(key)) {
            reviewLookupRequestId++;
            reviewLookupRequestsRemaining = 0;
            reviewLookupError = null;
            reviewProductNames.clear();
            reviewCustomerNames.clear();
            reviewVisibilityOverrides.clear();
        }
        caiDatTabs();

        if (subscription != null) subscription.remove();
        stopSupportSubscriptions();
        documents.clear();
        supportMessages.clear();
        supportAccounts.clear();
        supportMessagesError = null;
        supportAccountsError = null;
        sectionLoadError = null;
        sectionDataLoaded = false;
        queryText = "";
        if (edtTimKiemAdmin != null) edtTimKiemAdmin.setText("");
        inventoryStatusFilter = "ALL";
        inventorySummary = null;
        inventoryList = null;
        inventoryChart = null;
        inventoryStartDate = null;
        inventoryEndDate = null;
        inventoryDailyMovement.clear();
        inventoryReportError = null;
        inventoryReportHasInbound = false;
        inventoryReportLoaded = false;
        if (khungBoLocAdmin != null) khungBoLocAdmin.removeAllViews();
        khungDanhSachRowsAdmin.removeAllViews();

        updateAdminHeader();
        boolean usesSearch = section.equals("SanPham") || section.equals("inventory") || section.equals("DonHang");
        findViewById(R.id.khung_tim_kiem_va_action).setVisibility(usesSearch ? View.VISIBLE : View.GONE);
        if (section.equals("SanPham") || section.equals("inventory")) {
            btnChuyenDanhSachLuoi.setVisibility(View.VISIBLE);
            btnChuyenDanhSachLuoi.setImageResource(isGridView ? R.drawable.ic_danh_sach : R.drawable.ic_luoi);
        } else {
            btnChuyenDanhSachLuoi.setVisibility(View.GONE);
        }
        if (section.equals("BaoCaoDoanhThu")) {
            btnThemMoiAdmin.setVisibility(View.GONE);
            report(reportStart, reportEnd);
            return;
        }

        if (section.equals("overview")) {
            btnThemMoiAdmin.setVisibility(View.GONE);
            setupOverview();
            subscribeSection("DonHang");
            loadOverviewRevenue();
            return;
        }

        if (section.equals("More")) {
            btnThemMoiAdmin.setVisibility(View.GONE);
            renderMoreMenu();
            return;
        }

        if (section.equals("SanPham")) {
            btnThemMoiAdmin.setVisibility(View.VISIBLE);
            btnThemMoiAdmin.setText("+ Thêm mới");
            btnThemMoiAdmin.setOnClickListener(v -> product(null));
        } else if (section.equals("DanhMuc")) {
            btnThemMoiAdmin.setVisibility(View.VISIBLE);
            btnThemMoiAdmin.setText("+ Thêm danh mục");
            btnThemMoiAdmin.setOnClickListener(v -> category(null));
        } else if (section.equals("MaGiamGia")) {
            btnThemMoiAdmin.setVisibility(View.VISIBLE);
            btnThemMoiAdmin.setText("+ Thêm mã giảm giá");
            btnThemMoiAdmin.setOnClickListener(v -> voucher(null));
        } else if (section.equals("ThongBao")) {
            btnThemMoiAdmin.setVisibility(View.VISIBLE);
            btnThemMoiAdmin.setText("+ Gửi thông báo");
            btnThemMoiAdmin.setOnClickListener(v -> notification());
        } else {
            btnThemMoiAdmin.setVisibility(View.GONE);
        }

        if (section.equals("inventory")) {
            setupInventoryDashboard();
        }
        setupSectionFilters();

        if (section.equals("inventory")) {
            TextView loading = new TextView(this);
            loading.setText("Đang tải sản phẩm tồn kho...");
            loading.setTextColor(getColor(R.color.mau_chu_phu));
            loading.setPadding(16, 16, 16, 16);
            inventoryList.addView(loading);
        } else {
            TextView tvLoading = new TextView(this);
            tvLoading.setText("Đang tải dữ liệu từ máy chủ...");
            tvLoading.setTextColor(getColor(R.color.mau_chu_phu));
            tvLoading.setPadding(16, 16, 16, 16);
            khungDanhSachRowsAdmin.addView(tvLoading);
        }

        subscribeSection(section);
        if (section.equals("YeuCauHoTro")) subscribeSupportData();
        if (section.equals("DanhGia")) loadReviewLookups();
        if (section.equals("inventory")) {
            loadInventoryReportDefault();
        }
    }

    private void subscribeSupportData() {
        supportMessagesSubscription = SupabaseStore.db.collection("TinNhan")
                .addSnapshotListener((snapshot, error) -> {
                    if (!"YeuCauHoTro".equals(section) || isFinishing() || isDestroyed()) return;
                    if (error != null) {
                        supportMessagesError = "Không tải được tin nhắn mới nhất.";
                        render();
                        return;
                    }
                    supportMessagesError = null;
                    supportMessages.clear();
                    if (snapshot != null) supportMessages.addAll(snapshot.getDocuments());
                    render();
                });

        supportAccountsSubscription = SupabaseStore.db.collection("TaiKhoan")
                .addSnapshotListener((snapshot, error) -> {
                    if (!"YeuCauHoTro".equals(section) || isFinishing() || isDestroyed()) return;
                    if (error != null) {
                        supportAccountsError = "Không tải được hồ sơ khách hàng.";
                        render();
                        return;
                    }
                    supportAccountsError = null;
                    supportAccounts.clear();
                    if (snapshot != null) {
                        for (SupaDocument account : snapshot) {
                            supportAccounts.put(account.getId(), account.getData());
                        }
                    }
                    render();
                });
    }

    private void stopSupportSubscriptions() {
        if (supportMessagesSubscription != null) {
            supportMessagesSubscription.remove();
            supportMessagesSubscription = null;
        }
        if (supportAccountsSubscription != null) {
            supportAccountsSubscription.remove();
            supportAccountsSubscription = null;
        }
    }

    private void subscribeSection(String collection) {
        final String subscribedSection = section;
        subscription = SupabaseStore.db.collection(collection.equals("inventory") ? "SanPham" : collection)
                .addSnapshotListener((snapshot, e) -> {
                    if (!section.equals(subscribedSection) || isFinishing() || isDestroyed()) return;
                    if (e != null) {
                        documents.clear();
                        sectionLoadError = e.getLocalizedMessage();
                        sectionDataLoaded = true;
                        render();
                        SupabaseStore.error(e);
                        return;
                    }
                    sectionLoadError = null;
                    sectionDataLoaded = true;
                    documents.clear();
                    if (snapshot != null) {
                        documents.addAll(snapshot.getDocuments());
                    }
                    if ("DanhGia".equals(subscribedSection)) syncReviewVisibilityOverrides();
                    documents.sort((a, b) -> Double.compare(
                            SupabaseStore.num(b.getData(), "createdAt") + SupabaseStore.num(b.getData(), "updatedAt"),
                            SupabaseStore.num(a.getData(), "createdAt") + SupabaseStore.num(a.getData(), "updatedAt")
                    ));
                    render();
                });
    }

    private void loadReviewLookups() {
        final int requestId = ++reviewLookupRequestId;
        reviewLookupRequestsRemaining = 2;
        reviewLookupError = null;
        reviewProductNames.clear();
        reviewCustomerNames.clear();

        SupabaseStore.db.collection("SanPham").get().addOnCompleteListener(this, task -> {
            if (!isCurrentReviewLookupRequest(requestId)) return;
            if (task.isSuccessful() && task.getResult() != null) {
                for (SupaDocument product : task.getResult()) {
                    String name = SupabaseStore.str(product.getData(), "name");
                    if (!name.isEmpty()) reviewProductNames.put(product.getId(), name);
                }
            } else {
                reviewLookupError = "Không thể tải tên sản phẩm.";
                SupabaseStore.error(task.getException());
            }
            finishReviewLookupRequest(requestId);
        });

        SupabaseStore.db.collection("TaiKhoan").get().addOnCompleteListener(this, task -> {
            if (!isCurrentReviewLookupRequest(requestId)) return;
            if (task.isSuccessful() && task.getResult() != null) {
                for (SupaDocument account : task.getResult()) {
                    String name = firstNonEmpty(account.getData(), "name", "fullName", "displayName");
                    if (!name.isEmpty()) reviewCustomerNames.put(account.getId(), name);
                }
            } else {
                reviewLookupError = reviewLookupError == null
                        ? "Không thể tải tên khách hàng." : reviewLookupError + " Không thể tải tên khách hàng.";
                SupabaseStore.error(task.getException());
            }
            finishReviewLookupRequest(requestId);
        });
    }

    private boolean isCurrentReviewLookupRequest(int requestId) {
        return requestId == reviewLookupRequestId && "DanhGia".equals(section)
                && !isFinishing() && !isDestroyed();
    }

    private void finishReviewLookupRequest(int requestId) {
        if (!isCurrentReviewLookupRequest(requestId)) return;
        reviewLookupRequestsRemaining--;
        if (reviewLookupRequestsRemaining == 0) render();
    }

    private void syncReviewVisibilityOverrides() {
        List<String> synchronizedIds = new ArrayList<>();
        for (Map.Entry<String, Boolean> override : reviewVisibilityOverrides.entrySet()) {
            for (SupaDocument review : documents) {
                if (!review.getId().equals(override.getKey())) continue;
                Map<String, Object> data = review.getData();
                if (data != null && data.containsKey("visible")
                        && SupabaseStore.bool(data, "visible") == override.getValue()) {
                    synchronizedIds.add(override.getKey());
                }
                break;
            }
        }
        for (String id : synchronizedIds) reviewVisibilityOverrides.remove(id);
    }

    private void updateAdminHeader() {
        btnQuayLaiAdmin.setVisibility(isPrimarySection(section) ? View.GONE : View.VISIBLE);
        boolean isOverview = "overview".equals(section);
        layoutBrandAdmin.setVisibility(isOverview ? View.VISIBLE : View.GONE);
        layoutTieuDeAdmin.setVisibility(isOverview ? View.GONE : View.VISIBLE);
        String title;
        String subtitle;
        switch (section) {
            case "SanPham": title = "Sản phẩm"; subtitle = "Quản lý danh mục và tồn kho sản phẩm"; break;
            case "DonHang": title = "Đơn hàng"; subtitle = "Theo dõi và xử lý đơn hàng"; break;
            case "BaoCaoDoanhThu": title = "Báo cáo"; subtitle = "Doanh thu và tình hình kinh doanh"; break;
            case "More": title = "Quản trị"; subtitle = "Công cụ quản trị cửa hàng"; break;
            case "inventory": title = "Tồn kho"; subtitle = "Theo dõi số lượng và biến động kho"; break;
            default:
                title = "Tổng quan";
                subtitle = "Fashion Store · Quản trị cửa hàng";
                if (section.equals("DanhMuc")) title = "Danh mục";
                else if (section.equals("MaGiamGia")) title = "Mã giảm giá";
                else if (section.equals("TaiKhoan")) title = "Tài khoản";
                else if (section.equals("YeuCauHoTro")) title = "Hỗ trợ";
                else if (section.equals("DanhGia")) title = "Đánh giá";
                else if (section.equals("ThongBao")) title = "Thông báo";
                else if (section.equals("HoaDon")) title = "Hóa đơn";
                break;
        }
        tvTieuDeAdmin.setText(title);
        tvPhuDeAdmin.setText(subtitle);
    }

    private boolean isPrimarySection(String key) {
        return Arrays.asList(keys).contains(key);
    }

    private void quayLaiMucTruoc() {
        if (sectionHistory.isEmpty()) {
            if (!isPrimarySection(section)) finish();
            return;
        }
        String previousSection = sectionHistory.pop();
        restoringSectionHistory = true;
        try {
            openSection(previousSection);
        } finally {
            restoringSectionHistory = false;
        }
    }

    @Override
    public void onBackPressed() {
        if (!sectionHistory.isEmpty() || !isPrimarySection(section)) {
            quayLaiMucTruoc();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected boolean usesCustomerTheme() {
        return false;
    }

    private void setupSectionFilters() {
        if (section.equals("SanPham")) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            Spinner category = new Spinner(this);
            List<String> categoryNames = new ArrayList<>();
            categoryNames.add("Tất cả danh mục");
            categoryNames.addAll(SupabaseStore.categories.values());
            category.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, categoryNames));
            int selected = 0;
            if (!productCategoryFilter.isEmpty()) {
                selected = Math.max(0, new ArrayList<>(SupabaseStore.categories.keySet())
                        .indexOf(productCategoryFilter) + 1);
            }
            category.setSelection(selected);
            row.addView(category, new LinearLayout.LayoutParams(0, dp(48), 1f));

            Spinner stock = new Spinner(this);
            List<String> stockOptions = Arrays.asList("Tất cả tồn kho", "Còn hàng", "Sắp hết", "Hết hàng");
            stock.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, stockOptions));
            int stockSelection = stockOptions.indexOf(productStockFilter);
            stock.setSelection(Math.max(0, stockSelection));
            row.addView(stock, new LinearLayout.LayoutParams(0, dp(48), 1f));
            khungBoLocAdmin.addView(row);
            category.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                    productCategoryFilter = position == 0 ? "" : new ArrayList<>(SupabaseStore.categories.keySet()).get(position - 1);
                    render();
                }
                @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            });
            stock.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                    productStockFilter = position == 0 ? "Tất cả" : stockOptions.get(position);
                    render();
                }
                @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            });
        } else if (section.equals("DonHang")) {
            HorizontalScrollView scroll = new HorizontalScrollView(this);
            scroll.setHorizontalScrollBarEnabled(false);
            LinearLayout chips = new LinearLayout(this);
            chips.setOrientation(LinearLayout.HORIZONTAL);
            String[] statuses = {"Tất cả", "Chờ xác nhận", "Đang xử lý", "Đang giao", "Hoàn thành", "Đã hủy"};
            for (String status : statuses) {
                TextView chip = new TextView(this);
                chip.setText(status);
                chip.setTextSize(12);
                chip.setPadding(dp(13), dp(10), dp(13), dp(10));
                chip.setTextColor(status.equals(orderStatusFilter) ? 0xFF4F46E5 : 0xFF475569);
                chip.setBackground(roundBackground(status.equals(orderStatusFilter) ? 0xFFEEF2FF : 0xFFFFFFFF, 18));
                LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, dp(42));
                chipParams.setMargins(0, 0, dp(8), dp(8));
                chips.addView(chip, chipParams);
                chip.setOnClickListener(v -> {
                    orderStatusFilter = status;
                    khungBoLocAdmin.removeAllViews();
                    setupSectionFilters();
                    render();
                });
            }
            scroll.addView(chips);
            khungBoLocAdmin.addView(scroll);
        }
    }

    private void renderMoreMenu() {
        khungDanhSachRowsAdmin.removeAllViews();
        LinearLayout account = createAdminCard();
        account.setOrientation(LinearLayout.HORIZONTAL);
        account.setGravity(Gravity.CENTER_VERTICAL);
        account.setPadding(dp(14), dp(14), dp(14), dp(14));
        ImageView avatar = new ImageView(this);
        avatar.setImageResource(R.drawable.ic_avatar_placeholder);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        account.addView(avatar, avatarParams);
        LinearLayout accountText = new LinearLayout(this);
        accountText.setOrientation(LinearLayout.VERTICAL);
        accountText.setPadding(dp(12), 0, 0, 0);
        TextView name = adminText(QuanLyTaiKhoanTam.getHoTen().isEmpty()
                ? "Quản trị viên" : QuanLyTaiKhoanTam.getHoTen(), 16, 0xFF1E293B, true);
        TextView email = adminText(QuanLyTaiKhoanTam.getEmail() + " · Admin", 12, 0xFF64748B, false);
        accountText.addView(name);
        accountText.addView(email);
        account.addView(accountText, new LinearLayout.LayoutParams(0, -2, 1));
        khungDanhSachRowsAdmin.addView(account);

        String[][] menu = {
                {"Danh mục", "DanhMuc", "▦"},
                {"Tồn kho", "inventory", "▤"},
                {"Mã giảm giá", "MaGiamGia", "%"},
                {"Tài khoản", "TaiKhoan", "◉"},
                {"Hỗ trợ", "YeuCauHoTro", "✉"},
                {"Đánh giá", "DanhGia", "★"},
                {"Thông báo", "ThongBao", "♧"},
                {"Hóa đơn", "HoaDon", "▧"},
                {"Cấu hình giao diện", "THEME", "◐"}
        };
        TextView group = adminText("QUẢN LÝ CỬA HÀNG", 12, 0xFF64748B, true);
        group.setPadding(dp(4), dp(20), 0, dp(8));
        khungDanhSachRowsAdmin.addView(group);
        for (String[] item : menu) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(58));
            row.setPadding(dp(12), dp(8), dp(12), dp(8));
            row.setBackground(roundBackground(0xFFFFFFFF, 12));
            TextView icon = adminText(item[2], 20, 0xFF4F46E5, true);
            icon.setGravity(Gravity.CENTER);
            row.addView(icon, new LinearLayout.LayoutParams(dp(36), dp(40)));
            TextView title = adminText(item[0], 14, 0xFF1E293B, true);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1);
            titleParams.leftMargin = dp(8);
            row.addView(title, titleParams);
            TextView arrow = adminText("›", 24, 0xFF64748B, false);
            row.addView(arrow);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
            rowParams.bottomMargin = dp(8);
            khungDanhSachRowsAdmin.addView(row, rowParams);
            row.setOnClickListener(v -> {
                if ("BANNER".equals(item[1])) {
                    startActivity(new Intent(this, QuanLyBannerAdminActivity.class));
                } else if ("THEME".equals(item[1])) {
                    startActivity(new Intent(this, CauHinhGiaoDienActivity.class));
                } else {
                    openSection(item[1]);
                }
            });
        }

        Button logout = new Button(this);
        logout.setText("Đăng xuất");
        logout.setAllCaps(false);
        logout.setTextColor(0xFFDC2626);
        logout.setBackground(roundBackground(0xFFFFFFFF, 12));
        LinearLayout.LayoutParams logoutParams = new LinearLayout.LayoutParams(-1, dp(52));
        logoutParams.topMargin = dp(12);
        khungDanhSachRowsAdmin.addView(logout, logoutParams);
        logout.setOnClickListener(v -> dangXuatAdmin());
    }

    private void dangXuatAdmin() {
        SupabaseStore.signOut();
        Intent intent = new Intent(this, DangNhapActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private LinearLayout createAdminCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundBackground(0xFFFFFFFF, 12));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        return card;
    }

    private android.graphics.drawable.GradientDrawable navTabBackground(boolean selected) {
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor(selected ? 0xFFEEF2FF : 0x00FFFFFF);
        background.setCornerRadius(dp(14));
        return background;
    }

    private TextView adminText(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private android.graphics.drawable.GradientDrawable roundBackground(int color, int radiusDp) {
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radiusDp));
        background.setStroke(dp(1), 0xFFE2E8F0);
        return background;
    }

    private void setupOverview() {
        overviewLoaded = false;
        overviewError = null;
        overviewPreviousRevenue = null;
        overviewPreviousOrders = null;
        overviewRevenue.clear();
        if (overviewEnd != 0) {
            renderOverview();
            return;
        }
        TimeZone zone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        Calendar start = Calendar.getInstance(zone);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        start.add(Calendar.DAY_OF_MONTH, -6);
        overviewStart = start.getTimeInMillis();
        Calendar end = Calendar.getInstance(zone);
        end.set(Calendar.HOUR_OF_DAY, 0);
        end.set(Calendar.MINUTE, 0);
        end.set(Calendar.SECOND, 0);
        end.set(Calendar.MILLISECOND, 0);
        end.add(Calendar.DAY_OF_MONTH, 1);
        overviewEnd = end.getTimeInMillis();
        overviewPeriodLabel = "7 ngày qua";
        renderOverview();
    }

    private void chooseOverviewPeriod() {
        TimeZone zone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        Calendar currentStart = Calendar.getInstance(zone);
        currentStart.setTimeInMillis(overviewStart);
        DatePickerDialog startPicker = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar selectedStart = Calendar.getInstance(zone);
            selectedStart.set(year, month, dayOfMonth, 0, 0, 0);
            selectedStart.set(Calendar.MILLISECOND, 0);
            DatePickerDialog endPicker = new DatePickerDialog(this, (endView, endYear, endMonth, endDay) -> {
                Calendar selectedEnd = Calendar.getInstance(zone);
                selectedEnd.set(endYear, endMonth, endDay, 0, 0, 0);
                selectedEnd.set(Calendar.MILLISECOND, 0);
                selectedEnd.add(Calendar.DAY_OF_MONTH, 1);
                if (selectedEnd.getTimeInMillis() <= selectedStart.getTimeInMillis()) {
                    SupabaseStore.message("Ngày kết thúc phải bằng hoặc sau ngày bắt đầu.");
                    return;
                }
                overviewStart = selectedStart.getTimeInMillis();
                overviewEnd = selectedEnd.getTimeInMillis();
                SimpleDateFormat periodFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT);
                periodFormat.setTimeZone(zone);
                overviewPeriodLabel = periodFormat.format(selectedStart.getTime()) + " – "
                        + periodFormat.format(new Date(overviewEnd - 1));
                overviewLoaded = false;
                overviewError = null;
                renderOverview();
                loadOverviewRevenue();
            }, currentStart.get(Calendar.YEAR), currentStart.get(Calendar.MONTH), currentStart.get(Calendar.DAY_OF_MONTH));
            endPicker.getDatePicker().setMinDate(selectedStart.getTimeInMillis());
            endPicker.show();
        }, currentStart.get(Calendar.YEAR), currentStart.get(Calendar.MONTH), currentStart.get(Calendar.DAY_OF_MONTH));
        startPicker.show();
    }

    private void loadOverviewRevenue() {
        int requestId = ++overviewRevenueRequestId;
        long start = overviewStart;
        long end = overviewEnd;
        long duration = end - start;
        overviewLoaded = false;
        overviewError = null;
        overviewPreviousRevenue = null;
        overviewPreviousOrders = null;
        SupabaseStore.call("revenueReport", SupabaseStore.map("start", start, "end", end))
                .addOnCompleteListener(this, task -> {
                    if (requestId != overviewRevenueRequestId || !"overview".equals(section)
                            || isFinishing() || isDestroyed()) return;
                    if (!task.isSuccessful() || task.getResult() == null) {
                        overviewError = task.getException() == null
                                ? "Không thể tải báo cáo doanh thu." : task.getException().getLocalizedMessage();
                        overviewLoaded = true;
                        renderOverview();
                        return;
                    }
                    overviewRevenue.clear();
                    overviewRevenue.putAll(task.getResult());
                    overviewLoaded = true;
                    renderOverview();
                    long previousStart = start - duration;
                    SupabaseStore.call("revenueReport", SupabaseStore.map(
                            "start", previousStart, "end", start))
                            .addOnCompleteListener(this, previous -> {
                        if (requestId != overviewRevenueRequestId || !"overview".equals(section)
                                || isFinishing() || isDestroyed()) return;
                                if (previous.isSuccessful() && previous.getResult() != null) {
                                    overviewPreviousRevenue = SupabaseStore.num(previous.getResult(), "totalRevenue");
                                    overviewPreviousOrders = SupabaseStore.num(previous.getResult(), "orders");
                                    renderOverview();
                                }
                            });
                });
    }

    private void renderOverview() {
        if (!"overview".equals(section)) return;
        khungDanhSachRowsAdmin.removeAllViews();
        overviewContainer = khungDanhSachRowsAdmin;

        TextView overviewTitle = adminText("Tổng quan", 26, 0xFF0F172A, true);
        LinearLayout.LayoutParams overviewTitleParams =
                new LinearLayout.LayoutParams(-1, -2);
        overviewTitleParams.bottomMargin = dp(16);
        overviewContainer.addView(overviewTitle, overviewTitleParams);

        LinearLayout actionsCard = createAdminCard();
        actionsCard.setPadding(dp(16), dp(14), dp(16), dp(8));
        actionsCard.setBackground(roundBackground(0xFFFFFFFF, 16));
        overviewContainer.addView(actionsCard, new LinearLayout.LayoutParams(-1, -2));
        actionsCard.addView(adminText("Việc cần xử lý", 17, 0xFF111827, true));

        int pendingOrders = 0;
        for (SupaDocument order : documents) {
            if (isStatus(SupabaseStore.str(order.getData(), "status"),
                    "CHO_XAC_NHAN", "Chờ xác nhận")) {
                pendingOrders++;
            }
        }
        String pendingCount = sectionDataLoaded ? String.valueOf(pendingOrders) : "—";
        int pendingColor = sectionDataLoaded && pendingOrders > 0 ? 0xFFD97706 : 0xFF94A3B8;
        addOverviewAction(actionsCard, R.drawable.ic_gio_hang, "Đơn chờ xác nhận",
                pendingCount, pendingColor, () -> {
                    orderStatusFilter = "Chờ xác nhận";
                    openSection("DonHang");
                });
        View actionDivider = new View(this);
        actionDivider.setBackgroundColor(0xFFE2E8F0);
        actionsCard.addView(actionDivider, new LinearLayout.LayoutParams(-1, dp(1)));

        int lowStockProducts = 0;
        if (SupabaseStore.productsLoaded) {
            for (SanPham product : SupabaseStore.products) {
                if (product.getSoLuongTon() > 0
                        && product.getSoLuongTon() <= product.getNguongCanhBaoTon()) {
                    lowStockProducts++;
                }
            }
        }
        String lowStockCount = SupabaseStore.productsLoaded
                ? String.valueOf(lowStockProducts) : "—";
        int lowStockColor = SupabaseStore.productsLoaded && lowStockProducts > 0
                ? 0xFFD97706 : 0xFF94A3B8;
        addOverviewAction(actionsCard, R.drawable.ic_admin_low_stock, "Sắp hết hàng",
                lowStockCount, lowStockColor, () -> {
                    openSection("inventory");
                    inventoryStatusFilter = "LOW_STOCK";
                    renderInventory();
                });

        if (!SupabaseStore.productsLoaded && SupabaseStore.productsLoadError != null) {
            LinearLayout errorCard = createAdminCard();
            LinearLayout.LayoutParams errorParams = new LinearLayout.LayoutParams(-1, -2);
            errorParams.topMargin = dp(10);
            overviewContainer.addView(errorCard, errorParams);
            errorCard.addView(adminText("Không thể tải sản phẩm: "
                    + SupabaseStore.productsLoadError, 13, 0xFFDC2626, false));
            Button retryProducts = new Button(this);
            retryProducts.setText("Thử lại");
            retryProducts.setAllCaps(false);
            errorCard.addView(retryProducts);
            retryProducts.setOnClickListener(v -> SupaDb.refreshAll());
        }

        LinearLayout salesHeader = new LinearLayout(this);
        salesHeader.setOrientation(LinearLayout.HORIZONTAL);
        salesHeader.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams salesHeaderParams = new LinearLayout.LayoutParams(-1, -2);
        salesHeaderParams.topMargin = dp(18);
        salesHeaderParams.bottomMargin = dp(8);
        overviewContainer.addView(salesHeader, salesHeaderParams);
        TextView salesTitle = adminText("Kết quả bán hàng", 16, 0xFF111827, true);
        salesTitle.setSingleLine(true);
        salesTitle.setEllipsize(TextUtils.TruncateAt.END);
        salesHeader.addView(salesTitle, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout period = new LinearLayout(this);
        period.setOrientation(LinearLayout.HORIZONTAL);
        period.setGravity(Gravity.CENTER_VERTICAL);
        period.setPadding(dp(9), 0, dp(7), 0);
        period.setBackground(roundBackground(0xFFFFFFFF, 10));
        period.setClickable(true);
        period.setFocusable(true);
        period.setContentDescription("Chọn khoảng thời gian: " + overviewPeriodLabel);
        LinearLayout.LayoutParams periodParams = new LinearLayout.LayoutParams(-2, dp(40));
        periodParams.setMarginStart(dp(8));
        salesHeader.addView(period, periodParams);
        ImageView calendarIcon = new ImageView(this);
        calendarIcon.setImageResource(R.drawable.ic_admin_calendar);
        calendarIcon.setColorFilter(0xFF64748B);
        period.addView(calendarIcon, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView periodLabel = adminText(overviewPeriodLabel, 11, 0xFF334155, true);
        periodLabel.setSingleLine(true);
        periodLabel.setEllipsize(TextUtils.TruncateAt.END);
        periodLabel.setMaxWidth(dp(104));
        LinearLayout.LayoutParams periodLabelParams = new LinearLayout.LayoutParams(-2, -2);
        periodLabelParams.setMargins(dp(6), 0, dp(3), 0);
        period.addView(periodLabel, periodLabelParams);
        ImageView periodDropdown = new ImageView(this);
        periodDropdown.setImageResource(R.drawable.ic_admin_dropdown);
        periodDropdown.setColorFilter(0xFF64748B);
        period.addView(periodDropdown, new LinearLayout.LayoutParams(dp(18), dp(18)));
        period.setOnClickListener(v -> chooseOverviewPeriod());

        LinearLayout salesCards = new LinearLayout(this);
        salesCards.setOrientation(LinearLayout.HORIZONTAL);
        overviewContainer.addView(salesCards, new LinearLayout.LayoutParams(-1, -2));
        addOverviewSalesCard(salesCards, "Doanh thu",
                overviewLoaded && overviewError == null
                        ? formatDashboardMoney(SupabaseStore.num(overviewRevenue, "totalRevenue")) : "—",
                0xFF4F46E5, R.drawable.ic_admin_chart);
        addOverviewSalesCard(salesCards, "Đơn hàng",
                overviewLoaded && overviewError == null
                        ? String.valueOf((int) SupabaseStore.num(overviewRevenue, "orders")) : "—",
                0xFF2563EB, R.drawable.ic_gio_hang);
        updateOverviewComparison(overviewRevenueCompare,
                overviewLoaded && overviewError == null
                        ? SupabaseStore.num(overviewRevenue, "totalRevenue") : null,
                overviewPreviousRevenue);
        updateOverviewComparison(overviewOrderCompare,
                overviewLoaded && overviewError == null
                        ? SupabaseStore.num(overviewRevenue, "orders") : null,
                overviewPreviousOrders);

        LinearLayout chartCard = createAdminCard();
        chartCard.setPadding(dp(16), dp(14), dp(16), dp(10));
        chartCard.setBackground(roundBackground(0xFFFFFFFF, 16));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(12);
        overviewContainer.addView(chartCard, cardParams);
        LinearLayout chartHeader = new LinearLayout(this);
        chartHeader.setOrientation(LinearLayout.HORIZONTAL);
        chartHeader.setGravity(Gravity.CENTER_VERTICAL);
        chartCard.addView(chartHeader);
        chartHeader.addView(adminText("Xu hướng doanh thu", 16, 0xFF111827, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView seeReport = adminText("Xem báo cáo", 12, 0xFF4F46E5, true);
        seeReport.setGravity(Gravity.CENTER);
        seeReport.setMinHeight(dp(40));
        seeReport.setPadding(dp(6), 0, 0, 0);
        seeReport.setClickable(true);
        seeReport.setFocusable(true);
        chartHeader.addView(seeReport);
        seeReport.setOnClickListener(v -> openSection("BaoCaoDoanhThu", overviewStart, overviewEnd));
        if (overviewError != null) {
            chartCard.addView(adminText("Không thể tải doanh thu: " + overviewError, 13, 0xFFDC2626, false));
            Button retry = new Button(this);
            retry.setText("Thử lại");
            retry.setAllCaps(false);
            chartCard.addView(retry);
            retry.setOnClickListener(v -> loadOverviewRevenue());
        } else if (!overviewLoaded) {
            chartCard.addView(adminText("Đang tải doanh thu...", 13, 0xFF64748B, false));
        } else if (SupabaseStore.num(overviewRevenue, "totalRevenue") <= 0) {
            chartCard.addView(adminText("Chưa có doanh thu trong khoảng thời gian này",
                    14, 0xFF64748B, false));
        } else {
            Map<String, Object> days = mapValue(overviewRevenue.get("days"));
            List<String> dates = new ArrayList<>();
            List<Double> values = new ArrayList<>();
            SimpleDateFormat api = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            SimpleDateFormat label = new SimpleDateFormat("dd/MM", Locale.ROOT);
            TimeZone zone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
            api.setTimeZone(zone);
            label.setTimeZone(zone);
            Calendar day = Calendar.getInstance(zone);
            day.setTimeInMillis(overviewStart);
            while (day.getTimeInMillis() < overviewEnd) {
                dates.add(label.format(day.getTime()));
                Object amount = days.get(api.format(day.getTime()));
                values.add(amount instanceof Number ? ((Number) amount).doubleValue() : 0d);
                day.add(Calendar.DAY_OF_MONTH, 1);
            }
            RevenueLineChart chart = new RevenueLineChart(this, dates, values);
            chartCard.addView(chart, new LinearLayout.LayoutParams(-1, dp(160)));
        }

        LinearLayout recentCard = createAdminCard();
        LinearLayout.LayoutParams recentParams = new LinearLayout.LayoutParams(-1, -2);
        recentParams.topMargin = dp(14);
        overviewContainer.addView(recentCard, recentParams);
        LinearLayout recentHeader = new LinearLayout(this);
        recentHeader.setGravity(Gravity.CENTER_VERTICAL);
        recentCard.addView(recentHeader);
        recentHeader.addView(adminText("Đơn hàng gần đây", 18, 0xFF111827, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView seeAll = adminText("Xem tất cả", 13, 0xFF4F46E5, true);
        seeAll.setPadding(dp(8), dp(8), 0, dp(8));
        seeAll.setMinHeight(dp(44));
        seeAll.setClickable(true);
        seeAll.setFocusable(true);
        recentHeader.addView(seeAll);
        seeAll.setOnClickListener(v -> openSection("DonHang"));
        if (sectionLoadError != null) {
            recentCard.addView(adminText("Không thể tải đơn hàng: " + sectionLoadError, 13, 0xFFDC2626, false));
            Button retryOrders = new Button(this);
            retryOrders.setText("Thử lại");
            retryOrders.setAllCaps(false);
            recentCard.addView(retryOrders);
            retryOrders.setOnClickListener(v -> openSection("overview"));
        } else if (!sectionDataLoaded) {
            recentCard.addView(adminText("Đang tải đơn hàng...", 13, 0xFF64748B, false));
        } else if (documents.isEmpty()) {
            recentCard.addView(adminText("Chưa có đơn hàng.", 13, 0xFF64748B, false));
        } else {
            List<SupaDocument> recent = new ArrayList<>(documents);
            recent.sort((left, right) -> Double.compare(
                    SupabaseStore.num(right.getData(), "createdAt"),
                    SupabaseStore.num(left.getData(), "createdAt")));
            for (int i = 0; i < Math.min(5, recent.size()); i++) {
                addRecentOrder(recentCard, recent.get(i));
            }
        }
    }

    private void addOverviewKpi(LinearLayout parent, String label, String value, String hint,
                                int accent, boolean revenue) {
        LinearLayout card = createAdminCard();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1f);
        params.setMargins(dp(4), 0, dp(4), 0);
        parent.addView(card, params);
        card.setMinimumHeight(dp(108));
        card.setPadding(dp(12), dp(12), dp(12), dp(10));
        card.addView(adminText(label, 12, 0xFF64748B, true));
        TextView amount = adminText(value, revenue ? 24 : 27, 0xFF111827, true);
        amount.setSingleLine(true);
        amount.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                amount, 17, revenue ? 26 : 28, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(-1, -2);
        valueParams.topMargin = dp(6);
        card.addView(amount, valueParams);
        TextView comparison = adminText(hint, 11, accent, false);
        LinearLayout.LayoutParams compareParams = new LinearLayout.LayoutParams(-1, -2);
        compareParams.topMargin = dp(3);
        card.addView(comparison, compareParams);
        comparison.setVisibility(TextUtils.isEmpty(hint) ? View.GONE : View.VISIBLE);
        if ("Doanh thu".equals(label)) {
            overviewRevenueValue = amount;
            overviewRevenueCompare = comparison;
        } else if ("Đơn hàng".equals(label)) {
            overviewOrderValue = amount;
            overviewOrderCompare = comparison;
        }
    }

    private void addOverviewSalesCard(LinearLayout parent, String label, String value,
                                      int accent, int iconResource) {
        LinearLayout card = createAdminCard();
        card.setBackground(roundBackground(0xFFFFFFFF, 16));
        card.setPadding(dp(12), dp(12), dp(12), dp(10));
        card.setMinimumHeight(dp(112));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(0, -2, 1f);
        cardParams.setMargins(dp(4), 0, dp(4), 0);
        parent.addView(card, cardParams);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(heading);
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconResource);
        icon.setColorFilter(accent);
        GradientDrawable iconBackground = new GradientDrawable();
        iconBackground.setColor((accent & 0x00FFFFFF) | 0x1A000000);
        iconBackground.setCornerRadius(dp(10));
        icon.setBackground(iconBackground);
        icon.setPadding(dp(7), dp(7), dp(7), dp(7));
        heading.addView(icon, new LinearLayout.LayoutParams(dp(32), dp(32)));
        TextView title = adminText(label, 12, 0xFF64748B, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -2, 1);
        titleParams.setMarginStart(dp(8));
        heading.addView(title, titleParams);

        TextView amount = adminText(value, 22, 0xFF111827, true);
        amount.setSingleLine(true);
        amount.setEllipsize(TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                amount, 14, 23, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams amountParams = new LinearLayout.LayoutParams(-1, -2);
        amountParams.topMargin = dp(8);
        card.addView(amount, amountParams);
        TextView comparison = adminText("", 10, accent, false);
        LinearLayout.LayoutParams comparisonParams = new LinearLayout.LayoutParams(-1, -2);
        comparisonParams.topMargin = dp(2);
        card.addView(comparison, comparisonParams);
        comparison.setVisibility(View.GONE);

        if ("Doanh thu".equals(label)) {
            overviewRevenueValue = amount;
            overviewRevenueCompare = comparison;
        } else if ("Đơn hàng".equals(label)) {
            overviewOrderValue = amount;
            overviewOrderCompare = comparison;
        }
    }

    private void updateOverviewComparison(TextView view, Double current, Double previous) {
        if (view == null || current == null || previous == null || previous <= 0) {
            if (view != null) view.setVisibility(View.GONE);
            return;
        }
        double percent = (current - previous) * 100d / previous;
        view.setText(String.format(Locale.forLanguageTag("vi-VN"), "%s %.1f%% so với kỳ trước",
                percent >= 0 ? "↑" : "↓", Math.abs(percent)));
        view.setTextColor(percent >= 0 ? 0xFF16A34A : 0xFFDC2626);
        view.setVisibility(View.VISIBLE);
    }

    private void addOverviewAction(LinearLayout parent, int iconResource, String label,
                                   String count, int color, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(58));
        row.setPadding(dp(2), dp(6), dp(2), dp(6));
        row.setFocusable(true);
        row.setClickable(true);
        android.util.TypedValue selectableBackground = new android.util.TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground,
                selectableBackground, true)) {
            row.setBackgroundResource(selectableBackground.resourceId);
        }

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconResource);
        icon.setColorFilter(color);
        GradientDrawable iconBackground = new GradientDrawable();
        iconBackground.setColor((color & 0x00FFFFFF) | 0x1A000000);
        iconBackground.setCornerRadius(dp(10));
        icon.setBackground(iconBackground);
        icon.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(36), dp(36));
        iconParams.setMarginEnd(dp(12));
        row.addView(icon, iconParams);

        TextView title = adminText(label, 14, color, true);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView countView = adminText(count, 13, color, true);
        countView.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable countBackground = new GradientDrawable();
        countBackground.setColor((color & 0x00FFFFFF) | 0x14_000000);
        countBackground.setCornerRadius(dp(14));
        countView.setBackground(countBackground);
        row.addView(countView);
        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_mui_ten_phai);
        chevron.setColorFilter(color);
        LinearLayout.LayoutParams chevronParams = new LinearLayout.LayoutParams(dp(18), dp(18));
        chevronParams.setMarginStart(dp(8));
        row.addView(chevron, chevronParams);
        parent.addView(row);
        row.setOnClickListener(v -> action.run());
    }

    private void addRecentOrder(LinearLayout parent, SupaDocument document) {
        Map<String, Object> data = document.getData();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        TextView code = adminText(document.getId(), 14, 0xFF111827, true);
        code.setMaxLines(1);
        code.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(code);
        TextView customer = adminText(SupabaseStore.str(data, "recipient"), 12, 0xFF64748B, false);
        customer.setMaxLines(1);
        customer.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(customer);
        LinearLayout lower = new LinearLayout(this);
        lower.setGravity(Gravity.CENTER_VERTICAL);
        TextView total = adminText(formatAdminMoney(SupabaseStore.num(data, "total")), 13, 0xFF111827, true);
        total.setSingleLine(true);
        total.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                total, 11, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        lower.addView(total, new LinearLayout.LayoutParams(0, -2, 1));
        String status = displayOrderStatus(SupabaseStore.str(data, "status"));
        lower.addView(statusBadge(status, statusColor(status)));
        row.addView(lower);
        parent.addView(row);
        View divider = new View(this);
        divider.setBackgroundColor(0xFFE2E8F0);
        parent.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
        row.setOnClickListener(v -> startActivity(new Intent(this, ChiTietDonHangAdminActivity.class)
                .putExtra("MA_DON_HANG", document.getId())));
    }

    private TextView statusBadge(String label, int color) {
        TextView badge = adminText(label, 11, color, true);
        badge.setPadding(dp(8), dp(4), dp(8), dp(4));
        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
        background.setColor((color & 0x00FFFFFF) | 0x1A000000);
        background.setCornerRadius(dp(14));
        badge.setBackground(background);
        return badge;
    }

    private int statusColor(String status) {
        if (status.contains("hủy") || status.contains("Hủy")) return 0xFFDC2626;
        if (status.contains("giao") || status.contains("Giao")) return 0xFF2563EB;
        if (status.contains("Hoàn thành") || status.contains("Đã giao")) return 0xFF16A34A;
        return 0xFFD97706;
    }

    private boolean isStatus(String status, String code, String label) {
        return code.equalsIgnoreCase(status) || label.equalsIgnoreCase(status);
    }

    private String displayOrderStatus(String status) {
        switch (status) {
            case "CHO_XAC_NHAN": return "Chờ xác nhận";
            case "DANG_XU_LY": return "Đang xử lý";
            case "DANG_GIAO": return "Đang giao";
            case "DA_GIAO": return "Hoàn thành";
            case "DA_HUY": return "Đã hủy";
            default: return status;
        }
    }

    private Map<String, Object> mapValue(Object value) {
        if (!(value instanceof Map)) return new HashMap<>();
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return result;
    }

    private final class RevenueLineChart extends View {
        private final List<String> dates;
        private final List<Double> values;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int lineColor = 0xFF4F46E5;
        private int selectedIndex = -1;

        RevenueLineChart(android.content.Context context, List<String> dates, List<Double> values) {
            super(context);
            this.dates = dates;
            this.values = values;
            setContentDescription("Biểu đồ đường doanh thu theo ngày, đơn vị Việt Nam đồng");
            setOnTouchListener((view, event) -> {
                if (event.getAction() == android.view.MotionEvent.ACTION_UP && !values.isEmpty()) {
                    float left = dp(76);
                    float right = getWidth() - dp(8);
                    selectedIndex = Math.round((event.getX() - left)
                            / Math.max(1f, right - left) * (values.size() - 1));
                    selectedIndex = Math.max(0, Math.min(values.size() - 1, selectedIndex));
                    invalidate();
                }
                return true;
            });
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (values.isEmpty()) return;
            float left = dp(76), right = getWidth() - dp(8);
            float top = dp(22), bottom = getHeight() - dp(42);
            double maximum = 0;
            for (double value : values) maximum = Math.max(maximum, value);
            double scaleMax = maximum > 0 ? maximum * 1.15 : 1;
            paint.setStrokeWidth(dp(1));
            paint.setColor(0xFFE2E8F0);
            for (int i = 0; i <= 4; i++) {
                float y = top + (bottom - top) * i / 4f;
                canvas.drawLine(left, y, right, y, paint);
                paint.setTextSize(sp(10));
                paint.setTypeface(android.graphics.Typeface.create(
                        android.graphics.Typeface.DEFAULT, android.graphics.Typeface.NORMAL));
                paint.setTextAlign(Paint.Align.RIGHT);
                paint.setColor(0xFF475569);
                canvas.drawText(formatShortMoney(scaleMax * (4 - i) / 4),
                        left - dp(8), y + dp(4), paint);
                paint.setColor(0xFFE2E8F0);
            }
            paint.setTextAlign(Paint.Align.LEFT);
            Path line = new Path();
            Path fill = new Path();
            float step = values.size() == 1 ? 0 : (right - left) / (values.size() - 1);
            for (int i = 0; i < values.size(); i++) {
                float x = left + step * i;
                float y = bottom - (float) (values.get(i) / scaleMax) * (bottom - top);
                if (i == 0) {
                    line.moveTo(x, y);
                    fill.moveTo(x, bottom);
                    fill.lineTo(x, y);
                } else {
                    line.lineTo(x, y);
                    fill.lineTo(x, y);
                }
            }
            fill.lineTo(left + step * (values.size() - 1), bottom);
            fill.close();
            paint.setColor(0x224F46E5);
            canvas.drawPath(fill, paint);
            paint.setColor(lineColor);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            canvas.drawPath(line, paint);
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < values.size(); i++) {
                float x = left + step * i;
                float y = bottom - (float) (values.get(i) / scaleMax) * (bottom - top);
                paint.setColor(lineColor);
                canvas.drawCircle(x, y, dp(3), paint);
                if (values.size() <= 7 || i % Math.max(1, values.size() / 6) == 0 || i == values.size() - 1) {
                    paint.setTextSize(sp(10));
                    paint.setTypeface(android.graphics.Typeface.create(
                            android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD));
                    paint.setTextAlign(Paint.Align.CENTER);
                    paint.setColor(0xFF475569);
                    float labelX = Math.max(dp(18), Math.min(getWidth() - dp(18), x));
                    canvas.drawText(dates.get(i), labelX, getHeight() - dp(9), paint);
                }
            }
            paint.setTextAlign(Paint.Align.LEFT);
            if (selectedIndex >= 0 && selectedIndex < values.size()) {
                drawTooltip(canvas, selectedIndex, left, right, top, bottom, scaleMax);
            }
        }

        private void drawTooltip(Canvas canvas, int index, float left, float right,
                                 float top, float bottom, double scaleMax) {
            float step = values.size() == 1 ? 0 : (right - left) / (values.size() - 1);
            float pointX = left + step * index;
            float pointY = bottom - (float) (values.get(index) / scaleMax) * (bottom - top);
            String amount = SanPham.formatGia(values.get(index));
            paint.setTextSize(sp(11));
            paint.setTypeface(android.graphics.Typeface.create(
                    android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD));
            float tooltipWidth = Math.max(paint.measureText(dates.get(index)),
                    paint.measureText(amount)) + dp(20);
            float tooltipHeight = dp(42);
            float tooltipLeft = Math.max(dp(4), Math.min(getWidth() - tooltipWidth - dp(4),
                    pointX - tooltipWidth / 2f));
            float tooltipTop = pointY - tooltipHeight - dp(10);
            if (tooltipTop < dp(2)) tooltipTop = pointY + dp(12);
            tooltipTop = Math.min(tooltipTop, getHeight() - dp(50));
            paint.setColor(lineColor);
            canvas.drawRoundRect(tooltipLeft, tooltipTop, tooltipLeft + tooltipWidth,
                    tooltipTop + tooltipHeight, dp(8), dp(8), paint);
            paint.setColor(0xFFFFFFFF);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(dates.get(index), tooltipLeft + tooltipWidth / 2f,
                    tooltipTop + dp(15), paint);
            paint.setTextSize(sp(10));
            canvas.drawText(amount, tooltipLeft + tooltipWidth / 2f,
                    tooltipTop + dp(31), paint);
            paint.setTextAlign(Paint.Align.LEFT);

            paint.setColor(0xFFFFFFFF);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            canvas.drawCircle(pointX, pointY, dp(5), paint);
            paint.setColor(lineColor);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(pointX, pointY, dp(3), paint);
        }

        private float sp(float size) {
            return size * getResources().getDisplayMetrics().scaledDensity;
        }

        private String formatShortMoney(double amount) {
            Locale vietnamese = Locale.forLanguageTag("vi-VN");
            if (amount >= 1_000_000_000) return String.format(vietnamese, "%.1f tỷ ₫", amount / 1_000_000_000);
            if (amount >= 1_000_000) return String.format(vietnamese, "%.1f tr ₫", amount / 1_000_000);
            if (amount >= 1_000) return String.format(vietnamese, "%.0fK ₫", amount / 1_000);
            return String.format(vietnamese, "%.0f ₫", amount);
        }
    }

    private void setupInventoryDashboard() {
        inventorySummary = new LinearLayout(this);
        inventorySummary.setOrientation(LinearLayout.VERTICAL);
        inventoryList = new LinearLayout(this);
        inventoryList.setOrientation(LinearLayout.VERTICAL);
        inventoryChart = new LinearLayout(this);
        inventoryChart.setOrientation(LinearLayout.VERTICAL);

        khungDanhSachRowsAdmin.addView(inventorySummary);
        khungDanhSachRowsAdmin.addView(inventoryList);
        khungDanhSachRowsAdmin.addView(inventoryChart);

        LinearLayout chartControls = new LinearLayout(this);
        chartControls.setOrientation(LinearLayout.VERTICAL);
        TextView chartTitle = new TextView(this);
        chartTitle.setText("Biến động kho theo ngày");
        chartTitle.setTextSize(18);
        chartTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        chartTitle.setPadding(0, dp(22), 0, dp(8));
        inventoryChart.addView(chartTitle);

        TimeZone zone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT);
        dateFormat.setTimeZone(zone);
        Calendar firstDay = Calendar.getInstance(zone);
        firstDay.set(Calendar.HOUR_OF_DAY, 0);
        firstDay.set(Calendar.MINUTE, 0);
        firstDay.set(Calendar.SECOND, 0);
        firstDay.set(Calendar.MILLISECOND, 0);
        firstDay.add(Calendar.DAY_OF_MONTH, -6);
        inventoryStartDate = taoInput(chartControls, "Từ ngày (dd/MM/yyyy)", dateFormat.format(firstDay.getTime()));
        inventoryEndDate = taoInput(chartControls, "Đến ngày (dd/MM/yyyy)", dateFormat.format(new Date()));
        Button applyDates = new Button(this);
        applyDates.setText("Xem biến động kho");
        applyDates.setOnClickListener(v -> loadInventoryReport());
        chartControls.addView(applyDates);
        inventoryChart.addView(chartControls);

        LinearLayout legend = new LinearLayout(this);
        legend.setOrientation(LinearLayout.HORIZONTAL);
        legend.setPadding(0, dp(8), 0, dp(4));
        addInventoryLegend(legend, "Nhập kho", 0xFF2E7D32);
        addInventoryLegend(legend, "Xuất kho", 0xFFC62828);
        addInventoryLegend(legend, "Hoàn kho", 0xFF1565C0);
        inventoryChart.addView(legend);

        inventoryChartPlot = new LinearLayout(this);
        inventoryChartPlot.setOrientation(LinearLayout.VERTICAL);
        inventoryChart.addView(inventoryChartPlot);
        renderInventoryChart();
    }

    private LinearLayout inventoryChartPlot;

    private void addInventoryLegend(LinearLayout legend, String title, int color) {
        TextView item = new TextView(this);
        item.setText("■ " + title);
        item.setTextColor(color);
        item.setTextSize(11);
        item.setPadding(0, 0, dp(8), 0);
        legend.addView(item);
    }

    private void renderInventory() {
        inventorySummary.removeAllViews();
        inventoryList.removeAllViews();

        if (sectionLoadError != null) {
            TextView error = new TextView(this);
            error.setText("Không thể tải dữ liệu tồn kho: " + sectionLoadError);
            error.setPadding(dp(12), dp(12), dp(12), dp(8));
            error.setTextColor(getColor(R.color.mau_do));
            inventoryList.addView(error);
            Button retry = new Button(this);
            retry.setText("Thử tải lại");
            retry.setOnClickListener(v -> openSection("inventory"));
            inventoryList.addView(retry);
            renderInventoryChart();
            return;
        }

        int inStock = 0;
        int lowStock = 0;
        int outOfStock = 0;
        for (SupaDocument document : documents) {
            Map<String, Object> data = document.getData();
            double stock = SupabaseStore.num(data, "stock");
            double threshold = SupabaseStore.num(data, "lowStockThreshold");
            if (stock <= 0) outOfStock++;
            else if (stock <= threshold) lowStock++;
            else inStock++;
        }

        LinearLayout cards1 = new LinearLayout(this);
        cards1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout cards2 = new LinearLayout(this);
        cards2.setOrientation(LinearLayout.HORIZONTAL);
        inventorySummary.addView(cards1);
        inventorySummary.addView(cards2);
        addInventoryStatusCard(cards1, "Tất cả", documents.size(), "ALL", 0xFF4F46E5);
        addInventoryStatusCard(cards1, "Còn hàng", inStock, "IN_STOCK", 0xFF16A34A);
        addInventoryStatusCard(cards2, "Sắp hết", lowStock, "LOW_STOCK", 0xFFD97706);
        addInventoryStatusCard(cards2, "Hết hàng", outOfStock, "OUT_OF_STOCK", 0xFFDC2626);

        if (documents.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Chưa có sản phẩm tồn kho.");
            empty.setPadding(dp(12), dp(12), dp(12), dp(12));
            empty.setTextColor(getColor(R.color.mau_chu_phu));
            inventoryList.addView(empty);
            renderInventoryChart();
            return;
        }

        List<SupaDocument> filtered = new ArrayList<>();
        for (SupaDocument document : documents) {
            Map<String, Object> data = document.getData();
            String name = SupabaseStore.str(data, "name");
            String sku = firstNonEmpty(data, "sku", "code", "skuCode");
            if (!(document.getId() + " " + name + " " + sku).toLowerCase(Locale.ROOT).contains(queryText)) continue;

            double stock = SupabaseStore.num(data, "stock");
            double threshold = SupabaseStore.num(data, "lowStockThreshold");
            String status = stock <= 0 ? "OUT_OF_STOCK"
                    : stock <= threshold ? "LOW_STOCK" : "IN_STOCK";
            if (!"ALL".equals(inventoryStatusFilter) && !inventoryStatusFilter.equals(status)) continue;
            filtered.add(document);
        }

        if (filtered.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Không có sản phẩm phù hợp với tìm kiếm hoặc bộ lọc.");
            empty.setPadding(dp(12), dp(12), dp(12), dp(12));
            empty.setTextColor(getColor(R.color.mau_chu_phu));
            inventoryList.addView(empty);
        } else if (isGridView) {
            for (int i = 0; i < filtered.size(); i += 2) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                inventoryList.addView(row);
                addInventoryProductCard(row, filtered.get(i));
                if (i + 1 < filtered.size()) {
                    addInventoryProductCard(row, filtered.get(i + 1));
                } else {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
                }
            }
        } else {
            for (SupaDocument document : filtered) {
                View row = createAdminProductRow(document);
                row.setOnClickListener(v -> showInventoryProductActions(document));
                inventoryList.addView(row);
            }
        }
        renderInventoryChart();
    }

    private void addInventoryStatusCard(LinearLayout parent, String title, int count,
                                        String status, int color) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(android.view.Gravity.CENTER);
        card.setPadding(dp(4), dp(10), dp(4), dp(10));
        card.setBackgroundResource(inventoryStatusFilter.equals(status)
                ? R.drawable.bg_chip_chon : R.drawable.bg_the_trang);

        TextView value = new TextView(this);
        value.setText(String.valueOf(count));
        value.setTextSize(20);
        value.setTypeface(null, android.graphics.Typeface.BOLD);
        value.setTextColor(inventoryStatusFilter.equals(status) ? getColor(R.color.white) : color);
        card.addView(value);
        TextView label = new TextView(this);
        label.setText(title);
        label.setTextSize(11);
        label.setTextColor(inventoryStatusFilter.equals(status)
                ? getColor(R.color.white) : getColor(R.color.mau_chu_chinh));
        card.addView(label);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(72), 1);
        params.setMargins(dp(2), 0, dp(2), dp(8));
        parent.addView(card, params);
        card.setOnClickListener(v -> {
            inventoryStatusFilter = status;
            renderInventory();
        });
    }

    private void addInventoryProductCard(LinearLayout row, SupaDocument document) {
        View card = taoTheSanPhamGrid(document);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        row.addView(card, params);
    }

    private String inventoryStockLabel(Map<String, Object> data) {
        int stock = (int) SupabaseStore.num(data, "stock");
        int threshold = (int) SupabaseStore.num(data, "lowStockThreshold");
        String status = stock <= 0 ? "Hết hàng"
                : stock <= threshold ? "Sắp hết" : "Còn hàng";
        return "Tổng tồn: " + stock + " · " + status;
    }

    private int inventoryStockColor(Map<String, Object> data) {
        double stock = SupabaseStore.num(data, "stock");
        double threshold = SupabaseStore.num(data, "lowStockThreshold");
        return stock <= 0 ? 0xFFDC2626 : stock <= threshold ? 0xFFD97706 : 0xFF16A34A;
    }

    private void loadInventoryReportDefault() {
        loadInventoryReport();
    }

    private void loadInventoryReport() {
        if (inventoryStartDate == null || inventoryEndDate == null) return;
        TimeZone zone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT);
        format.setTimeZone(zone);
        format.setLenient(false);
        try {
            Date startDate = format.parse(inventoryStartDate.getText().toString().trim());
            Date endDate = format.parse(inventoryEndDate.getText().toString().trim());
            if (startDate == null || endDate == null || endDate.before(startDate)) {
                SupabaseStore.message("Ngày kết thúc phải bằng hoặc sau ngày bắt đầu.");
                return;
            }

            Calendar endExclusive = Calendar.getInstance(zone);
            endExclusive.setTime(endDate);
            endExclusive.add(Calendar.DAY_OF_MONTH, 1);
            inventoryReportError = null;
            inventoryReportLoaded = false;
            inventoryChartPlot.removeAllViews();
            TextView loading = new TextView(this);
            loading.setText("Đang tải lịch sử kho...");
            inventoryChartPlot.addView(loading);

            SupabaseStore.call("inventoryReport", SupabaseStore.map(
                    "start", startDate.getTime(), "end", endExclusive.getTimeInMillis()))
                    .addOnCompleteListener(this, task -> {
                        if (!section.equals("inventory") || isFinishing() || isDestroyed()) return;
                        if (!task.isSuccessful()) {
                            inventoryReportLoaded = true;
                            inventoryReportError = task.getException() == null
                                    ? "Không thể tải lịch sử kho."
                                    : task.getException().getLocalizedMessage();
                            renderInventoryChart();
                            return;
                        }
                        Map<String, Object> result = task.getResult();
                        inventoryReportLoaded = true;
                        inventoryReportHasInbound = Boolean.TRUE.equals(result.get("hasInbound"));
                        inventoryDailyMovement.clear();
                        Object rawDays = result.get("days");
                        if (rawDays instanceof Map) {
                            for (Map.Entry<?, ?> entry : ((Map<?, ?>) rawDays).entrySet()) {
                                if (!(entry.getValue() instanceof Map)) continue;
                                Map<String, Double> movements = new HashMap<>();
                                Map<?, ?> totals = (Map<?, ?>) entry.getValue();
                                movements.put("NHAP", number(totals.get("NHAP")));
                                movements.put("XUAT", number(totals.get("XUAT")));
                                movements.put("HOAN", number(totals.get("HOAN")));
                                inventoryDailyMovement.put(String.valueOf(entry.getKey()), movements);
                            }
                        }
                        renderInventoryChart();
                    });
        } catch (Exception e) {
            SupabaseStore.message("Nhập ngày hợp lệ theo định dạng dd/MM/yyyy.");
        }
    }

    private double number(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0;
    }

    private void renderInventoryChart() {
        if (inventoryChartPlot == null) return;
        inventoryChartPlot.removeAllViews();
        if (inventoryReportError != null) {
            TextView error = new TextView(this);
            error.setText("Không thể tải lịch sử biến động kho: " + inventoryReportError);
            error.setTextColor(getColor(R.color.mau_do));
            inventoryChartPlot.addView(error);
            Button retry = new Button(this);
            retry.setText("Thử tải lại lịch sử kho");
            retry.setOnClickListener(v -> loadInventoryReport());
            inventoryChartPlot.addView(retry);
            return;
        }
        if (!inventoryReportLoaded) {
            TextView loading = new TextView(this);
            loading.setText("Đang tải lịch sử kho...");
            inventoryChartPlot.addView(loading);
            return;
        }
        if (inventoryDailyMovement.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Không có biến động kho trong khoảng thời gian này");
            empty.setTextColor(getColor(R.color.admin_text_secondary));
            empty.setPadding(0, dp(8), 0, dp(8));
            inventoryChartPlot.addView(empty);
            return;
        }
        if (!inventoryReportHasInbound) {
            TextView noInbound = new TextView(this);
            noInbound.setText("Chưa ghi nhận nhập kho");
            noInbound.setPadding(0, dp(4), 0, dp(8));
            inventoryChartPlot.addView(noInbound);
        }

        try {
            SimpleDateFormat apiFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            apiFormat.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
            SimpleDateFormat displayFormat = new SimpleDateFormat("dd/MM", Locale.ROOT);
            displayFormat.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
            Date startDate = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT) {{
                setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
                setLenient(false);
            }}.parse(inventoryStartDate.getText().toString().trim());
            Date endDate = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT) {{
                setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
                setLenient(false);
            }}.parse(inventoryEndDate.getText().toString().trim());
            if (startDate == null || endDate == null) return;

            List<String> apiDates = new ArrayList<>();
            List<String> displayDates = new ArrayList<>();
            List<Double> inbound = new ArrayList<>();
            List<Double> outbound = new ArrayList<>();
            List<Double> returns = new ArrayList<>();
            Calendar day = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
            day.setTime(startDate);
            Calendar end = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
            end.setTime(endDate);
            while (!day.after(end)) {
                String key = apiFormat.format(day.getTime());
                Map<String, Double> movement = inventoryDailyMovement.getOrDefault(key, new HashMap<>());
                apiDates.add(key);
                displayDates.add(displayFormat.format(day.getTime()));
                inbound.add(Math.max(0, movement.getOrDefault("NHAP", 0d)));
                outbound.add(Math.abs(movement.getOrDefault("XUAT", 0d)));
                returns.add(Math.max(0, movement.getOrDefault("HOAN", 0d)));
                day.add(Calendar.DAY_OF_MONTH, 1);
            }
            HorizontalScrollView scroll = new HorizontalScrollView(this);
            scroll.setHorizontalScrollBarEnabled(true);
            scroll.addView(createInventoryChart(displayDates, inbound, outbound, returns),
                    new HorizontalScrollView.LayoutParams(
                            Math.max(dp(300), dp(72) * displayDates.size() + dp(45)), dp(250)));
            inventoryChartPlot.addView(scroll);
        } catch (Exception e) {
            TextView error = new TextView(this);
            error.setText("Không thể dựng biểu đồ biến động kho.");
            inventoryChartPlot.addView(error);
        }
    }

    private View createInventoryChart(List<String> dates, List<Double> inbound,
                                      List<Double> outbound, List<Double> returns) {
        int plotHeight = dp(175);
        int labelHeight = dp(30);
        double maximum = 0;
        for (int i = 0; i < dates.size(); i++) {
            maximum = Math.max(maximum, Math.max(inbound.get(i),
                    Math.max(outbound.get(i), returns.get(i))));
        }
        double axisMaximum = maximum > 0 ? Math.ceil(maximum) : 1;
        LinearLayout chart = new LinearLayout(this);
        chart.setOrientation(LinearLayout.HORIZONTAL);
        chart.setPadding(dp(4), dp(8), dp(4), dp(4));
        chart.setBackgroundColor(getColor(R.color.white));

        LinearLayout axis = new LinearLayout(this);
        axis.setOrientation(LinearLayout.VERTICAL);
        axis.setLayoutParams(new LinearLayout.LayoutParams(dp(36), plotHeight + labelHeight));
        for (int tick = 4; tick >= 0; tick--) {
            TextView label = new TextView(this);
            label.setText(String.valueOf(Math.round(axisMaximum * tick / 4)));
            label.setTextSize(9);
            label.setGravity(android.view.Gravity.TOP | android.view.Gravity.END);
            axis.addView(label, new LinearLayout.LayoutParams(-1, 0, 1));
        }
        axis.addView(new View(this), new LinearLayout.LayoutParams(-1, labelHeight));
        chart.addView(axis);

        LinearLayout columns = new LinearLayout(this);
        columns.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bars = new LinearLayout(this);
        bars.setOrientation(LinearLayout.HORIZONTAL);
        bars.setGravity(android.view.Gravity.BOTTOM);
        columns.addView(bars, new LinearLayout.LayoutParams(-2, plotHeight));
        LinearLayout dateLabels = new LinearLayout(this);
        dateLabels.setOrientation(LinearLayout.HORIZONTAL);
        columns.addView(dateLabels, new LinearLayout.LayoutParams(-2, labelHeight));

        int[] colors = {0xFF2E7D32, 0xFFC62828, 0xFF1565C0};
        for (int i = 0; i < dates.size(); i++) {
            double[] values = {inbound.get(i), outbound.get(i), returns.get(i)};
            LinearLayout dayBars = new LinearLayout(this);
            dayBars.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
            bars.addView(dayBars, new LinearLayout.LayoutParams(dp(68), plotHeight));
            for (int j = 0; j < values.length; j++) {
                int height = maximum > 0
                        ? Math.max(values[j] > 0 ? dp(2) : 0,
                            (int) (plotHeight * 0.88 * values[j] / axisMaximum))
                        : 0;
                View bar = new View(this);
                bar.setBackgroundColor(colors[j]);
                LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(dp(12), height);
                barParams.setMargins(dp(1), 0, dp(1), 0);
                dayBars.addView(bar, barParams);
            }
            TextView date = new TextView(this);
            date.setText(dates.get(i));
            date.setTextSize(9);
            date.setGravity(android.view.Gravity.CENTER);
            dateLabels.addView(date, new LinearLayout.LayoutParams(dp(68), labelHeight));
        }
        chart.addView(columns);
        return chart;
    }

    private void render() {
        if ("overview".equals(section)) {
            renderOverview();
            return;
        }
        if ("More".equals(section)) {
            renderMoreMenu();
            return;
        }
        if (section.equals("inventory") && inventoryList != null) {
            renderInventory();
            return;
        }
        khungDanhSachRowsAdmin.removeAllViews();

        if (sectionLoadError != null) {
            TextView tvError = new TextView(this);
            tvError.setText("Không thể tải dữ liệu"
                    + (section.equals("inventory") ? " tồn kho" : "")
                    + ": " + sectionLoadError);
            tvError.setPadding(16, 16, 16, 8);
            tvError.setTextColor(getColor(R.color.mau_do));
            khungDanhSachRowsAdmin.addView(tvError);

            Button retry = new Button(this);
            retry.setText("Thử tải lại");
            retry.setOnClickListener(v -> openSection(section));
            khungDanhSachRowsAdmin.addView(retry);
            return;
        }

        if (section.equals("YeuCauHoTro")) {
            String supportWarning = supportMessagesError != null ? supportMessagesError : supportAccountsError;
            if (supportWarning != null) {
                TextView warning = new TextView(this);
                warning.setText(supportWarning + " Một số thông tin có thể chưa được cập nhật.");
                warning.setTextColor(0xFF92400E);
                warning.setTextSize(12);
                warning.setPadding(dp(12), dp(10), dp(12), dp(10));
                warning.setBackground(makeAdminBadgeBackground(0xFFFFFBEB));
                LinearLayout.LayoutParams warningParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                warningParams.setMargins(0, 0, 0, dp(8));
                khungDanhSachRowsAdmin.addView(warning, warningParams);
            }
        }
        if (section.equals("DanhGia") && reviewLookupError != null) {
            TextView warning = adminText(reviewLookupError, 12, 0xFF92400E, false);
            warning.setPadding(dp(12), dp(10), dp(12), dp(10));
            warning.setBackground(makeAdminBadgeBackground(0xFFFFFBEB));
            LinearLayout.LayoutParams warningParams = new LinearLayout.LayoutParams(-1, -2);
            warningParams.bottomMargin = dp(8);
            khungDanhSachRowsAdmin.addView(warning, warningParams);
        }

        Map<String, SupportConversationSummary> supportConversations = section.equals("YeuCauHoTro")
                ? buildSupportConversations() : new HashMap<>();
        List<SupaDocument> filteredList = new ArrayList<>();
        for (SupaDocument d : documents) {
            Map<String, Object> m = d.getData();
            String name = SupabaseStore.str(m, section.equals("ThongBao") || section.equals("YeuCauHoTro") ? "title" : section.equals("DanhGia") ? "text" : "name");
            String subtitle = SupabaseStore.str(m, "email") + " " + SupabaseStore.str(m, "status")
                    + " " + SupabaseStore.str(m, "userId");
            if (section.equals("DanhGia")) {
                name = reviewProductName(d);
                subtitle = reviewCustomerName(d) + " " + SupabaseStore.str(m, "text");
            }
            if (section.equals("YeuCauHoTro")) {
                SupportConversationSummary conversation = supportConversations.get(d.getId());
                if (conversation != null) {
                    name = conversation.customerName;
                    subtitle = conversation.preview + " " + conversation.statusLabel;
                }
            }

            String sku = firstNonEmpty(m, "sku", "code", "skuCode");
            if (!(d.getId() + " " + name + " " + subtitle + " " + sku)
                    .toLowerCase(Locale.ROOT).contains(queryText)) {
                continue;
            }
            if (section.equals("SanPham")) {
                String categoryId = SupabaseStore.str(m, "categoryId");
                if (!productCategoryFilter.isEmpty() && !productCategoryFilter.equals(categoryId)) continue;
                int stock = (int) SupabaseStore.num(m, "stock");
                int threshold = (int) SupabaseStore.num(m, "lowStockThreshold");
                String stockStatus = stock <= 0 ? "Hết hàng"
                        : stock <= threshold ? "Sắp hết" : "Còn hàng";
                if (!"Tất cả".equals(productStockFilter) && !productStockFilter.equals(stockStatus)) continue;
            }
            if (section.equals("DonHang") && !"Tất cả".equals(orderStatusFilter)) {
                String orderStatus = SupabaseStore.str(m, "status");
                String target = orderStatusFilter.equals("Hoàn thành") ? "Đã giao" : orderStatusFilter;
                String displayStatus = displayOrderStatus(orderStatus);
                if (!target.equals(displayStatus)
                        && !(orderStatusFilter.equals("Hoàn thành") && "DA_GIAO".equals(orderStatus))) continue;
            }

            filteredList.add(d);
        }

        if (section.equals("YeuCauHoTro")) {
            filteredList.sort((first, second) -> Long.compare(
                    supportConversations.get(second.getId()).sortTime,
                    supportConversations.get(first.getId()).sortTime));
        } else if (section.equals("DanhGia")) {
            filteredList.sort((first, second) -> Long.compare(
                    reviewTimestamp(second.getData()), reviewTimestamp(first.getData())));
        }

        if (filteredList.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText(documents.isEmpty()
                    ? (section.equals("inventory")
                        ? "Chưa có sản phẩm tồn kho."
                        : "Chưa có dữ liệu.")
                    : "Không có dữ liệu phù hợp với bộ lọc.");
            tvEmpty.setPadding(16, 16, 16, 16);
            tvEmpty.setTextColor(getColor(R.color.mau_chu_phu));
            khungDanhSachRowsAdmin.addView(tvEmpty);
            return;
        }

        boolean isProductSection = section.equals("SanPham") || section.equals("inventory");

        if (isProductSection && isGridView) {
            // Render 2-column Grid Layout
            for (int i = 0; i < filteredList.size(); i += 2) {
                LinearLayout rowLayout = new LinearLayout(this);
                rowLayout.setOrientation(LinearLayout.HORIZONTAL);
                rowLayout.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                ));

                // Column 1
                SupaDocument d1 = filteredList.get(i);
                View card1 = taoTheSanPhamGrid(d1);
                LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
                card1.setLayoutParams(p1);
                rowLayout.addView(card1);

                // Column 2 (or empty spacer)
                if (i + 1 < filteredList.size()) {
                    SupaDocument d2 = filteredList.get(i + 1);
                    View card2 = taoTheSanPhamGrid(d2);
                    LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
                    card2.setLayoutParams(p2);
                    rowLayout.addView(card2);
                } else {
                    View spacer = new View(this);
                    LinearLayout.LayoutParams pSpacer = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f);
                    spacer.setLayoutParams(pSpacer);
                    rowLayout.addView(spacer);
                }

                khungDanhSachRowsAdmin.addView(rowLayout);
            }
        } else {
            for (SupaDocument d : filteredList) {
                Map<String, Object> m = d.getData();
                if (section.equals("DanhGia")) {
                    khungDanhSachRowsAdmin.addView(createAdminReviewRow(d));
                    continue;
                }
                if (section.equals("YeuCauHoTro")) {
                    khungDanhSachRowsAdmin.addView(createSupportConversationRow(
                            d, supportConversations.get(d.getId())));
                    continue;
                }
                if (section.equals("SanPham")) {
                    khungDanhSachRowsAdmin.addView(createAdminProductRow(d));
                    continue;
                }
                if (section.equals("DonHang")) {
                    khungDanhSachRowsAdmin.addView(createAdminOrderRow(d));
                    continue;
                }
                String name = SupabaseStore.str(m, section.equals("ThongBao") || section.equals("YeuCauHoTro") ? "title" : section.equals("DanhGia") ? "text" : "name");
                String subtitle = SupabaseStore.str(m, "email") + " " + SupabaseStore.str(m, "status")
                        + " " + SupabaseStore.str(m, "userId");

                String detail = (section.equals("SanPham") || section.equals("inventory")) ? SanPham.formatGia(SupabaseStore.num(m, "price")) + " · Tồn " + (int) SupabaseStore.num(m, "stock") + (SupabaseStore.bool(m, "active") ? "" : " · Ngừng bán") :
                        section.equals("MaGiamGia") ? "Đã dùng " + (int) SupabaseStore.num(m, "used") + "/" + (int) SupabaseStore.num(m, "limit") :
                        section.equals("TaiKhoan") ? subtitle + " · " + SupabaseStore.str(m, "roleId") + (SupabaseStore.bool(m, "active") ? "" : " · Đã khóa") :
                        section.equals("DanhGia") ? ("Sao: " + (int) SupabaseStore.num(m, "stars") + (SupabaseStore.bool(m, "visible") ? " · Hiển thị" : " · Đã ẩn")) :
                        section.equals("ThongBao") ? SupabaseStore.str(m, "body") :
                        section.equals("YeuCauHoTro") ? ("Khách hàng: " + SupabaseStore.str(m, "userId") + " · " +
                                ("DA_DONG".equalsIgnoreCase(SupabaseStore.str(m, "status")) ||
                                        "Đã đóng".equalsIgnoreCase(SupabaseStore.str(m, "status"))
                                        ? "Đã đóng" : "Đang hoạt động")) :
                        section.equals("DanhMuc") ? (SupabaseStore.bool(m, "active") ? "Đang sử dụng" : "Đã ngừng") :
                        subtitle + " · " + SanPham.formatGia(SupabaseStore.num(m, "total"));

                View cardView = LayoutInflater.from(this).inflate(R.layout.item_admin_card, khungDanhSachRowsAdmin, false);
                TextView tvTieuDe = cardView.findViewById(R.id.tv_item_tieu_de_admin);
                TextView tvChiTiet = cardView.findViewById(R.id.tv_item_chi_tiet_admin);

                tvTieuDe.setText(name.isEmpty() ? d.getId() : name);
                tvChiTiet.setText(detail);

                cardView.setOnClickListener(v -> moChiTietTheoSection(section, d, m));
                khungDanhSachRowsAdmin.addView(cardView);
            }
        }
    }

    private Map<String, SupportConversationSummary> buildSupportConversations() {
        Map<String, Map<String, Object>> ticketRows = new HashMap<>();
        for (SupaDocument ticket : documents) {
            ticketRows.put(ticket.getId(), ticket.getData());
        }
        List<Map<String, Object>> messageRows = new ArrayList<>();
        for (SupaDocument message : supportMessages) {
            messageRows.add(message.getData());
        }
        return SupportConversationSummary.build(
                ticketRows, messageRows, supportAccounts, SupabaseStore.auth.getUid());
    }

    private View createSupportConversationRow(SupaDocument ticket,
                                              SupportConversationSummary conversation) {
        LinearLayout row = createAdminCard();
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
        rowParams.bottomMargin = dp(8);
        row.setLayoutParams(rowParams);
        row.setClickable(true);
        row.setFocusable(true);
        row.setForeground(getDrawable(android.R.drawable.list_selector_background));

        FrameLayout avatar = new FrameLayout(this);
        avatar.setContentDescription("Ảnh đại diện " + conversation.customerName);
        GradientDrawable avatarBackground = new GradientDrawable();
        avatarBackground.setShape(GradientDrawable.OVAL);
        avatarBackground.setColor(0xFFEEF2FF);
        avatar.setBackground(avatarBackground);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        avatarParams.setMarginEnd(dp(12));
        row.addView(avatar, avatarParams);

        TextView initial = adminText(firstInitial(conversation.customerName), 18, 0xFF4F46E5, true);
        initial.setGravity(Gravity.CENTER);
        avatar.addView(initial, new FrameLayout.LayoutParams(-1, -1));

        ImageView avatarImage = new ImageView(this);
        avatarImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatarImage.setVisibility(View.GONE);
        avatar.addView(avatarImage, new FrameLayout.LayoutParams(-1, -1));
        if (!conversation.avatarUrl.isEmpty()) {
            Object imageSource = conversation.avatarUrl.startsWith("/")
                    ? new File(conversation.avatarUrl) : conversation.avatarUrl;
            Glide.with(this).load(imageSource).circleCrop()
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(GlideException error, Object model,
                                                    Target<Drawable> target, boolean firstResource) {
                            avatarImage.setVisibility(View.GONE);
                            initial.setVisibility(View.VISIBLE);
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model,
                                                      Target<Drawable> target, DataSource dataSource,
                                                      boolean firstResource) {
                            initial.setVisibility(View.GONE);
                            avatarImage.setVisibility(View.VISIBLE);
                            return false;
                        }
                    })
                    .into(avatarImage);
        }

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        row.addView(content, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout nameAndTime = new LinearLayout(this);
        nameAndTime.setGravity(Gravity.TOP);
        nameAndTime.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(nameAndTime, new LinearLayout.LayoutParams(-1, -2));

        TextView customerName = adminText(conversation.customerName, 14, 0xFF1E293B, true);
        nameAndTime.addView(customerName, new LinearLayout.LayoutParams(0, -2, 1));

        String timeLabel = conversation.latestMessageAt > 0
                ? formatSupportTime(conversation.latestMessageAt) : "—";
        TextView time = adminText(timeLabel, 12, 0xFF64748B, false);
        time.setSingleLine(true);
        LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(-2, -2);
        timeParams.setMarginStart(dp(8));
        nameAndTime.addView(time, timeParams);

        TextView preview = adminText(conversation.preview, 13, 0xFF475569, false);
        preview.setSingleLine(true);
        preview.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1, -2);
        previewParams.topMargin = dp(4);
        content.addView(preview, previewParams);

        LinearLayout badges = new LinearLayout(this);
        badges.setGravity(Gravity.CENTER_VERTICAL);
        badges.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams badgesParams = new LinearLayout.LayoutParams(-1, -2);
        badgesParams.topMargin = dp(7);
        content.addView(badges, badgesParams);

        badges.addView(statusBadge(conversation.statusLabel,
                supportStatusColor(conversation.statusLabel)));
        if (conversation.unreadCount > 0) {
            TextView unread = statusBadge(conversation.unreadCount + " chưa đọc", 0xFF4F46E5);
            LinearLayout.LayoutParams unreadParams = new LinearLayout.LayoutParams(-2, -2);
            unreadParams.setMarginStart(dp(8));
            badges.addView(unread, unreadParams);
        }

        row.setOnClickListener(v -> moChiTietTheoSection("YeuCauHoTro", ticket, ticket.getData()));
        return row;
    }

    private int supportStatusColor(String status) {
        if ("Đã đóng".equals(status)) return 0xFF64748B;
        if ("Đang xử lý".equals(status)) return 0xFF2563EB;
        return 0xFFD97706;
    }

    private String firstInitial(String name) {
        String value = name == null ? "" : name.trim();
        return value.isEmpty() ? "K" : value.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private String formatSupportTime(long timestamp) {
        SimpleDateFormat formatter = new SimpleDateFormat("HH:mm", Locale.ROOT);
        formatter.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        return formatter.format(new Date(timestamp));
    }

    private GradientDrawable makeAdminBadgeBackground(int color) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(10));
        return background;
    }

    private View taoTheSanPhamGrid(SupaDocument d) {
        Map<String, Object> m = d.getData();
        View cardView = LayoutInflater.from(this).inflate(R.layout.item_admin_product_grid, khungDanhSachRowsAdmin, false);

        ImageView imgProduct = cardView.findViewById(R.id.img_product_admin_grid);
        TextView tvTitle = cardView.findViewById(R.id.tv_product_title_admin_grid);
        TextView tvPrice = cardView.findViewById(R.id.tv_product_price_admin_grid);
        TextView tvStock = cardView.findViewById(R.id.tv_product_stock_admin_grid);

        String name = SupabaseStore.str(m, "name");
        tvTitle.setText(name.isEmpty() ? d.getId() : name);

        double price = SupabaseStore.num(m, "price");
        tvPrice.setText(formatAdminMoney(price));

        int stock = (int) SupabaseStore.num(m, "stock");
        boolean active = SupabaseStore.bool(m, "active");
        String stockLabel = stock <= 0 ? "Hết hàng · " + stock
                : stock <= SupabaseStore.num(m, "lowStockThreshold") ? "Sắp hết · " + stock
                : "Còn hàng · " + stock;
        if (!active && !section.equals("inventory")) stockLabel = "Ngừng bán · " + stock;
        tvStock.setText(section.equals("inventory") ? inventoryStockLabel(m) : stockLabel);
        tvStock.setTextColor(!active && !section.equals("inventory") ? 0xFF64748B
                : inventoryStockColor(m));

        String imgUrl = SupabaseStore.str(m, "imageUrl");
        if (imgUrl.isEmpty()) imgUrl = SupabaseStore.str(m, "image_url");
        if (imgUrl.isEmpty()) imgUrl = SupabaseStore.str(m, "hinhAnh");
        if (imgUrl.isEmpty()) imgUrl = SupabaseStore.str(m, "hinh_anh");

        if (!imgUrl.isEmpty()) {
            imgProduct.setPadding(0, 0, 0, 0);
            Glide.with(this)
                    .load(imgUrl)
                    .centerCrop()
                    .placeholder(R.drawable.ic_thoi_trang_placeholder)
                    .into(imgProduct);
        } else {
            imgProduct.setImageResource(R.drawable.ic_thoi_trang_placeholder);
        }

        cardView.setOnClickListener(v -> {
            if (section.equals("inventory")) showInventoryProductActions(d);
            else showProductDetails(d);
        });
        return cardView;
    }

    private View createAdminProductRow(SupaDocument document) {
        Map<String, Object> data = document.getData();
        LinearLayout row = createAdminCard();
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(10), dp(10), dp(10));
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageResource(R.drawable.ic_thoi_trang_placeholder);
        String imageUrl = firstNonEmpty(data, "imageUrl", "image_url", "hinhAnh", "hinh_anh");
        if (!imageUrl.isEmpty()) {
            Glide.with(this).load(imageUrl).centerCrop()
                    .placeholder(R.drawable.ic_thoi_trang_placeholder)
                    .error(R.drawable.ic_thoi_trang_placeholder).into(image);
        }
        row.addView(image, new LinearLayout.LayoutParams(dp(58), dp(66)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), 0, dp(8), 0);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, -2, 1);
        row.addView(info, infoParams);
        TextView name = adminText(SupabaseStore.str(data, "name"), 14, 0xFF1E293B, true);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        info.addView(name);
        String sku = firstNonEmpty(data, "sku", "code", "skuCode");
        info.addView(adminText((sku.isEmpty() ? "Mã: " + document.getId() : "SKU: " + sku) + " · "
                + formatAdminMoney(SupabaseStore.num(data, "price")), 12, 0xFF64748B, false));
        int stock = (int) SupabaseStore.num(data, "stock");
        int threshold = (int) SupabaseStore.num(data, "lowStockThreshold");
        String stockLabel = stock <= 0 ? "Hết hàng · " + stock
                : stock <= threshold ? "Sắp hết · " + stock : "Còn hàng · " + stock;
        int stockColor = stock <= 0 ? 0xFFDC2626 : stock <= threshold ? 0xFFD97706 : 0xFF16A34A;
        info.addView(adminText(stockLabel, 12, stockColor, true));
        TextView arrow = adminText("›", 24, 0xFF64748B, false);
        row.addView(arrow);
        row.setOnClickListener(v -> showProductDetails(document));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        row.setLayoutParams(params);
        return row;
    }

    private View createAdminOrderRow(SupaDocument document) {
        Map<String, Object> data = document.getData();
        LinearLayout card = createAdminCard();
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView code = adminText(document.getId(), 14, 0xFF1E293B, true);
        code.setSingleLine(true);
        code.setEllipsize(android.text.TextUtils.TruncateAt.END);
        header.addView(code, new LinearLayout.LayoutParams(0, -2, 1));
        long createdAt = (long) SupabaseStore.num(data, "createdAt");
        String created = createdAt > 0
                ? new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(createdAt))
                : "";
        header.addView(adminText(created, 11, 0xFF64748B, false));
        card.addView(header);
        TextView customer = adminText(SupabaseStore.str(data, "recipient"), 13, 0xFF475569, false);
        customer.setPadding(0, dp(6), 0, dp(4));
        card.addView(customer);

        String payment = SupabaseStore.str(data, "paymentMethod");
        String paymentStatus = SupabaseStore.str(data, "paymentStatus");
        String itemCount = firstNonEmpty(data, "itemCount", "itemsCount", "productCount");
        String details = (itemCount.isEmpty() ? "" : itemCount + " sản phẩm · ")
                + ("VNPAY".equalsIgnoreCase(payment) ? "VNPay" : payment.isEmpty() ? "" : payment)
                + " · " + formatAdminMoney(SupabaseStore.num(data, "total"));
        TextView amount = adminText(details, 13, 0xFF1E293B, true);
        amount.setMaxLines(2);
        card.addView(amount);

        LinearLayout statuses = new LinearLayout(this);
        statuses.setOrientation(LinearLayout.HORIZONTAL);
        statuses.setGravity(Gravity.CENTER_VERTICAL);
        String status = displayOrderStatus(SupabaseStore.str(data, "status"));
        statuses.addView(statusBadge(status, statusColor(status)));
        String paymentLabel = paymentStatusLabel(paymentStatus);
        if (!paymentLabel.isEmpty()) {
            TextView paymentBadge = statusBadge(paymentLabel, paymentStatusColor(paymentStatus));
            LinearLayout.LayoutParams paymentParams = new LinearLayout.LayoutParams(-2, -2);
            paymentParams.leftMargin = dp(8);
            statuses.addView(paymentBadge, paymentParams);
        }
        LinearLayout.LayoutParams statusesParams = new LinearLayout.LayoutParams(-1, -2);
        statusesParams.topMargin = dp(8);
        card.addView(statuses, statusesParams);
        card.setOnClickListener(v -> startActivity(new Intent(this, ChiTietDonHangAdminActivity.class)
                .putExtra("MA_DON_HANG", document.getId())));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);
        return card;
    }

    private String paymentStatusLabel(String status) {
        switch (status) {
            case "DA_THANH_TOAN": case "success": return "Đã thanh toán";
            case "THAT_BAI": case "cancelled": return "Thanh toán thất bại";
            case "DA_HOAN_TIEN": return "Đã hoàn tiền";
            case "CHUA_THANH_TOAN": case "CHO_THANH_TOAN": case "pending": return "Chờ thanh toán";
            default: return status;
        }
    }

    private int paymentStatusColor(String status) {
        if ("DA_THANH_TOAN".equals(status) || "success".equals(status)) return 0xFF16A34A;
        if ("THAT_BAI".equals(status) || "cancelled".equals(status)) return 0xFFDC2626;
        return 0xFFD97706;
    }

    private String firstNonEmpty(Map<String, Object> data, String... keys) {
        for (String key : keys) {
            String value = SupabaseStore.str(data, key);
            if (!value.isEmpty()) return value;
        }
        return "";
    }

    private String firstNonEmptyNested(Map<?, ?> data, String... keys) {
        for (String key : keys) {
            Object value = data.get(key);
            if (value != null && !value.toString().trim().isEmpty()) return value.toString().trim();
        }
        return "";
    }

    private String reviewProductName(SupaDocument review) {
        Map<String, Object> data = review.getData();
        if (data == null) return "Sản phẩm không xác định";
        String name = firstNonEmpty(data, "productName", "product_name", "sanPhamName");
        Object nestedProduct = data.get("product");
        if (name.isEmpty() && nestedProduct instanceof Map) {
            name = firstNonEmptyNested((Map<?, ?>) nestedProduct, "name", "productName");
        } else if (name.isEmpty() && nestedProduct instanceof String) {
            name = ((String) nestedProduct).trim();
        }
        String productId = firstNonEmpty(data, "productId", "product_id");
        if (name.isEmpty()) name = reviewProductNames.get(productId);
        if (name != null && !name.isEmpty()) return name;
        return reviewLookupRequestsRemaining > 0 ? "Đang tải tên sản phẩm…" : "Sản phẩm không xác định";
    }

    private String reviewCustomerName(SupaDocument review) {
        Map<String, Object> data = review.getData();
        if (data == null) return "Khách hàng";
        String name = firstNonEmpty(data, "customerName", "userName", "reviewerName", "fullName");
        Object nestedCustomer = data.containsKey("customer") ? data.get("customer") : data.get("user");
        if (name.isEmpty() && nestedCustomer instanceof Map) {
            name = firstNonEmptyNested((Map<?, ?>) nestedCustomer, "name", "fullName", "displayName");
        } else if (name.isEmpty() && nestedCustomer instanceof String) {
            name = ((String) nestedCustomer).trim();
        }
        String userId = firstNonEmpty(data, "userId", "customerId", "accountId");
        if (name.isEmpty()) name = reviewCustomerNames.get(userId);
        return name == null || name.isEmpty() ? "Khách hàng" : name;
    }

    private boolean isReviewVisible(SupaDocument review) {
        Boolean override = reviewVisibilityOverrides.get(review.getId());
        return override != null ? override : SupabaseStore.bool(review.getData(), "visible");
    }

    private long reviewTimestamp(Map<String, Object> data) {
        if (data == null) return 0L;
        String[] keys = {"createdAt", "created_at", "reviewedAt", "reviewDate", "date"};
        for (String key : keys) {
            Object value = data.get(key);
            if (value instanceof Number) return normalizeReviewTimestamp(((Number) value).longValue());
            if (value == null) continue;

            String text = value.toString().trim();
            try {
                return normalizeReviewTimestamp(Long.parseLong(text));
            } catch (NumberFormatException ignored) {
            }
            String[] patterns = {
                    "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                    "yyyy-MM-dd'T'HH:mm:ssXXX",
                    "yyyy-MM-dd'T'HH:mm:ss.SSSX",
                    "yyyy-MM-dd'T'HH:mm:ssX",
                    "yyyy-MM-dd"
            };
            for (String pattern : patterns) {
                try {
                    SimpleDateFormat parser = new SimpleDateFormat(pattern, Locale.ROOT);
                    parser.setLenient(false);
                    if ("yyyy-MM-dd".equals(pattern)) {
                        parser.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
                    }
                    Date parsed = parser.parse(text);
                    if (parsed != null) return parsed.getTime();
                } catch (Exception ignored) {
                }
            }
        }
        return 0L;
    }

    private long normalizeReviewTimestamp(long timestamp) {
        return timestamp > 0L && timestamp < 100_000_000_000L
                ? timestamp * 1000L : timestamp;
    }

    private String formatReviewDate(Map<String, Object> data) {
        long timestamp = reviewTimestamp(data);
        if (timestamp <= 0L) return "Ngày không xác định";
        SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT);
        formatter.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        return formatter.format(new Date(timestamp));
    }

    private CharSequence formatReviewStars(int rating) {
        int stars = Math.max(0, Math.min(5, rating));
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 5; i++) text.append(i < stars ? '★' : '☆');
        text.append("  ").append(stars).append("/5");
        SpannableString styled = new SpannableString(text.toString());
        if (stars > 0) {
            styled.setSpan(new ForegroundColorSpan(Color.rgb(245, 166, 35)),
                    0, stars, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (stars < 5) {
            styled.setSpan(new ForegroundColorSpan(0xFF94A3B8),
                    stars, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        styled.setSpan(new ForegroundColorSpan(0xFF1E293B),
                7, styled.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return styled;
    }

    private View createAdminReviewRow(SupaDocument review) {
        Map<String, Object> data = review.getData();
        LinearLayout card = createAdminCard();
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setOrientation(LinearLayout.HORIZONTAL);

        TextView product = adminText(reviewProductName(review), 15, 0xFF1E293B, true);
        product.setMaxLines(2);
        product.setEllipsize(TextUtils.TruncateAt.END);
        heading.addView(product, new LinearLayout.LayoutParams(0, -2, 1));

        boolean visible = isReviewVisible(review);
        TextView status = adminText(visible ? "Đang hiển thị" : "Đã ẩn", 11,
                visible ? 0xFF15803D : 0xFF64748B, true);
        status.setPadding(dp(8), dp(5), dp(8), dp(5));
        status.setBackground(makeAdminBadgeBackground(visible ? 0xFFDCFCE7 : 0xFFF1F5F9));
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-2, -2);
        statusParams.setMarginStart(dp(8));
        heading.addView(status, statusParams);
        card.addView(heading);

        LinearLayout meta = new LinearLayout(this);
        meta.setGravity(Gravity.CENTER_VERTICAL);
        meta.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams metaParams = new LinearLayout.LayoutParams(-1, -2);
        metaParams.topMargin = dp(6);
        card.addView(meta, metaParams);

        TextView customer = adminText(reviewCustomerName(review), 13, 0xFF475569, false);
        customer.setSingleLine(true);
        customer.setEllipsize(TextUtils.TruncateAt.END);
        meta.addView(customer, new LinearLayout.LayoutParams(0, -2, 1));
        TextView date = adminText(formatReviewDate(data), 12, 0xFF64748B, false);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(-2, -2);
        dateParams.setMarginStart(dp(8));
        meta.addView(date, dateParams);

        TextView rating = adminText("", 14, 0xFF1E293B, true);
        rating.setText(formatReviewStars((int) SupabaseStore.num(data, "stars")));
        LinearLayout.LayoutParams ratingParams = new LinearLayout.LayoutParams(-1, -2);
        ratingParams.topMargin = dp(6);
        card.addView(rating, ratingParams);

        String text = SupabaseStore.str(data, "text").trim();
        TextView excerpt = adminText(text.isEmpty() ? "Không có nội dung đánh giá." : text,
                13, 0xFF475569, false);
        excerpt.setMaxLines(2);
        excerpt.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams excerptParams = new LinearLayout.LayoutParams(-1, -2);
        excerptParams.topMargin = dp(5);
        card.addView(excerpt, excerptParams);

        card.setOnClickListener(v -> showReviewDetails(review));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);
        return card;
    }

    private void showReviewDetails(SupaDocument review) {
        Map<String, Object> data = review.getData();
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(8), dp(18), dp(8));
        scroll.addView(content);

        addReviewDetailField(content, "Sản phẩm", reviewProductName(review));
        addReviewDetailField(content, "Khách hàng", reviewCustomerName(review));
        TextView rating = adminText("", 16, 0xFF1E293B, true);
        rating.setText(formatReviewStars((int) SupabaseStore.num(data, "stars")));
        addReviewDetailField(content, "Đánh giá", rating);
        addReviewDetailField(content, "Ngày đánh giá", formatReviewDate(data));
        addReviewDetailField(content, "Trạng thái", isReviewVisible(review)
                ? "Đang hiển thị" : "Đã ẩn");

        content.addView(adminText("Nội dung", 13, 0xFF64748B, true), detailTopMargin(14));
        String fullText = SupabaseStore.str(data, "text").trim();
        TextView fullReview = adminText(fullText.isEmpty()
                ? "Không có nội dung đánh giá." : fullText, 14, 0xFF1E293B, false);
        content.addView(fullReview, detailTopMargin(4));

        List<String> imageUrls = reviewImageUrls(data);
        if (!imageUrls.isEmpty()) {
            content.addView(adminText("Ảnh đính kèm", 13, 0xFF64748B, true), detailTopMargin(14));
            for (String imageUrl : imageUrls) {
                ImageView image = new ImageView(this);
                image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                image.setContentDescription("Ảnh trong đánh giá");
                image.setImageResource(R.drawable.ic_thoi_trang_placeholder);
                Glide.with(this).load(imageUrl)
                        .centerCrop()
                        .placeholder(R.drawable.ic_thoi_trang_placeholder)
                        .error(R.drawable.ic_thoi_trang_placeholder)
                        .into(image);
                LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(-1, dp(190));
                imageParams.topMargin = dp(8);
                content.addView(image, imageParams);
            }
        }

        String actionText = isReviewVisible(review) ? "Ẩn đánh giá" : "Hiện lại";
        AlertDialog detailDialog = new AlertDialog.Builder(this)
                .setTitle("Chi tiết đánh giá")
                .setView(scroll)
                .setNegativeButton("Đóng", null)
                .setPositiveButton(actionText, null)
                .create();
        detailDialog.setOnShowListener(dialog -> {
            Button actionButton = detailDialog.getButton(AlertDialog.BUTTON_POSITIVE);
            actionButton.setOnClickListener(v -> {
                if (isReviewVisible(review)) {
                    confirmHideReview(review, detailDialog, actionButton);
                } else {
                    moderateReview(review, true, detailDialog, actionButton);
                }
            });
        });
        detailDialog.show();
    }

    private void addReviewDetailField(LinearLayout parent, String label, String value) {
        addReviewDetailField(parent, label, adminText(value, 14, 0xFF1E293B, false));
    }

    private void addReviewDetailField(LinearLayout parent, String label, View value) {
        parent.addView(adminText(label, 12, 0xFF64748B, true), detailTopMargin(10));
        parent.addView(value, detailTopMargin(3));
    }

    private LinearLayout.LayoutParams detailTopMargin(int marginDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(marginDp);
        return params;
    }

    private List<String> reviewImageUrls(Map<String, Object> data) {
        List<String> urls = new ArrayList<>();
        if (data == null) return urls;
        Set<String> uniqueUrls = new HashSet<>();
        String[] fields = {"images", "imageUrls", "image_urls", "photos", "photoUrls",
                "imageUrl", "image_url", "image", "photo"};
        for (String field : fields) addReviewImageValue(data.get(field), urls, uniqueUrls);
        return urls;
    }

    private void addReviewImageValue(Object value, List<String> urls, Set<String> uniqueUrls) {
        if (value instanceof String) {
            String url = ((String) value).trim();
            if (!url.isEmpty() && uniqueUrls.add(url)) urls.add(url);
        } else if (value instanceof List) {
            for (Object item : (List<?>) value) addReviewImageValue(item, urls, uniqueUrls);
        } else if (value instanceof Map) {
            Map<?, ?> image = (Map<?, ?>) value;
            Object url = image.containsKey("url") ? image.get("url")
                    : image.containsKey("imageUrl") ? image.get("imageUrl") : image.get("src");
            addReviewImageValue(url, urls, uniqueUrls);
        }
    }

    private void confirmHideReview(SupaDocument review, AlertDialog detailDialog, Button detailActionButton) {
        AlertDialog confirmation = new AlertDialog.Builder(this)
                .setTitle("Ẩn đánh giá?")
                .setMessage("Đánh giá này sẽ không còn hiển thị với khách hàng.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Ẩn đánh giá", null)
                .create();
        confirmation.setOnShowListener(dialog -> confirmation.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    confirmation.dismiss();
                    moderateReview(review, false, detailDialog, detailActionButton);
                }));
        confirmation.show();
    }

    private void moderateReview(SupaDocument review, boolean visible, AlertDialog detailDialog,
                                Button detailActionButton) {
        if (!reviewsModerating.add(review.getId())) return;
        detailActionButton.setEnabled(false);
        SupabaseStore.call("moderateReview",
                SupabaseStore.map("id", review.getId(), "visible", visible))
                .addOnCompleteListener(this, task -> {
                    reviewsModerating.remove(review.getId());
                    if (!task.isSuccessful()) {
                        detailActionButton.setEnabled(true);
                        SupabaseStore.error(task.getException());
                        return;
                    }
                    reviewVisibilityOverrides.put(review.getId(), visible);
                    render();
                    SupaDb.refreshAll();
                    if (detailDialog.isShowing()) detailDialog.dismiss();
                    SupabaseStore.message(visible ? "Đã hiện lại đánh giá." : "Đã ẩn đánh giá.");
                });
    }

    private void showProductDetails(SupaDocument document) {
        Map<String, Object> data = document.getData();
        LinearLayout dialogContent = new LinearLayout(this);
        dialogContent.setOrientation(LinearLayout.VERTICAL);
        dialogContent.setPadding(dp(20), dp(18), dp(20), dp(12));
        dialogContent.setBackground(roundBackground(Color.WHITE, 20));

        TextView title = adminText("Chi tiết sản phẩm", 19, 0xFF1E293B, true);
        title.setMaxLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        dialogContent.addView(title);

        LinearLayout detailBody = new LinearLayout(this);
        detailBody.setOrientation(LinearLayout.VERTICAL);
        String imageUrl = firstNonEmpty(data, "imageUrl", "image_url", "hinhAnh", "hinh_anh");
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageResource(R.drawable.ic_thoi_trang_placeholder);
        if (!imageUrl.isEmpty()) {
            Glide.with(this).load(imageUrl).centerCrop().placeholder(R.drawable.ic_thoi_trang_placeholder)
                    .error(R.drawable.ic_thoi_trang_placeholder).into(image);
        }

        LinearLayout summary = new LinearLayout(this);
        summary.setOrientation(LinearLayout.HORIZONTAL);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setPadding(0, dp(14), 0, dp(14));
        ImageView thumbnail = image;
        thumbnail.setBackground(roundBackground(0xFFF1F5F9, 12));
        thumbnail.setClipToOutline(true);
        summary.addView(thumbnail, new LinearLayout.LayoutParams(dp(76), dp(76)));

        LinearLayout summaryText = new LinearLayout(this);
        summaryText.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams summaryTextParams =
                new LinearLayout.LayoutParams(0, -2, 1f);
        summaryTextParams.setMargins(dp(12), 0, 0, 0);
        summary.addView(summaryText, summaryTextParams);

        TextView productName = adminText(
                SupabaseStore.str(data, "name"), 16, 0xFF1E293B, true);
        productName.setMaxLines(2);
        productName.setEllipsize(TextUtils.TruncateAt.END);
        summaryText.addView(productName);

        String sku = firstNonEmpty(data, "sku", "code", "skuCode");
        TextView productCode = adminText(
                (sku.isEmpty() ? "Mã: " + document.getId() : "SKU: " + sku),
                11, 0xFF64748B, false);
        productCode.setMaxLines(1);
        productCode.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams codeParams =
                new LinearLayout.LayoutParams(-1, -2);
        codeParams.topMargin = dp(3);
        summaryText.addView(productCode, codeParams);

        TextView price = adminText(
                formatAdminMoney(SupabaseStore.num(data, "price")),
                15, 0xFF111827, true);
        LinearLayout.LayoutParams priceParams =
                new LinearLayout.LayoutParams(-1, -2);
        priceParams.topMargin = dp(6);
        summaryText.addView(price, priceParams);
        detailBody.addView(summary);

        int totalStock = (int) SupabaseStore.num(data, "stock");
        LinearLayout stockCard = new LinearLayout(this);
        stockCard.setOrientation(LinearLayout.VERTICAL);
        stockCard.setPadding(dp(14), dp(10), dp(14), dp(10));
        stockCard.setBackground(roundBackground(0xFFEEF2FF, 12));
        LinearLayout stockRow = new LinearLayout(this);
        stockRow.setGravity(Gravity.CENTER_VERTICAL);
        stockRow.addView(adminText("Tổng tồn", 13, 0xFF475569, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        TextView totalStockView = adminText(
                String.valueOf(totalStock), 22, 0xFF1E293B, true);
        stockRow.addView(totalStockView);
        stockCard.addView(stockRow);
        detailBody.addView(stockCard);

        TextView variantsTitle = adminText("Tồn theo biến thể", 15, 0xFF1E293B, true);
        LinearLayout.LayoutParams variantsTitleParams =
                new LinearLayout.LayoutParams(-1, -2);
        variantsTitleParams.topMargin = dp(16);
        variantsTitleParams.bottomMargin = dp(8);
        detailBody.addView(variantsTitle, variantsTitleParams);

        LinearLayout table = new LinearLayout(this);
        table.setOrientation(LinearLayout.VERTICAL);
        table.setBackground(roundBackground(Color.WHITE, 10));
        table.setClipToOutline(true);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(10), dp(10), dp(10), dp(10));
        header.setBackgroundColor(0xFFF1F5F9);
        addProductVariantCell(header, "Màu", 1.2f, Gravity.START, 12, 0xFF475569, true);
        addProductVariantCell(header, "Size", 0.8f, Gravity.CENTER, 12, 0xFF475569, true);
        addProductVariantCell(header, "Tồn kho", 1f, Gravity.END, 12, 0xFF475569, true);
        table.addView(header);

        Object rawVariants = data.containsKey("variants") ? data.get("variants") : data.get("variantStocks");
        if (rawVariants instanceof List && !((List<?>) rawVariants).isEmpty()) {
            int rowCount = 0;
            for (Object rawVariant : (List<?>) rawVariants) {
                if (!(rawVariant instanceof Map)) continue;
                Map<?, ?> variant = (Map<?, ?>) rawVariant;
                Object rawSize = variant.get("size");
                Object rawColor = variant.get("color");
                String size = rawSize == null ? "—" : String.valueOf(rawSize);
                String color = rawColor == null ? "—" : String.valueOf(rawColor);
                Object stockValue = variant.get("stock");
                int variantStock = stockValue instanceof Number ? ((Number) stockValue).intValue() : 0;
                if (rowCount > 0) {
                    View divider = new View(this);
                    divider.setBackgroundColor(0xFFE2E8F0);
                    table.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
                }
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(10), dp(11), dp(10), dp(11));
                addProductVariantCell(row, color, 1.2f, Gravity.START, 13, 0xFF1E293B, false);
                addProductVariantCell(row, size, 0.8f, Gravity.CENTER, 13, 0xFF475569, false);
                addProductVariantCell(row, String.valueOf(variantStock), 1f, Gravity.END, 13,
                        variantStock <= 0 ? 0xFFDC2626 : 0xFF1E293B, true);
                table.addView(row);
                rowCount++;
            }
            if (rowCount == 0) {
                table.addView(adminText("Chưa có dữ liệu biến thể.", 13, 0xFF64748B, false));
            }
        } else {
            TextView emptyVariants = adminText(
                    "Chưa có dữ liệu biến thể.", 13, 0xFF64748B, false);
            emptyVariants.setPadding(dp(12), dp(12), dp(12), dp(12));
            table.addView(emptyVariants);
        }
        detailBody.addView(table);

        ScrollView scrollContent = new ScrollView(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int maxHeight = dp(360);
                int heightSize = MeasureSpec.getSize(heightMeasureSpec);
                int constrainedHeight = MeasureSpec.getMode(heightMeasureSpec)
                        == MeasureSpec.UNSPECIFIED ? maxHeight : Math.min(heightSize, maxHeight);
                super.onMeasure(widthMeasureSpec,
                        MeasureSpec.makeMeasureSpec(constrainedHeight, MeasureSpec.AT_MOST));
            }
        };
        scrollContent.setFillViewport(false);
        scrollContent.setClipToPadding(false);
        scrollContent.setPadding(0, 0, 0, dp(4));
        scrollContent.addView(detailBody);
        dialogContent.addView(scrollContent, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams =
                new LinearLayout.LayoutParams(-1, -2);
        actionsParams.topMargin = dp(12);

        TextView closeButton = new TextView(this);
        closeButton.setText("Đóng");
        closeButton.setTextSize(14);
        closeButton.setTextColor(0xFF64748B);
        closeButton.setGravity(Gravity.CENTER);
        closeButton.setMinHeight(dp(48));
        closeButton.setBackgroundResource(android.R.drawable.list_selector_background);
        actions.addView(closeButton, new LinearLayout.LayoutParams(0, dp(48), 0.75f));

        Button editButton = new Button(this);
        editButton.setText("Sửa sản phẩm");
        editButton.setAllCaps(false);
        editButton.setTextSize(13);
        editButton.setTextColor(0xFF1E293B);
        editButton.setMinWidth(0);
        editButton.setPadding(dp(2), 0, dp(2), 0);
        editButton.setBackgroundResource(R.drawable.bg_admin_button_secondary);
        editButton.setBackgroundTintList(null);
        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(0, dp(48), 1.15f);
        editParams.setMargins(dp(6), 0, dp(6), 0);
        actions.addView(editButton, editParams);

        Button inventoryButton = new Button(this);
        inventoryButton.setText("Nhập kho");
        inventoryButton.setAllCaps(false);
        inventoryButton.setTextSize(13);
        inventoryButton.setTextColor(Color.WHITE);
        inventoryButton.setMinWidth(0);
        inventoryButton.setPadding(dp(2), 0, dp(2), 0);
        inventoryButton.setBackgroundResource(R.drawable.bg_admin_button);
        inventoryButton.setBackgroundTintList(null);
        actions.addView(inventoryButton, new LinearLayout.LayoutParams(0, dp(48), 1f));
        dialogContent.addView(actions, actionsParams);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogContent)
                .create();
        dialog.setOnShowListener(ignored -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                int width = Math.min(getResources().getDisplayMetrics().widthPixels - dp(32),
                        dp(440));
                dialog.getWindow().setLayout(width, -2);
            }
        });
        closeButton.setOnClickListener(v -> dialog.dismiss());
        editButton.setOnClickListener(v -> {
            dialog.dismiss();
            product(document);
        });
        inventoryButton.setOnClickListener(v -> {
            dialog.dismiss();
            nhapKho(document);
        });
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            int width = Math.min(getResources().getDisplayMetrics().widthPixels - dp(32),
                    dp(440));
            dialog.getWindow().setLayout(width, -2);
        }
    }

    private void addProductVariantCell(LinearLayout row, String text, float weight,
                                       int gravity, int textSize, int textColor, boolean bold) {
        TextView cell = adminText(text, textSize, textColor, bold);
        cell.setGravity(gravity | Gravity.CENTER_VERTICAL);
        cell.setMaxLines(1);
        cell.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(cell, new LinearLayout.LayoutParams(0, -2, weight));
    }

    private void showInventoryProductActions(SupaDocument product) {
        new AlertDialog.Builder(this)
                .setTitle(SupabaseStore.str(product.getData(), "name"))
                .setItems(new String[]{"Chi tiết size / màu", "Nhập kho", "Sửa thông tin sản phẩm"}, (dialog, which) -> {
                    if (which == 0) showProductDetails(product);
                    else if (which == 1) nhapKho(product);
                    else product(product);
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void nhapKho(SupaDocument product) {
        Map<String, Object> data = product.getData();
        List<InventoryVariant> variants = inventoryVariants(data);
        if (variants.isEmpty()) {
            SupabaseStore.message("Không tải được danh sách biến thể size/màu của sản phẩm. Hãy tải lại tồn kho.");
            return;
        }

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), dp(8));
        TextView currentStock = new TextView(this);
        int currentTotal = 0;
        for (InventoryVariant variant : variants) currentTotal += variant.stock;
        final int existingTotalStock = currentTotal;
        currentStock.setText("Tổng tồn hiện tại: " + currentTotal);
        form.addView(currentStock);

        TextView variantLabel = new TextView(this);
        variantLabel.setText("Biến thể size / màu (chỉ các biến thể đang tồn tại)");
        form.addView(variantLabel);
        Spinner variantSpinner = new Spinner(this);
        ArrayAdapter<InventoryVariant> variantAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, variants);
        variantAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        variantSpinner.setAdapter(variantAdapter);
        form.addView(variantSpinner);
        EditText quantity = taoInput(form, "Số lượng nhập", "1");
        quantity.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        TextView errorView = new TextView(this);
        errorView.setTextColor(getColor(R.color.admin_danger));
        errorView.setVisibility(View.GONE);
        form.addView(errorView);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Nhập kho · " + SupabaseStore.str(data, "name"))
                .setView(form)
                .setPositiveButton("Nhập kho", null)
                .setNegativeButton("Hủy", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    int amount;
                    try {
                        amount = Integer.parseInt(quantity.getText().toString().trim());
                        if (amount <= 0) throw new NumberFormatException();
                    } catch (NumberFormatException e) {
                        quantity.setError("Nhập số lượng lớn hơn 0");
                        return;
                    }

                    InventoryVariant selected = variants.get(variantSpinner.getSelectedItemPosition());
                    Button submit = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                    submit.setEnabled(false);
                    Map<String, Object> update = SupabaseStore.map(
                            "id", product.getId(),
                            "name", SupabaseStore.str(data, "name"),
                            "categoryId", SupabaseStore.str(data, "categoryId"),
                            "description", SupabaseStore.str(data, "description"),
                            "price", SupabaseStore.num(data, "price"),
                            "listPrice", SupabaseStore.num(data, "originalPrice") > 0
                                    ? SupabaseStore.num(data, "originalPrice")
                                    : SupabaseStore.num(data, "price"),
                            "stock", existingTotalStock,
                            "lowStockThreshold", (int) SupabaseStore.num(data, "lowStockThreshold"),
                            "imageUrl", SupabaseStore.str(data, "imageUrl"),
                            "active", SupabaseStore.bool(data, "active"),
                            "stockAddition", amount,
                            "stockSize", selected.size,
                            "stockColor", selected.color);
                    errorView.setVisibility(View.GONE);
                    SupabaseStore.call("saveProduct", update)
                            .addOnCompleteListener(this, task -> {
                                if (!task.isSuccessful()) {
                                    submit.setEnabled(true);
                                    errorView.setText("Không xác nhận được thao tác nhập kho: "
                                            + (task.getException() == null
                                            ? "Vui lòng tải lại tồn kho trước khi thử lại."
                                            : task.getException().getLocalizedMessage()));
                                    errorView.setVisibility(View.VISIBLE);
                                    SupaDb.refreshAll();
                                    loadInventoryReport();
                                    return;
                                }
                                Map<String, Object> result = task.getResult();
                                Integer variantStock = result == null ? null
                                        : inventoryStockFromResponse(result.get("variantStock"),
                                        selected.size, selected.color);
                                int expectedVariantStock = selected.stock + amount;
                                int expectedTotalStock = existingTotalStock + amount;
                                boolean confirmed = result != null
                                        && result.get("stockAddition") instanceof Number
                                        && ((Number) result.get("stockAddition")).intValue() == amount
                                        && variantStock != null && variantStock == expectedVariantStock
                                        && result.get("stock") instanceof Number
                                        && ((Number) result.get("stock")).intValue() == expectedTotalStock;
                                if (!confirmed) {
                                    submit.setEnabled(true);
                                    errorView.setText("Máy chủ chưa trả đủ số liệu để xác nhận kết quả. "
                                            + "Tồn kho đang được tải lại; hãy kiểm tra trước khi thử lại.");
                                    errorView.setVisibility(View.VISIBLE);
                                    SupaDb.refreshAll();
                                    loadInventoryReport();
                                    return;
                                }
                                int confirmedTotalStock = ((Number) result.get("stock")).intValue();
                                dialog.dismiss();
                                SupabaseStore.message("Đã nhập thêm " + amount + " sản phẩm vào "
                                        + selected.size + " / " + selected.color
                                        + ". Tồn biến thể: " + variantStock
                                        + ", tổng tồn: " + confirmedTotalStock + ".");
                                SupaDb.refreshAll();
                                loadInventoryReport();
                            });
                }));
        dialog.show();
    }

    private List<InventoryVariant> inventoryVariants(Map<String, Object> productData) {
        List<InventoryVariant> variants = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Map<String, Object> row : SupabaseStore.rows(productData, "variantStocks")) {
            String size = SupabaseStore.str(row, "size").trim();
            String color = SupabaseStore.str(row, "color").trim();
            Object stockValue = row.get("stock");
            if (size.isEmpty() || color.isEmpty() || !(stockValue instanceof Number)) continue;
            String key = size + "\u0000" + color;
            if (seen.add(key)) {
                variants.add(new InventoryVariant(size, color, ((Number) stockValue).intValue()));
            }
        }
        return variants;
    }

    private Integer inventoryStockFromResponse(Object value, String expectedSize, String expectedColor) {
        if (value instanceof Number) {
            Number stock = (Number) value;
            double numericStock = stock.doubleValue();
            int integerStock = stock.intValue();
            return numericStock == integerStock ? integerStock : null;
        }
        if (!(value instanceof Map)) return null;
        @SuppressWarnings("unchecked")
        Map<String, Object> variant = (Map<String, Object>) value;
        if (!expectedSize.equals(SupabaseStore.str(variant, "size"))
                || !expectedColor.equals(SupabaseStore.str(variant, "color"))) return null;
        Object stock = variant.get("stock");
        return stock instanceof Number ? ((Number) stock).intValue() : null;
    }

    private static final class InventoryVariant {
        final String size;
        final String color;
        final int stock;

        InventoryVariant(String size, String color, int stock) {
            this.size = size;
            this.color = color;
            this.stock = stock;
        }

        @Override
        public String toString() {
            return size + " / " + color + " · tồn " + stock;
        }
    }

    private void moChiTietTheoSection(String currentSection, SupaDocument d, Map<String, Object> m) {
        switch (currentSection) {
            case "DanhMuc":
                category(d);
                break;
            case "DanhGia":
                showReviewDetails(d);
                break;
            case "ThongBao":
                new AlertDialog.Builder(this)
                        .setTitle(SupabaseStore.str(m, "title"))
                        .setMessage(SupabaseStore.str(m, "body"))
                        .setPositiveButton("Đóng", null)
                        .show();
                break;
            case "inventory":
                showInventoryProductActions(d);
                break;
            case "SanPham":
                product(d);
                break;
            case "MaGiamGia":
                voucher(d);
                break;
            case "TaiKhoan":
                user(d);
                break;
            case "YeuCauHoTro":
                startActivity(new Intent(this, ChatHoTroActivity.class).putExtra("TICKET_ID", d.getId()));
                break;
            case "HoaDon":
                startActivity(new Intent(this, HoaDonDonHangActivity.class).putExtra("MA_DON_HANG", d.getId()));
                break;
            default:
                startActivity(new Intent(this, ChiTietDonHangAdminActivity.class).putExtra("MA_DON_HANG", d.getId()));
                break;
        }
    }

    private void product(SupaDocument d) {
        Intent intent = new Intent(this, AdminProductEditorActivity.class);
        if (d != null) intent.putExtra(AdminProductEditorActivity.EXTRA_PRODUCT_ID, d.getId());
        startActivity(intent);
    }

    private void category(SupaDocument d) {
        Map<String, Object> m = d == null ? new HashMap<>() : d.getData();
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.VERTICAL);
        f.setPadding(32, 16, 32, 16);

        EditText name = taoInput(f, "Tên danh mục", SupabaseStore.str(m, "name"));
        EditText description = taoInput(f, "Mô tả", SupabaseStore.str(m, "description"));

        CheckBox active = new CheckBox(this);
        active.setText("Đang sử dụng");
        active.setChecked(d == null || SupabaseStore.bool(m, "active"));
        f.addView(active);

        final AlertDialog[] box = new AlertDialog[1];
        box[0] = new AlertDialog.Builder(this)
                .setTitle("Danh mục sản phẩm")
                .setView(f)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .show();

        box[0].getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Map<String, Object> data = SupabaseStore.map(
                    "name", name.getText().toString().trim(),
                    "description", description.getText().toString().trim(),
                    "active", active.isChecked()
            );
            if (d != null) data.put("id", d.getId());

            box[0].getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            SupabaseStore.call("saveCategory", data).addOnCompleteListener(this, t -> {
                box[0].getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                if (t.isSuccessful()) {
                    box[0].dismiss();
                } else {
                    SupabaseStore.error(t.getException());
                }
            });
        });
    }

    private void voucher(SupaDocument d) {
        Intent intent = new Intent(this, AdminVoucherEditorActivity.class);
        if (d != null) intent.putExtra(AdminVoucherEditorActivity.EXTRA_VOUCHER_CODE, d.getId());
        startActivityForResult(intent, REQUEST_VOUCHER_EDITOR);
    }

    private void notification() {
        SupabaseStore.db.collection("TaiKhoan").whereEqualTo("active", true).get().addOnSuccessListener(this, snapshot -> {
            List<String> ids = new ArrayList<>();
            List<String> namesList = new ArrayList<>();
            ids.add("");
            namesList.add("Tất cả tài khoản hoạt động");

            for (SupaDocument d : snapshot) {
                ids.add(d.getId());
                namesList.add(SupabaseStore.str(d.getData(), "name") + " — " + SupabaseStore.str(d.getData(), "email"));
            }

            LinearLayout f = new LinearLayout(this);
            f.setOrientation(LinearLayout.VERTICAL);
            f.setPadding(32, 16, 32, 16);

            EditText title = taoInput(f, "Tiêu đề", "");
            EditText body = taoInput(f, "Nội dung", "");

            TextView tvRecipientLabel = new TextView(this);
            tvRecipientLabel.setText("Người nhận");
            tvRecipientLabel.setTextSize(13);
            f.addView(tvRecipientLabel);

            Spinner recipient = new Spinner(this);
            recipient.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, namesList));
            f.addView(recipient);

            final String requestId = java.util.UUID.randomUUID().toString();
            final AlertDialog[] box = new AlertDialog[1];
            box[0] = new AlertDialog.Builder(this)
                    .setTitle("Gửi thông báo")
                    .setView(f)
                    .setPositiveButton("Gửi", null)
                    .setNegativeButton("Hủy", null)
                    .show();

            box[0].getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> confirm("Gửi thông báo tới " + namesList.get(recipient.getSelectedItemPosition()) + "?", () -> {
                box[0].getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                SupabaseStore.call("sendNotification", SupabaseStore.map(
                        "title", title.getText().toString().trim(),
                        "body", body.getText().toString().trim(),
                        "userId", ids.get(recipient.getSelectedItemPosition()),
                        "requestId", requestId
                )).addOnCompleteListener(this, t -> {
                    box[0].getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    if (t.isSuccessful()) {
                        box[0].dismiss();
                        SupabaseStore.message("Đã gửi thông báo.");
                    } else {
                        SupabaseStore.error(t.getException());
                    }
                });
            }));
        }).addOnFailureListener(SupabaseStore::error);
    }

    private void user(SupaDocument d) {
        Map<String, Object> m = d.getData();
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_admin_user_status, null, false);
        TextView name = content.findViewById(R.id.tv_admin_user_name);
        TextView email = content.findViewById(R.id.tv_admin_user_email);
        TextView phone = content.findViewById(R.id.tv_admin_user_phone);
        TextView technicalToggle = content.findViewById(R.id.tv_admin_user_technical_toggle);
        TextView uid = content.findViewById(R.id.tv_admin_user_uid);
        TextView orderSummary = content.findViewById(R.id.tv_admin_user_order_summary);
        Button viewOrders = content.findViewById(R.id.btn_admin_user_view_orders);
        SwitchCompat active = content.findViewById(R.id.switch_admin_user_active);
        SwitchCompat admin = content.findViewById(R.id.switch_admin_user_role);

        String accountName = SupabaseStore.str(m, "name");
        name.setText(accountName.isEmpty() ? "Tài khoản" : accountName);
        email.setText("Email: " + SupabaseStore.str(m, "email"));
        phone.setText("SĐT: " + SupabaseStore.str(m, "phone"));
        uid.setText("UID: " + d.getId());
        technicalToggle.setOnClickListener(v -> {
            boolean show = uid.getVisibility() != View.VISIBLE;
            uid.setVisibility(show ? View.VISIBLE : View.GONE);
            technicalToggle.setText(show ? "Thông tin kỹ thuật  −" : "Thông tin kỹ thuật  +");
        });
        active.setChecked(SupabaseStore.bool(m, "active"));
        admin.setChecked("admin".equals(SupabaseStore.str(m, "roleId")));

        List<SupaDocument> userOrders = new ArrayList<>();
        boolean[] ordersLoaded = {false};
        boolean[] ordersLoading = {false};
        Runnable showOrders = () -> showUserOrders(userOrders);
        viewOrders.setOnClickListener(v -> {
            if (ordersLoaded[0]) {
                showOrders.run();
            } else {
                loadUserOrderHistory(d.getId(), orderSummary, viewOrders, userOrders, ordersLoaded, ordersLoading);
            }
        });
        loadUserOrderHistory(d.getId(), orderSummary, viewOrders, userOrders, ordersLoaded, ordersLoading);

        final AlertDialog[] dlg = new AlertDialog[1];
        dlg[0] = new AlertDialog.Builder(this)
                .setView(content)
                .show();
        configureAdminDialogWindow(dlg[0], 0.86f, 600);
        Button cancelButton = content.findViewById(R.id.btn_admin_user_cancel);
        Button saveButton = content.findViewById(R.id.btn_admin_user_save);
        cancelButton.setBackgroundResource(R.drawable.bg_admin_dialog_secondary_button);
        cancelButton.setBackgroundTintList(null);
        cancelButton.setTextColor(getColor(R.color.admin_text_primary));
        saveButton.setBackgroundResource(R.drawable.bg_admin_dialog_primary_button);
        saveButton.setBackgroundTintList(null);
        saveButton.setTextColor(getColor(R.color.white));
        cancelButton.setOnClickListener(v -> dlg[0].dismiss());
        saveButton.setOnClickListener(v -> confirm("Áp dụng thay đổi tài khoản này?", () -> {
            saveButton.setEnabled(false);
            SupabaseStore.call("manageUser", SupabaseStore.map(
                    "uid", d.getId(),
                    "active", active.isChecked(),
                    "roleId", admin.isChecked() ? "admin" : "customer"
            )).addOnCompleteListener(this, t -> {
                saveButton.setEnabled(true);
                if (t.isSuccessful()) {
                    dlg[0].dismiss();
                    SupabaseStore.message("Đã cập nhật tài khoản.");
                } else {
                    SupabaseStore.error(t.getException());
                }
            });
        }));
    }

    private void loadUserOrderHistory(String uid, TextView summary, Button action,
                                      List<SupaDocument> orders, boolean[] loaded, boolean[] loading) {
        if (loading[0]) return;
        loading[0] = true;
        action.setEnabled(false);
        summary.setText("Đang tải lịch sử đơn hàng...");
        SupabaseStore.db.collection("DonHang").whereEqualTo("userId", uid).get()
                .addOnSuccessListener(this, result -> {
                    orders.clear();
                    orders.addAll(result.getDocuments());
                    double spent = 0;
                    for (SupaDocument order : result) {
                        if ("Đã giao".equals(order.getString("status"))
                                && "success".equals(order.getString("paymentStatus"))) {
                            spent += SupabaseStore.num(order.getData(), "total");
                        }
                    }
                    loaded[0] = true;
                    loading[0] = false;
                    summary.setText("Tổng số đơn: " + result.size() + "\nTổng đã chi: " + SanPham.formatGia(spent));
                    action.setText("Xem đơn hàng");
                    action.setEnabled(true);
                })
                .addOnFailureListener(this, error -> {
                    loading[0] = false;
                    summary.setText("Không tải được lịch sử đơn hàng.");
                    action.setText("Thử tải lại");
                    action.setEnabled(true);
                    SupabaseStore.error(error);
                });
    }

    private void showUserOrders(List<SupaDocument> orders) {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_admin_user_orders, null, false);
        LinearLayout orderList = content.findViewById(R.id.list_admin_user_orders);
        TextView empty = content.findViewById(R.id.tv_admin_user_orders_empty);
        if (orders.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            content.findViewById(R.id.scroll_admin_user_orders).setVisibility(View.GONE);
        } else {
            for (SupaDocument order : orders) {
                View row = LayoutInflater.from(this).inflate(R.layout.item_admin_user_order, orderList, false);
                TextView shortId = row.findViewById(R.id.tv_admin_order_short_id);
                TextView status = row.findViewById(R.id.tv_admin_order_status);
                String fullOrderId = order.getId();
                shortId.setText("Đơn #" + shortOrderId(fullOrderId));
                String orderStatus = order.getString("status");
                status.setText(orderStatus == null || orderStatus.trim().isEmpty() ? "Chưa cập nhật" : orderStatus);
                row.setOnClickListener(v -> startActivity(new Intent(this, ChiTietDonHangAdminActivity.class)
                        .putExtra("MA_DON_HANG", fullOrderId)));
                orderList.addView(row);
                if (order != orders.get(orders.size() - 1)) {
                    View divider = new View(this);
                    divider.setLayoutParams(new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
                    divider.setBackgroundColor(getColor(R.color.admin_border));
                    orderList.addView(divider);
                }
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this).setView(content).create();
        content.findViewById(R.id.btn_admin_user_orders_close).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
        configureAdminDialogWindow(dialog, 0.82f, 560);
    }

    private String shortOrderId(String orderId) {
        if (orderId == null || orderId.length() <= 16) return orderId == null ? "" : orderId;
        return orderId.substring(0, 7) + "…" + orderId.substring(orderId.length() - 6);
    }

    private void configureAdminDialogWindow(AlertDialog dialog, float screenHeightRatio, int maxHeightDp) {
        if (dialog.getWindow() == null) return;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int height = Math.min((int) (screenHeight * screenHeightRatio), dp(maxHeightDp));
        int width = Math.min(getResources().getDisplayMetrics().widthPixels - dp(32), dp(520));
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.getWindow().setLayout(width, height);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void report(long selectedStart, long selectedEnd) {
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT);
        TimeZone reportTimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        fmt.setTimeZone(reportTimeZone);
        fmt.setLenient(false);

        LinearLayout reportContainer = new LinearLayout(this);
        reportContainer.setOrientation(LinearLayout.VERTICAL);

        boolean openedFromOverview = selectedEnd > selectedStart;
        long now = System.currentTimeMillis();
        EditText start = taoInput(reportContainer, "Từ ngày (dd/MM/yyyy)",
                fmt.format(new Date(openedFromOverview ? selectedStart : now - 30L * 86400000)));
        EditText end = taoInput(reportContainer, "Đến ngày (dd/MM/yyyy)",
                fmt.format(new Date(openedFromOverview ? selectedEnd - 1 : now)));
        latestReportCsv = null;

        Button load = new Button(this);
        load.setText("Lập báo cáo doanh thu");
        load.setAllCaps(false);
        load.setBackgroundColor(0xFF111827);
        load.setTextColor(0xFFFFFFFF);
        reportContainer.addView(load);

        LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        result.setPadding(0, 16, 0, 0);
        reportContainer.addView(result);

        load.setOnClickListener(v -> {
            try {
                long a = fmt.parse(start.getText().toString().trim()).getTime();
                long endDate = fmt.parse(end.getText().toString().trim()).getTime();
                if (endDate < a) {
                    SupabaseStore.message("Ngày kết thúc phải bằng hoặc sau ngày bắt đầu.");
                    return;
                }
                Calendar endCalendar = Calendar.getInstance(reportTimeZone);
                endCalendar.setTimeInMillis(endDate);
                endCalendar.add(Calendar.DAY_OF_MONTH, 1);
                long b = endCalendar.getTimeInMillis();

                load.setEnabled(false);
                result.removeAllViews();
                result.addView(adminText("Đang tải báo cáo...", 14, 0xFF64748B, false));
                SupabaseStore.call("revenueReport", SupabaseStore.map("start", a, "end", b)).addOnCompleteListener(this, t -> {
                    load.setEnabled(true);
                    if (!"BaoCaoDoanhThu".equals(section) || !reportContainer.isAttachedToWindow()) return;
                    if (!t.isSuccessful() || t.getResult() == null) {
                        result.removeAllViews();
                        result.addView(adminText("Không thể tải báo cáo doanh thu.", 14, 0xFFDC2626, false));
                        Button retry = new Button(this);
                        retry.setText("Thử lại");
                        retry.setAllCaps(false);
                        result.addView(retry);
                        retry.setOnClickListener(v2 -> load.performClick());
                        if (t.getException() != null) SupabaseStore.error(t.getException());
                        return;
                    }
                    Map<String, Object> m = t.getResult();
                    result.removeAllViews();

                            LinearLayout kpis = new LinearLayout(this);
                            kpis.setOrientation(LinearLayout.HORIZONTAL);
                            result.addView(kpis);
                            addOverviewKpi(kpis, "Doanh thu", formatAdminMoney(SupabaseStore.num(m, "totalRevenue")),
                                    "Đơn đã giao và thanh toán", 0xFF4F46E5, true);
                            addOverviewKpi(kpis, "Đơn hàng", String.valueOf((int) SupabaseStore.num(m, "orders")),
                                    "Trong kỳ", 0xFF2563EB, false);

                    Map<String, Object> dayMap = new HashMap<>();
                    Object days = m.get("days");
                    if (days instanceof Map) {
                        @SuppressWarnings("unchecked") Map<String, Object> responseDays = (Map<String, Object>) days;
                        dayMap.putAll(responseDays);
                    }

                    List<String> chartDates = new ArrayList<>();
                    List<Double> chartRevenue = new ArrayList<>();
                    SimpleDateFormat apiDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
                    apiDateFormat.setTimeZone(reportTimeZone);
                    SimpleDateFormat chartDateFormat = new SimpleDateFormat("dd/MM", Locale.ROOT);
                    chartDateFormat.setTimeZone(reportTimeZone);
                    Calendar day = Calendar.getInstance(reportTimeZone);
                    day.setTimeInMillis(a);
                    while (day.getTimeInMillis() < b) {
                        String apiDate = apiDateFormat.format(day.getTime());
                        chartDates.add(chartDateFormat.format(day.getTime()));
                        Object revenue = dayMap.get(apiDate);
                        chartRevenue.add(revenue instanceof Number ? ((Number) revenue).doubleValue() : 0d);
                        day.add(Calendar.DAY_OF_MONTH, 1);
                    }

                    TextView chartTitle = adminText("Doanh thu theo ngày", 18, 0xFF1E293B, true);
                    chartTitle.setPadding(0, dp(18), 0, dp(8));
                    result.addView(chartTitle);
                    LinearLayout chartCard = createAdminCard();
                    result.addView(chartCard);

                    if (SupabaseStore.num(m, "totalRevenue") <= 0) {
                        TextView emptyMessage = new TextView(this);
                        emptyMessage.setText("Chưa có doanh thu trong khoảng thời gian này");
                        emptyMessage.setTextSize(14);
                        emptyMessage.setPadding(0, 0, 0, dp(8));
                        emptyMessage.setTextColor(0xFF64748B);
                        chartCard.addView(emptyMessage);
                    }

                    RevenueLineChart chart = new RevenueLineChart(this, chartDates, chartRevenue);
                    chartCard.addView(chart, new LinearLayout.LayoutParams(-1, dp(230)));

                    StringBuilder csv = new StringBuilder("Ngày,Doanh thu (VNĐ)\n");
                    SimpleDateFormat exportDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
                    exportDateFormat.setTimeZone(reportTimeZone);
                    Calendar exportDay = Calendar.getInstance(reportTimeZone);
                    exportDay.setTimeInMillis(a);
                    for (int i = 0; i < chartRevenue.size(); i++) {
                        csv.append(exportDateFormat.format(exportDay.getTime())).append(',')
                                .append((long) chartRevenue.get(i).doubleValue()).append('\n');
                        exportDay.add(Calendar.DAY_OF_MONTH, 1);
                    }
                    latestReportCsv = csv.toString();
                    Button export = new Button(this);
                    export.setText("Xuất CSV");
                    export.setAllCaps(false);
                    export.setBackgroundTintList(
                            android.content.res.ColorStateList.valueOf(0xFF166534)
                    );
                    export.setTextColor(0xFFFFFFFF);
                    result.addView(export);
                    export.setOnClickListener(exportView -> exportReportCsv());
                });
            } catch (Exception e) {
                SupabaseStore.message("Nhập ngày hợp lệ (dd/MM/yyyy).");
            }
        });

        khungDanhSachRowsAdmin.addView(reportContainer);
        if (openedFromOverview) load.performClick();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private String formatAdminMoney(double amount) {
        return String.format(Locale.getDefault(), "%,d ₫", Math.round(amount)).replace(',', '.');
    }

    private String formatDashboardMoney(double amount) {
        return String.format(Locale.US, "%,d đ", Math.round(amount)).replace(',', '.');
    }

    private void exportReportCsv() {
        if (TextUtils.isEmpty(latestReportCsv)) {
            SupabaseStore.message("Lập báo cáo trước khi xuất CSV.");
            return;
        }
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, "bao-cao-doanh-thu.csv");
        startActivityForResult(intent, REQUEST_EXPORT_CSV);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_VOUCHER_EDITOR) {
            if (resultCode == RESULT_OK && "MaGiamGia".equals(section)) openSection(section);
            return;
        }
        if (requestCode != REQUEST_EXPORT_CSV || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) {
            SupabaseStore.message("Không nhận được vị trí lưu tệp CSV.");
            return;
        }
        try (java.io.OutputStream output = getContentResolver().openOutputStream(uri)) {
            if (output == null) throw new java.io.IOException("Không thể mở tệp đích.");
            output.write(latestReportCsv.getBytes(StandardCharsets.UTF_8));
            SupabaseStore.message("Đã xuất báo cáo CSV.");
        } catch (java.io.IOException error) {
            SupabaseStore.error(error);
        }
    }

    private View createDailyRevenueChart(List<String> dates, List<Double> revenues) {
        int plotHeight = dp(190);
        int dateLabelHeight = dp(30);
        double maxRevenue = 0;
        for (double revenue : revenues) {
            maxRevenue = Math.max(maxRevenue, revenue);
        }
        double axisMaximum = maxRevenue > 0 ? maxRevenue * 1.1 : 10000;

        LinearLayout chart = new LinearLayout(this);
        chart.setOrientation(LinearLayout.HORIZONTAL);
        chart.setPadding(dp(4), dp(8), dp(4), dp(4));
        chart.setBackgroundColor(getColor(R.color.white));
        chart.setContentDescription("Biểu đồ cột doanh thu theo ngày, đơn vị Việt Nam đồng");

        LinearLayout axisColumn = new LinearLayout(this);
        axisColumn.setOrientation(LinearLayout.VERTICAL);
        axisColumn.setLayoutParams(new LinearLayout.LayoutParams(dp(82),
                plotHeight + dateLabelHeight));
        for (int tick = 4; tick >= 0; tick--) {
            TextView label = new TextView(this);
            label.setText(SanPham.formatGia(axisMaximum * tick / 4));
            label.setTextSize(9);
            label.setTextColor(getColor(R.color.mau_chu_phu));
            label.setGravity(android.view.Gravity.TOP | android.view.Gravity.END);
            label.setSingleLine(true);
            axisColumn.addView(label, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        }
        axisColumn.addView(new View(this), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dateLabelHeight));
        chart.addView(axisColumn);

        LinearLayout dataColumn = new LinearLayout(this);
        dataColumn.setOrientation(LinearLayout.VERTICAL);

        LinearLayout barRow = new LinearLayout(this);
        barRow.setOrientation(LinearLayout.HORIZONTAL);
        barRow.setGravity(android.view.Gravity.BOTTOM);
        LinearLayout.LayoutParams barRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, plotHeight);
        dataColumn.addView(barRow, 0, barRowParams);

        LinearLayout dateRow = new LinearLayout(this);
        dateRow.setOrientation(LinearLayout.HORIZONTAL);
        dateRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        dataColumn.addView(dateRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dateLabelHeight));

        for (int i = 0; i < dates.size(); i++) {
            double revenue = Math.max(0, revenues.get(i));
            int height = maxRevenue > 0
                    ? Math.max(dp(2), (int) (plotHeight * 0.88 * revenue / axisMaximum))
                    : dp(2);
            LinearLayout barColumn = new LinearLayout(this);
            barColumn.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams barColumnParams = new LinearLayout.LayoutParams(
                    dp(52), plotHeight);
            barRow.addView(barColumn, barColumnParams);

            View bar = new View(this);
            bar.setBackgroundColor(revenue > 0 ? 0xFF6750A4 : 0xFFC1B5F4);
            barColumn.addView(bar, new LinearLayout.LayoutParams(dp(22), height));

            TextView dateLabel = new TextView(this);
            dateLabel.setText(dates.get(i));
            dateLabel.setTextSize(9);
            dateLabel.setTextColor(getColor(R.color.mau_chu_phu));
            dateLabel.setGravity(android.view.Gravity.CENTER);
            dateLabel.setSingleLine(true);
            dateRow.addView(dateLabel, new LinearLayout.LayoutParams(dp(52),
                    dateLabelHeight));
        }
        chart.addView(dataColumn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                plotHeight + dateLabelHeight));
        return chart;
    }

    private EditText taoInput(LinearLayout container, String label, String value) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13);
        tv.setPadding(0, 8, 0, 2);
        container.addView(tv);

        EditText edt = new EditText(this);
        edt.setText(value);
        container.addView(edt);
        return edt;
    }

    private void confirm(String msg, Runnable action) {
        new AlertDialog.Builder(this)
                .setMessage(msg)
                .setPositiveButton("Đồng ý", (dialog, which) -> action.run())
                .setNegativeButton("Hủy", null)
                .show();
    }

    @Override
    protected void onCloudChanged() {
        if (!SupabaseStore.admin) {
            finish();
        } else if ("overview".equals(section)) {
            renderOverview();
        }
    }

    @Override
    protected void onDestroy() {
        if (subscription != null) subscription.remove();
        if (notificationSubscription != null) notificationSubscription.remove();
        stopSupportSubscriptions();
        super.onDestroy();
    }
}
