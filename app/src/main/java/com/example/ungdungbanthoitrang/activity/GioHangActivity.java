package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.GioHangAdapter;
import com.example.ungdungbanthoitrang.model.MucGioHang;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.QuanLyGioHang;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class GioHangActivity extends DataActivity {
    private ImageButton btnQuayLaiGioHang;
    private RecyclerView dsSanPhamGioHang;
    private LinearLayout khungGioHangTrong;
    private LinearLayout khungTongTienThanhToan;
    private LinearLayout nhomUuDai;
    private CheckBox checkboxChonTatCa;
    private TextView tvTamTinh;
    private TextView tvTongTien;
    private TextView tvTenUuDai;
    private TextView tvTienGiam;
    private TextView tvGoiY;
    private TextView tvTrangThaiUuDai;
    private Button btnThanhToan;

    private GioHangAdapter adapter;
    private List<MucGioHang> listGioHang;
    private long quoteRequestVersion;
    private boolean updatingSelectAll;
    private boolean quoteReady;
    private boolean showingConflictDialog;
    private boolean conflictPromptDeferred;
    private boolean quantityUpdatePending;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gio_hang);
        anhXaViews();
        caiDatDanhSach();
        caiDatSuKien();
        capNhatTongTienAndTrangThai();
    }

    private void anhXaViews() {
        btnQuayLaiGioHang = findViewById(R.id.btn_quay_lai_gio_hang);
        dsSanPhamGioHang = findViewById(R.id.ds_san_pham_gio_hang);
        khungGioHangTrong = findViewById(R.id.khung_gio_hang_trong);
        khungTongTienThanhToan = findViewById(R.id.khung_tong_tien_thanh_toan);
        nhomUuDai = findViewById(R.id.nhom_uu_dai_gio_hang);
        checkboxChonTatCa = findViewById(R.id.checkbox_chon_tat_ca_gio_hang);
        tvTamTinh = findViewById(R.id.tv_tam_tinh);
        tvTongTien = findViewById(R.id.tv_tong_tien);
        tvTenUuDai = findViewById(R.id.tv_ten_uu_dai_gio_hang);
        tvTienGiam = findViewById(R.id.tv_tien_giam_uu_dai_gio_hang);
        tvGoiY = findViewById(R.id.tv_goi_y_uu_dai_gio_hang);
        tvTrangThaiUuDai = findViewById(R.id.tv_trang_thai_uu_dai_gio_hang);
        btnThanhToan = findViewById(R.id.btn_thanh_toan);
        com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien
                .apDungCheckboxGioHang(checkboxChonTatCa);
    }

    private void caiDatDanhSach() {
        listGioHang = QuanLyGioHang.getDanhSachGioHang();
        adapter = new GioHangAdapter(listGioHang, new GioHangAdapter.OnGioHangChangeListener() {
            @Override
            public void onCapNhatSoLuong(MucGioHang item, int soLuongMoi) {
                if (quantityUpdatePending) return;
                int position = listGioHang.indexOf(item);
                if (position == -1) return;
                quantityUpdatePending = true;
                quoteReady = false;
                ++quoteRequestVersion;
                adapter.setActionsEnabled(false);
                Task<Void> updateTask = QuanLyGioHang.capNhatSoLuong(position, soLuongMoi);
                adapter.notifyDataSetChanged();
                capNhatTongTienAndTrangThai();
                updateTask.addOnCompleteListener(task -> runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    quantityUpdatePending = false;
                    adapter.setActionsEnabled(true);
                    adapter.notifyDataSetChanged();
                    capNhatTongTienAndTrangThai();
                    refreshCartQuote();
                    if (task.isSuccessful() && soLuongMoi == 0) {
                        SupabaseStore.message("Đã xóa sản phẩm khỏi giỏ hàng.");
                    }
                }));
            }

            @Override
            public void onXoaItem(MucGioHang item) {
                onCapNhatSoLuong(item, 0);
            }

            @Override
            public void onSelectionChanged(MucGioHang item, boolean selected) {
                updateSelectAllCheckbox();
                renderLocalSubtotal();
                refreshCartQuote();
            }
        }, true);

        dsSanPhamGioHang.setLayoutManager(new LinearLayoutManager(this));
        dsSanPhamGioHang.setAdapter(adapter);
    }

    private void capNhatTongTienAndTrangThai() {
        boolean empty = listGioHang == null || listGioHang.isEmpty();
        dsSanPhamGioHang.setVisibility(empty ? View.GONE : View.VISIBLE);
        findViewById(R.id.khung_chon_tat_ca_gio_hang).setVisibility(empty ? View.GONE : View.VISIBLE);
        khungTongTienThanhToan.setVisibility(empty && !XacNhanDonHangActivity.hasPendingOrder(this) ? View.GONE : View.VISIBLE);
        khungGioHangTrong.setVisibility(empty ? View.VISIBLE : View.GONE);

        updateSelectAllCheckbox();
        renderLocalSubtotal();
        updateCheckoutButton();
    }

    private void renderLocalSubtotal() {
        double subtotal = QuanLyGioHang.tinhTongTienDaChon();
        tvTamTinh.setText(SanPham.formatGia(subtotal));
        if (!quoteReady) tvTongTien.setText(SanPham.formatGia(subtotal));
    }

    private void updateSelectAllCheckbox() {
        if (checkboxChonTatCa == null) return;
        List<MucGioHang> items = QuanLyGioHang.getDanhSachGioHang();
        boolean allSelected = !items.isEmpty();
        for (MucGioHang item : items) allSelected &= item.isSelectedForCheckout();
        updatingSelectAll = true;
        checkboxChonTatCa.setChecked(allSelected);
        updatingSelectAll = false;
    }

    private void caiDatSuKien() {
        btnQuayLaiGioHang.setOnClickListener(v -> finish());
        btnThanhToan.setOnClickListener(v -> {
            if (XacNhanDonHangActivity.hasPendingOrder(this)) {
                startActivity(new Intent(this, XacNhanDonHangActivity.class));
                return;
            }
            if (!quoteReady || QuanLyGioHang.getDanhSachDaChonThanhToan().isEmpty()) return;
            startActivity(new Intent(this, DiaChiGiaoHangActivity.class));
        });
        checkboxChonTatCa.setOnCheckedChangeListener((button, checked) -> {
            if (updatingSelectAll) return;
            for (MucGioHang item : QuanLyGioHang.getDanhSachGioHang()) {
                item.setSelectedForCheckout(checked);
            }
            adapter.notifyDataSetChanged();
            capNhatTongTienAndTrangThai();
            refreshCartQuote();
        });
        tvTrangThaiUuDai.setOnClickListener(v -> refreshCartQuote());
    }

    private void refreshCartQuote() {
        long requestVersion = ++quoteRequestVersion;
        List<MucGioHang> selectedItems = QuanLyGioHang.getDanhSachDaChonThanhToan();
        if (selectedItems.isEmpty()) {
            quoteReady = false;
            nhomUuDai.setVisibility(View.GONE);
            tvGoiY.setVisibility(View.GONE);
            tvTrangThaiUuDai.setVisibility(View.GONE);
            tvTongTien.setText(SanPham.formatGia(0));
            updateCheckoutButton();
            return;
        }

        quoteReady = false;
        renderLocalSubtotal();
        tvTrangThaiUuDai.setText("Đang cập nhật giá và ưu đãi...");
        tvTrangThaiUuDai.setVisibility(View.VISIBLE);
        tvTrangThaiUuDai.setClickable(false);
        updateCheckoutButton();

        Map<String, Object> payload = SupabaseStore.map(
                "items", SupabaseStore.packItems(selectedItems), "includeStockIssues", true);
        SupabaseStore.call("previewCartPromotions", payload)
                .addOnCompleteListener(this, task -> {
                    if (requestVersion != quoteRequestVersion || isFinishing() || isDestroyed()) return;
                    if (!task.isSuccessful() || task.getResult() == null) {
                        quoteReady = false;
                        nhomUuDai.setVisibility(View.GONE);
                        tvGoiY.setVisibility(View.GONE);
                        Exception error = task.getException();
                        boolean unsupportedAction = error != null
                                && error.getMessage() != null
                                && error.getMessage().contains(
                                "Chức năng chưa hỗ trợ: previewCartPromotions");
                        tvTrangThaiUuDai.setText(unsupportedAction
                                ? "Máy chủ chưa bật báo giá giỏ hàng. Cần cập nhật migration và Edge Function store; chạm để thử lại."
                                : "Chưa cập nhật được giá. Chạm để thử lại.");
                        tvTrangThaiUuDai.setVisibility(View.VISIBLE);
                        tvTrangThaiUuDai.setClickable(true);
                        updateCheckoutButton();
                        if (unsupportedAction) {
                            SupabaseStore.message("Cần áp dụng migration cart promotions và triển khai lại Edge Function store trên Supabase.");
                        } else if (error != null) {
                            SupabaseStore.error(error);
                        }
                        return;
                    }
                    if (adapter.setStockIssues(task.getResult())) {
                        nhomUuDai.setVisibility(View.GONE);
                        tvGoiY.setVisibility(View.GONE);
                        tvTongTien.setText("—");
                        tvTrangThaiUuDai.setText("Một số sản phẩm không đủ tồn kho. Hãy giảm số lượng, bỏ chọn hoặc xóa sản phẩm.");
                        tvTrangThaiUuDai.setVisibility(View.VISIBLE);
                        updateCheckoutButton();
                        return;
                    }
                    applyQuote(task.getResult(), selectedItems);
                });
    }

    @Override
    protected void onCloudChanged() {
        runOnUiThread(() -> {
            if (adapter != null) {
                adapter.notifyDataSetChanged();
                capNhatTongTienAndTrangThai();
            }
        });
        hienThiXungDotNeuCan();
    }

    private void hienThiXungDotNeuCan() {
        if (!SupabaseStore.hasStateConflict() || showingConflictDialog
                || conflictPromptDeferred || isFinishing() || isDestroyed()) return;
        runOnUiThread(() -> {
            if (!SupabaseStore.hasStateConflict() || showingConflictDialog
                    || conflictPromptDeferred || isFinishing() || isDestroyed()) return;
            showingConflictDialog = true;
            new AlertDialog.Builder(this)
                    .setTitle("Giỏ hàng đã thay đổi")
                    .setMessage("Giỏ hàng trên thiết bị khác đã được cập nhật. Tải phiên bản mới nhất về máy này? Các thay đổi chưa đồng bộ trên máy này sẽ bị thay thế.")
                    .setNegativeButton("Để sau", (dialog, which) -> {
                        showingConflictDialog = false;
                        conflictPromptDeferred = true;
                    })
                    .setPositiveButton("Tải giỏ hàng", (dialog, which) -> {
                        SupabaseStore.reloadStateAfterConflict().addOnCompleteListener(this, task -> {
                            showingConflictDialog = false;
                            if (!task.isSuccessful()) {
                                SupabaseStore.error(task.getException());
                                hienThiXungDotNeuCan();
                                return;
                            }
                            adapter.notifyDataSetChanged();
                            capNhatTongTienAndTrangThai();
                            refreshCartQuote();
                            SupabaseStore.message("Đã tải lại giỏ hàng mới nhất.");
                        });
                    })
                    .setOnCancelListener(dialog -> showingConflictDialog = false)
                    .show();
        });
    }

    private void applyQuote(Map<String, Object> quote, List<MucGioHang> quotedItems) {
        for (Map<String, Object> line : SupabaseStore.rows(quote, "lines")) {
            String productId = SupabaseStore.str(line, "productId");
            String size = SupabaseStore.str(line, "size");
            String color = SupabaseStore.str(line, "color");
            for (MucGioHang item : quotedItems) {
                if (productId.equals(item.getSanPham().getId())
                        && size.equals(item.getKichCo())
                        && color.equals(item.getMauSac())) {
                    item.setPrices(SupabaseStore.num(line, "price"),
                            SupabaseStore.num(line, "originalPrice"));
                    break;
                }
            }
        }
        adapter.notifyDataSetChanged();

        double subtotal = SupabaseStore.num(quote, "subtotal");
        double discount = SupabaseStore.num(quote, "discount");
        double total = SupabaseStore.num(quote, "total");
        tvTamTinh.setText(SanPham.formatGia(subtotal));
        tvTongTien.setText(SanPham.formatGia(total));

        Map<String, Object> offer = nestedMap(quote, "offer");
        if (discount > 0 && !offer.isEmpty()) {
            String name = SupabaseStore.str(offer, "name");
            tvTenUuDai.setText(name.isEmpty() ? "Ưu đãi giỏ hàng" : "Ưu đãi: " + name);
            tvTienGiam.setText("-" + SanPham.formatGia(discount));
            nhomUuDai.setVisibility(View.VISIBLE);
        } else {
            nhomUuDai.setVisibility(View.GONE);
        }

        Map<String, Object> suggestion = nestedMap(quote, "suggestion");
        double amountNeeded = SupabaseStore.num(suggestion, "amountNeeded");
        if (!suggestion.isEmpty() && amountNeeded > 0) {
            tvGoiY.setText("Mua thêm " + SanPham.formatGia(amountNeeded) + " để được giảm "
                    + SanPham.formatGia(SupabaseStore.num(suggestion, "discount"))
                    + (SupabaseStore.str(suggestion, "name").isEmpty()
                    ? "" : " với " + SupabaseStore.str(suggestion, "name")));
            tvGoiY.setVisibility(View.VISIBLE);
        } else {
            tvGoiY.setVisibility(View.GONE);
        }

        String message = SupabaseStore.str(quote, "voucherError");
        if (!message.isEmpty()) {
            tvTrangThaiUuDai.setText(message + " Đang giữ ưu đãi giỏ hàng nếu có.");
            tvTrangThaiUuDai.setVisibility(View.VISIBLE);
        } else {
            tvTrangThaiUuDai.setVisibility(View.GONE);
        }
        tvTrangThaiUuDai.setClickable(false);
        quoteReady = true;
        updateCheckoutButton();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> nestedMap(Map<String, Object> parent, String key) {
        Object value = parent.get(key);
        return value instanceof Map ? (Map<String, Object>) value : new java.util.HashMap<>();
    }

    private void updateCheckoutButton() {
        boolean pending = XacNhanDonHangActivity.hasPendingOrder(this);
        boolean hasSelection = !QuanLyGioHang.getDanhSachDaChonThanhToan().isEmpty();
        btnThanhToan.setText(pending ? "Kiểm tra đơn đang chờ xác nhận" : getString(R.string.thanh_toan));
        btnThanhToan.setEnabled(!quantityUpdatePending && (pending || hasSelection && quoteReady));
        btnThanhToan.setAlpha(btnThanhToan.isEnabled() ? 1f : 0.55f);
    }

    @Override
    protected void onResume() {
        super.onResume();
        conflictPromptDeferred = false;
        hienThiXungDotNeuCan();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
            capNhatTongTienAndTrangThai();
            refreshCartQuote();
        }
    }

}
