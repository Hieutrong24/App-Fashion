package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.gms.tasks.Task;
import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.CheckoutVoucherAdapter;
import com.example.ungdungbanthoitrang.adapter.GioHangAdapter;
import com.example.ungdungbanthoitrang.model.DiaChiItem;
import com.example.ungdungbanthoitrang.model.MucGioHang;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.model.VoucherItem;
import com.example.ungdungbanthoitrang.repository.QuanLyDatHangTam;
import com.example.ungdungbanthoitrang.repository.QuanLyGioHang;
import com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam;
import com.example.ungdungbanthoitrang.repository.QuanLyVoucher;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaHttp;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class XacNhanDonHangActivity extends DataActivity {

    private ImageButton btnQuayLaiXacNhan;
    private GioHangAdapter cartAdapter;
    private boolean quantityUpdatePending;
    private TextView tvTenNguoiNhan;
    private TextView tvSoDienThoaiNhan;
    private TextView tvDiaChiGiaoHang;
    private TextView btnSuaDiaChi;

    private RadioGroup rgPhuongThucVanChuyen;
    private RadioButton rbGiaoHangTieuChuan;
    private RadioButton rbGiaoHangNhanh;

    private RadioGroup rgPhuongThucThanhToan;
    private RadioButton rbThanhToanCod;
    private RadioButton rbThanhToanVnpay;

    private EditText edtMaVoucher;
    private Button btnApDungVoucher;
    private Button btnChonVoucher;
    private TextView tvThongTinVoucher;
    private TextView tvQuaTang;

    private RecyclerView dsSanPhamDatHang;

    private TextView tvTamTinhDonHang;
    private TextView tvPhiGiaoHang;
    private TextView tvGiamGiaDonHang;
    private TextView tvNhanGiamGia;
    private View nhomDongGiamGia;
    private TextView tvTongThanhToan;
    private Button btnXacNhanDatHang;

    private boolean submitting = false;
    private boolean pricesRefreshing;
    private boolean pricesReady;
    private boolean awaitingPriceConfirmation;
    private boolean updatingDeliverySelection;
    private int priceRefreshVersion;
    private List<MucGioHang> checkoutItems = new ArrayList<>();
    private Map<String, Object> currentQuote = new java.util.HashMap<>();
    private String appliedVoucherCode = "";
    private boolean notifyInvalidVoucher;
    private boolean vnpayAvailable;
    private boolean paymentCapabilitiesLoaded;
    private Map<String, Object> pendingOrder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_xac_nhan_don_hang);

        anhXaViews();
        String uid = SupabaseStore.auth.getUid();
        if (uid != null) {
            String saved = pendingOrderPreferences().getString("payload", "");
            if (!saved.isEmpty()) {
                try {
                    pendingOrder = SupaHttp.asMap(new JSONObject(saved));
                    showPendingOrder();
                } catch (JSONException error) {
                    pendingOrderPreferences().edit().remove("payload").apply();
                    SupabaseStore.message("Không đọc được yêu cầu đã lưu. Vui lòng kiểm tra danh sách đơn hàng.");
                }
            }
        }
        caiDatSuKien();
    }

    @Override
    protected void onResume() {
        super.onResume();
        taiKhaNangThanhToan();
        SupabaseStore.refreshAddresses().addOnCompleteListener(this, task -> {
            if (isFinishing() || isDestroyed()) return;
            if (!task.isSuccessful()) {
                SupabaseStore.error(task.getException());
                hienThiThongTin();
                return;
            }
            hienThiThongTin();
            refreshCartPrices();
        });
    }

    private void anhXaViews() {
        btnQuayLaiXacNhan = findViewById(R.id.btn_quay_lai_xac_nhan);
        tvTenNguoiNhan = findViewById(R.id.tv_ten_nguoi_nhan);
        tvSoDienThoaiNhan = findViewById(R.id.tv_so_dien_thoai_nhan);
        tvDiaChiGiaoHang = findViewById(R.id.tv_dia_chi_giao_hang);
        btnSuaDiaChi = findViewById(R.id.btn_sua_dia_chi);

        rgPhuongThucVanChuyen = findViewById(R.id.rg_phuong_thuc_van_chuyen);
        rbGiaoHangTieuChuan = findViewById(R.id.rb_giao_hang_tieu_chuan);
        rbGiaoHangNhanh = findViewById(R.id.rb_giao_hang_nhanh);

        rgPhuongThucThanhToan = findViewById(R.id.rg_phuong_thuc_thanh_toan);
        rbThanhToanCod = findViewById(R.id.rb_thanh_toan_cod);
        rbThanhToanVnpay = findViewById(R.id.rb_thanh_toan_vnpay);

        edtMaVoucher = findViewById(R.id.edt_ma_voucher);
        btnApDungVoucher = findViewById(R.id.btn_ap_dung_voucher);
        btnChonVoucher = findViewById(R.id.btn_chon_voucher_xac_nhan);
        tvThongTinVoucher = findViewById(R.id.tv_thong_tin_voucher);
        tvQuaTang = findViewById(R.id.tv_qua_tang_don_hang);

        dsSanPhamDatHang = findViewById(R.id.ds_san_pham_dat_hang);

        tvTamTinhDonHang = findViewById(R.id.tv_tam_tinh_don_hang);
        tvPhiGiaoHang = findViewById(R.id.tv_phi_giao_hang);
        tvGiamGiaDonHang = findViewById(R.id.tv_giam_gia_don_hang);
        tvNhanGiamGia = findViewById(R.id.tv_nhan_giam_gia_don_hang);
        nhomDongGiamGia = findViewById(R.id.nhom_dong_giam_gia);
        tvTongThanhToan = findViewById(R.id.tv_tong_thanh_toan);
        btnXacNhanDatHang = findViewById(R.id.btn_xac_nhan_dat_hang);
    }

    private void hienThiThongTin() {
        boolean hasExplicitSelection = QuanLyDatHangTam.isDiaChiDuocChonTuongMinh();
        DiaChiItem selectedAddress = hasExplicitSelection
                ? timDiaChi(QuanLyDatHangTam.getMaDiaChi()) : null;
        boolean removedSelection = hasExplicitSelection && selectedAddress == null;
        if (selectedAddress == null) {
            if (removedSelection) QuanLyDatHangTam.setMaDiaChi("");
            selectedAddress = diaChiMacDinh();
        }
        if (selectedAddress == null) {
            QuanLyDatHangTam.setTenNguoiNhan("");
            QuanLyDatHangTam.setSoDienThoaiNhan("");
            QuanLyDatHangTam.setDiaChiChiTiet("");
        } else {
            QuanLyDatHangTam.setTenNguoiNhan(selectedAddress.getTenNguoiNhan());
            QuanLyDatHangTam.setSoDienThoaiNhan(selectedAddress.getSoDienThoai());
            QuanLyDatHangTam.setDiaChiChiTiet(selectedAddress.getDiaChiChiTiet());
        }

        String ten = QuanLyDatHangTam.getTenNguoiNhan();
        String sdt = QuanLyDatHangTam.getSoDienThoaiNhan();
        String diaChi = QuanLyDatHangTam.getDiaChiChiTiet();
        tvTenNguoiNhan.setText(ten.isEmpty() ? "Chưa chọn người nhận" : ten);
        tvSoDienThoaiNhan.setText(sdt);
        tvDiaChiGiaoHang.setText(diaChi.isEmpty() ? "Vui lòng bấm 'Sửa' để chọn địa chỉ giao hàng." : diaChi);
        if (removedSelection) {
            Toast.makeText(this, selectedAddress == null
                    ? "Địa chỉ đã xóa. Vui lòng chọn lại địa chỉ giao hàng."
                    : "Địa chỉ đã xóa; đã chuyển sang địa chỉ mặc định.", Toast.LENGTH_LONG).show();
        }

        updatingDeliverySelection = true;
        if (QuanLyDatHangTam.getPhiVanChuyen() == 30000) {
            rbGiaoHangNhanh.setChecked(true);
        } else {
            rbGiaoHangTieuChuan.setChecked(true);
        }

        String pttt = QuanLyDatHangTam.getTenThanhToan();
        if ((!paymentCapabilitiesLoaded || vnpayAvailable)
                && pttt != null && pttt.contains("VNPAY")) {
            rbThanhToanVnpay.setChecked(true);
        } else {
            rbThanhToanCod.setChecked(true);
        }

        updatingDeliverySelection = false;
        checkoutItems = QuanLyGioHang.getDanhSachDaChonThanhToan();
        VoucherItem selectedVoucher = QuanLyVoucher.getVoucherDangChon();
        if (appliedVoucherCode.isEmpty() && selectedVoucher != null) {
            appliedVoucherCode = selectedVoucher.getMaGiamGia();
            edtMaVoucher.setText(appliedVoucherCode);
        }
        cartAdapter = new GioHangAdapter(checkoutItems, new GioHangAdapter.OnGioHangChangeListener() {
            @Override
            public void onCapNhatSoLuong(MucGioHang item, int soLuongMoi) {
                if (quantityUpdatePending) return;
                int position = QuanLyGioHang.getDanhSachGioHang().indexOf(item);
                if (position == -1) return;
                quantityUpdatePending = true;
                pricesReady = false;
                ++priceRefreshVersion;
                btnXacNhanDatHang.setEnabled(false);
                cartAdapter.setActionsEnabled(false);
                Task<Void> updateTask = QuanLyGioHang.capNhatSoLuong(position, soLuongMoi);
                updateTask.addOnCompleteListener(task -> runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    quantityUpdatePending = false;
                    if (task.isSuccessful() && soLuongMoi <= 0) checkoutItems.remove(item);
                    cartAdapter.setActionsEnabled(true);
                    cartAdapter.notifyDataSetChanged();
                    refreshCartPrices();
                }));
            }

            @Override
            public void onXoaItem(MucGioHang item) {
                onCapNhatSoLuong(item, 0);
            }

            @Override
            public void onSelectionChanged(MucGioHang item, boolean selected) {
            }
        }, false);
        dsSanPhamDatHang.setLayoutManager(new LinearLayoutManager(this));
        dsSanPhamDatHang.setAdapter(cartAdapter);
        cartAdapter.setActionsEnabled(pendingOrder == null && !quantityUpdatePending);

        double subtotal = 0;
        for (MucGioHang item : checkoutItems) subtotal += item.getTongGia();
        tvTamTinhDonHang.setText(SanPham.formatGia(subtotal));
        tvTongThanhToan.setText(SanPham.formatGia(subtotal));
        tvPhiGiaoHang.setText("Đang xác định");
        nhomDongGiamGia.setVisibility(View.GONE);
        tvThongTinVoucher.setVisibility(View.GONE);
        tvQuaTang.setVisibility(View.GONE);
    }

    private void taiKhaNangThanhToan() {
        rbThanhToanVnpay.setEnabled(false);
        SupabaseStore.storeCapabilities().addOnCompleteListener(this, task -> {
            if (isFinishing() || isDestroyed()) return;
            vnpayAvailable = task.isSuccessful()
                    && task.getResult() != null
                    && SupabaseStore.bool(task.getResult(), "vnpayEnabled");
            paymentCapabilitiesLoaded = true;
            rbThanhToanVnpay.setEnabled(vnpayAvailable && pendingOrder == null);
            if (!vnpayAvailable) {
                rbThanhToanCod.setChecked(true);
                QuanLyDatHangTam.setTenThanhToan("Thanh toán khi nhận hàng (COD)");
                rbThanhToanVnpay.setText(task.isSuccessful()
                        ? "Thanh toán qua cổng VNPay (hiện chưa khả dụng)"
                        : "Thanh toán qua cổng VNPay (không xác định được trạng thái)");
                if (!task.isSuccessful() && task.getException() != null) {
                    SupabaseStore.error(task.getException());
                }
            } else {
                rbThanhToanVnpay.setText("Thanh toán qua cổng VNPay");
                if (QuanLyDatHangTam.getTenThanhToan().contains("VNPAY")) {
                    rbThanhToanVnpay.setChecked(true);
                }
            }
        });
    }

    private void refreshCartPrices() {
        if (pendingOrder != null) {
            if (!submitting) showPendingOrder();
            return;
        }
        int requestVersion = ++priceRefreshVersion;
        awaitingPriceConfirmation = false;
        tvThongTinVoucher.setTextColor(getColor(R.color.mau_chinh));
        List<MucGioHang> cart = new ArrayList<>(checkoutItems);
        if (cart.isEmpty()) {
            pricesReady = false;
            pricesRefreshing = false;
            currentQuote.clear();
            tvTamTinhDonHang.setText(SanPham.formatGia(0));
            tvPhiGiaoHang.setText("Chưa xác định");
            tvGiamGiaDonHang.setText(SanPham.formatGia(0));
            tvTongThanhToan.setText(SanPham.formatGia(0));
            nhomDongGiamGia.setVisibility(View.GONE);
            tvQuaTang.setVisibility(View.GONE);
            tvThongTinVoucher.setText("Chưa có sản phẩm được chọn để thanh toán.");
            tvThongTinVoucher.setVisibility(View.VISIBLE);
            btnXacNhanDatHang.setEnabled(false);
            btnXacNhanDatHang.setAlpha(0.55f);
            btnXacNhanDatHang.setText("Chưa chọn sản phẩm");
            return;
        }

        pricesRefreshing = true;
        pricesReady = false;
        btnXacNhanDatHang.setEnabled(false);
        btnXacNhanDatHang.setAlpha(0.55f);
        btnXacNhanDatHang.setText("Đang cập nhật giá...");
        tvThongTinVoucher.setText("Đang kiểm tra giá, ưu đãi và phí giao hàng...");
        tvThongTinVoucher.setVisibility(View.VISIBLE);

        String shippingCode = QuanLyDatHangTam.getPhiVanChuyen() == 30000 ? "express" : "standard";
        Map<String, Object> payload = SupabaseStore.map(
                "items", SupabaseStore.packItems(cart),
                "shippingCode", shippingCode,
                "voucher", appliedVoucherCode, "includeStockIssues", true);
        SupabaseStore.call("previewCartPromotions", payload)
                .addOnCompleteListener(this, task -> {
                    if (requestVersion != priceRefreshVersion || isFinishing() || isDestroyed()) return;
                    pricesRefreshing = false;
                    if (!task.isSuccessful() || task.getResult() == null) {
                        pricesReady = false;
                        tvThongTinVoucher.setText("Chưa cập nhật được báo giá. Vui lòng thử lại.");
                        tvThongTinVoucher.setVisibility(View.VISIBLE);
                        btnXacNhanDatHang.setText("Thử cập nhật giá");
                        btnXacNhanDatHang.setEnabled(true);
                        btnXacNhanDatHang.setAlpha(1f);
                        if (task.getException() != null) SupabaseStore.error(task.getException());
                        return;
                    }
                    if (cartAdapter.setStockIssues(task.getResult())) {
                        pricesReady = false;
                        currentQuote.clear();
                        nhomDongGiamGia.setVisibility(View.GONE);
                        tvQuaTang.setVisibility(View.GONE);
                        tvPhiGiaoHang.setText("—");
                        tvTongThanhToan.setText("—");
                        tvThongTinVoucher.setText("Một số sản phẩm không đủ tồn kho. Hãy giảm số lượng hoặc xóa sản phẩm.");
                        tvThongTinVoucher.setVisibility(View.VISIBLE);
                        btnXacNhanDatHang.setText("Cần điều chỉnh số lượng");
                        return;
                    }
                    hienThiBaoGia(task.getResult(), cart);
                });
    }

    private void hienThiBaoGia(Map<String, Object> quote, List<MucGioHang> quotedItems) {
        currentQuote = new java.util.HashMap<>(quote);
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
        if (dsSanPhamDatHang.getAdapter() != null) {
            dsSanPhamDatHang.getAdapter().notifyDataSetChanged();
        }

        double subtotal = SupabaseStore.num(quote, "subtotal");
        double shipping = SupabaseStore.num(quote, "shipping");
        double discount = SupabaseStore.num(quote, "discount");
        double shippingDiscount = SupabaseStore.num(quote, "shippingDiscount");
        double totalSavings = discount + shippingDiscount;
        double total = SupabaseStore.num(quote, "total");
        tvTamTinhDonHang.setText(SanPham.formatGia(subtotal));
        tvPhiGiaoHang.setText(SupabaseStore.bool(quote, "shippingKnown")
                ? SanPham.formatGia(shipping + shippingDiscount) : "Chưa xác định");
        tvGiamGiaDonHang.setText("- " + SanPham.formatGia(totalSavings));
        tvTongThanhToan.setText(SanPham.formatGia(total));

        Map<String, Object> offer = nestedMap(quote, "offer");
        String offerName = SupabaseStore.str(offer, "name");
        if (totalSavings > 0) {
            String offerType = SupabaseStore.str(offer, "type");
            if ("VOUCHER".equals(offerType)) {
                tvNhanGiamGia.setText("Voucher: " + offerName);
            } else if ("FREE_SHIPPING".equals(offerType)) {
                tvNhanGiamGia.setText(offerName.isEmpty()
                        ? "Miễn phí vận chuyển" : "Miễn phí vận chuyển: " + offerName);
            } else {
                tvNhanGiamGia.setText(offerName.isEmpty() ? "Ưu đãi giỏ hàng" : "Ưu đãi: " + offerName);
            }
            nhomDongGiamGia.setVisibility(View.VISIBLE);
        } else {
            nhomDongGiamGia.setVisibility(View.GONE);
        }

        String voucherError = SupabaseStore.str(quote, "voucherError");
        Map<String, Object> voucher = nestedMap(quote, "voucher");
        if (!voucherError.isEmpty()) {
            String message = offerName.isEmpty() ? voucherError
                    : getString(R.string.checkout_voucher_error_with_offer, voucherError, offerName);
            tvThongTinVoucher.setTextColor(getColor(R.color.mau_do));
            tvThongTinVoucher.setText(message);
            tvThongTinVoucher.setVisibility(View.VISIBLE);
            if (notifyInvalidVoucher && getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)
                    && appliedVoucherCode.equals(edtMaVoucher.getText().toString().trim())) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.checkout_voucher_invalid_title)
                        .setMessage(message)
                        .setPositiveButton(R.string.dong_dialog, null)
                        .setNegativeButton(R.string.checkout_choose_another_voucher,
                                (dialog, which) -> loadVoucherOptions())
                        .show();
            }
        } else if (!appliedVoucherCode.isEmpty() && !voucher.isEmpty()) {
            tvThongTinVoucher.setTextColor(getColor(R.color.mau_chinh));
            tvThongTinVoucher.setText("Đã áp dụng " + SupabaseStore.str(voucher, "name")
                    + " (-" + SanPham.formatGia(SupabaseStore.num(voucher, "discount")) + ").");
            tvThongTinVoucher.setVisibility(View.VISIBLE);
        } else {
            tvThongTinVoucher.setVisibility(View.GONE);
        }
        notifyInvalidVoucher = false;

        List<Map<String, Object>> gifts = SupabaseStore.rows(quote, "gifts");
        if (!gifts.isEmpty()) {
            List<String> descriptions = new ArrayList<>();
            for (Map<String, Object> gift : gifts) {
                String description = SupabaseStore.str(gift, "name");
                String size = SupabaseStore.str(gift, "size");
                String color = SupabaseStore.str(gift, "color");
                if (!size.isEmpty()) description += " · " + size;
                if (!color.isEmpty()) description += " · " + color;
                description += " × " + (int) SupabaseStore.num(gift, "quantity");
                descriptions.add(description);
            }
            tvQuaTang.setText("Quà tặng: " + android.text.TextUtils.join(", ", descriptions));
            tvQuaTang.setVisibility(View.VISIBLE);
        } else {
            tvQuaTang.setVisibility(View.GONE);
        }

        pricesReady = SupabaseStore.bool(quote, "shippingKnown");
        pricesRefreshing = false;
        if (!pricesReady) {
            btnXacNhanDatHang.setText("Chưa xác định được phí giao hàng");
        } else if (awaitingPriceConfirmation) {
            btnXacNhanDatHang.setText("Xác nhận tổng tiền mới");
        } else {
            btnXacNhanDatHang.setText(R.string.xac_nhan_dat_hang);
        }
        btnXacNhanDatHang.setEnabled(pricesReady);
        btnXacNhanDatHang.setAlpha(pricesReady ? 1f : 0.55f);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> nestedMap(Map<String, Object> parent, String key) {
        Object value = parent.get(key);
        return value instanceof Map ? (Map<String, Object>) value : new java.util.HashMap<>();
    }

    private DiaChiItem timDiaChi(String id) {
        if (id == null || id.isEmpty()) return null;
        for (DiaChiItem item : QuanLyTaiKhoanTam.getDanhSachDiaChi()) {
            if (id.equals(item.getMaDiaChi())) return item;
        }
        return null;
    }

    private DiaChiItem diaChiMacDinh() {
        for (DiaChiItem item : QuanLyTaiKhoanTam.getDanhSachDiaChi()) {
            if (item.isMacDinh()) return item;
        }
        return null;
    }

    private void caiDatSuKien() {
        btnQuayLaiXacNhan.setOnClickListener(v -> finish());

        btnSuaDiaChi.setOnClickListener(v -> {
            Intent intent = new Intent(XacNhanDonHangActivity.this, DiaChiGiaoHangActivity.class);
            startActivity(intent);
        });

        rgPhuongThucVanChuyen.setOnCheckedChangeListener((group, checkedId) -> {
            if (updatingDeliverySelection) return;
            if (checkedId == R.id.rb_giao_hang_nhanh) {
                QuanLyDatHangTam.setPhiVanChuyen(30000);
                QuanLyDatHangTam.setTenVanChuyen("Giao hàng hỏa tốc / nhanh");
            } else {
                QuanLyDatHangTam.setPhiVanChuyen(15000);
                QuanLyDatHangTam.setTenVanChuyen("Giao hàng tiêu chuẩn");
            }
            refreshCartPrices();
        });

        rgPhuongThucThanhToan.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rb_thanh_toan_vnpay) {
                QuanLyDatHangTam.setTenThanhToan("Thanh toán qua cổng VNPay (VNPAY)");
            } else {
                QuanLyDatHangTam.setTenThanhToan("Thanh toán khi nhận hàng (COD)");
            }
        });

        btnApDungVoucher.setOnClickListener(v -> applyVoucher(edtMaVoucher.getText().toString().trim()));
        btnChonVoucher.setOnClickListener(v -> loadVoucherOptions());

        btnXacNhanDatHang.setOnClickListener(v -> {
            if (pendingOrder != null) {
                sendPendingOrder();
                return;
            }
            if (!pricesReady) {
                refreshCartPrices();
                return;
            }
            if (awaitingPriceConfirmation) {
                showChangedTotalConfirmation(
                        SupabaseStore.num(currentQuote, "previousTotal"),
                        SupabaseStore.num(currentQuote, "total"));
                return;
            }
            submit();
        });
    }

    private void loadVoucherOptions() {
        if (submitting || pendingOrder != null) return;

        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View content = getLayoutInflater().inflate(R.layout.sheet_checkout_vouchers, null, false);
        content.findViewById(R.id.btn_checkout_voucher_close).setOnClickListener(v -> sheet.dismiss());
        View remove = content.findViewById(R.id.btn_checkout_voucher_remove);
        remove.setVisibility(appliedVoucherCode.isEmpty() ? View.GONE : View.VISIBLE);
        remove.setOnClickListener(v -> {
            sheet.dismiss();
            applyVoucher("");
        });
        RecyclerView list = content.findViewById(R.id.rv_checkout_vouchers);
        list.setLayoutManager(new LinearLayoutManager(this));
        bindVoucherSubtotal(content);
        sheet.setContentView(content);
        int availableHeight = findViewById(android.R.id.content).getHeight();
        if (availableHeight > 0) sheet.getBehavior().setMaxHeight(Math.round(availableHeight * 0.84f));
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();

        fetchVoucherOptions(sheet, content, list);
    }

    private void fetchVoucherOptions(BottomSheetDialog sheet, View content, RecyclerView list) {
        View loading = content.findViewById(R.id.progress_checkout_vouchers);
        View retry = content.findViewById(R.id.btn_checkout_voucher_retry);
        View state = content.findViewById(R.id.checkout_voucher_state);
        TextView message = content.findViewById(R.id.tv_checkout_voucher_state);
        loading.setVisibility(View.VISIBLE);
        retry.setVisibility(View.GONE);
        message.setText(R.string.checkout_voucher_loading);
        SupabaseStore.loadAvailableVouchers().addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed() || !sheet.isShowing()) return;
            loading.setVisibility(View.GONE);
            if (!task.isSuccessful()) {
                message.setText(R.string.checkout_voucher_load_error);
                retry.setVisibility(View.VISIBLE);
                retry.setOnClickListener(v -> fetchVoucherOptions(sheet, content, list));
                return;
            }
            List<VoucherItem> vouchers = task.getResult();
            Double subtotal = bindVoucherSubtotal(content);
            if (vouchers.isEmpty()) {
                message.setText(R.string.checkout_no_available_vouchers);
                return;
            }
            String confirmedCode = pricesReady
                    ? SupabaseStore.str(nestedMap(currentQuote, "voucher"), "code") : "";
            list.setAdapter(new CheckoutVoucherAdapter(vouchers, subtotal, confirmedCode, code -> {
                sheet.dismiss();
                applyVoucher(code);
            }));
            state.setVisibility(View.GONE);
            list.setVisibility(View.VISIBLE);
        });
    }

    private Double bindVoucherSubtotal(View content) {
        Object amount = pricesReady ? currentQuote.get("subtotal") : null;
        Double subtotal = amount instanceof Number ? ((Number) amount).doubleValue() : null;
        content.findViewById(R.id.checkout_voucher_summary).setVisibility(
                subtotal != null || !appliedVoucherCode.isEmpty() ? View.VISIBLE : View.GONE);
        TextView label = content.findViewById(R.id.tv_checkout_voucher_subtotal);
        label.setText(subtotal == null ? "" : getString(R.string.checkout_voucher_subtotal, SanPham.formatGia(subtotal)));
        return subtotal;
    }

    private void applyVoucher(String code) {
        if (submitting || pendingOrder != null) return;
        appliedVoucherCode = code;
        notifyInvalidVoucher = !code.isEmpty();
        edtMaVoucher.setText(code);
        QuanLyVoucher.setVoucherDangChon(null);
        refreshCartPrices();
    }

    private void submit() {
        if (submitting || quantityUpdatePending) return;
        if (checkoutItems.isEmpty()) {
            SupabaseStore.message("Chưa chọn sản phẩm để thanh toán.");
            return;
        }
        if (!pricesReady) {
            refreshCartPrices();
            return;
        }
        if (awaitingPriceConfirmation) {
            showChangedTotalConfirmation(
                    SupabaseStore.num(currentQuote, "previousTotal"),
                    SupabaseStore.num(currentQuote, "total"));
            return;
        }
        if (SupabaseStore.auth.getUid() == null) return;

        DiaChiItem selectedAddress = QuanLyDatHangTam.isDiaChiDuocChonTuongMinh()
                ? timDiaChi(QuanLyDatHangTam.getMaDiaChi()) : diaChiMacDinh();
        if (selectedAddress == null) {
            Toast.makeText(this, "Vui lòng cập nhật đầy đủ địa chỉ giao hàng.", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, DiaChiGiaoHangActivity.class));
            return;
        }

        List<Map<String, Object>> items = new ArrayList<>();
        for (MucGioHang item : checkoutItems) {
            items.add(SupabaseStore.map("productId", item.getSanPham().getId(),
                    "size", item.getKichCo(), "color", item.getMauSac(), "quantity", item.getSoLuong()));
        }
        double expectedTotal = SupabaseStore.num(currentQuote, "total");
        Map<String, Object> data = SupabaseStore.map(
                "items", items,
                "addressId", selectedAddress.getMaDiaChi(),
                "shippingCode", QuanLyDatHangTam.getPhiVanChuyen() == 30000 ? "express" : "standard",
                "paymentMethod", QuanLyDatHangTam.getTenThanhToan().contains("VNPAY") ? "VNPAY" : "COD",
                "voucher", appliedVoucherCode,
                "requestId", UUID.randomUUID().toString(),
                "expectedTotal", expectedTotal,
                "cartRevision", SupabaseStore.cartRevision()
        );
        if (!pendingOrderPreferences().edit().putString("payload", new JSONObject(data).toString()).commit()) {
            SupabaseStore.message("Không thể lưu yêu cầu đặt hàng. Vui lòng thử lại.");
            return;
        }
        pendingOrder = data;
        sendPendingOrder();
    }

    private SharedPreferences pendingOrderPreferences() {
        return pendingOrderPreferences(this);
    }

    private static SharedPreferences pendingOrderPreferences(Context context) {
        return context.getSharedPreferences("atomic_order_" + SupabaseStore.auth.getUid(), MODE_PRIVATE);
    }

    static boolean hasPendingOrder(Context context) {
        return SupabaseStore.auth.getUid() != null && pendingOrderPreferences(context).contains("payload");
    }

    private void setCheckoutInputsEnabled(boolean enabled) {
        btnSuaDiaChi.setEnabled(enabled);
        rbGiaoHangNhanh.setEnabled(enabled);
        rbGiaoHangTieuChuan.setEnabled(enabled);
        rbThanhToanCod.setEnabled(enabled);
        rbThanhToanVnpay.setEnabled(enabled && vnpayAvailable);
        edtMaVoucher.setEnabled(enabled);
        btnApDungVoucher.setEnabled(enabled);
        btnChonVoucher.setEnabled(enabled);
        if (cartAdapter != null) cartAdapter.setActionsEnabled(enabled && !quantityUpdatePending);
    }

    private void showPendingOrder() {
        setCheckoutInputsEnabled(false);
        btnXacNhanDatHang.setText("Thử xác nhận lại đơn");
        btnXacNhanDatHang.setEnabled(true);
        btnXacNhanDatHang.setAlpha(1f);
    }

    private void sendPendingOrder() {
        if (submitting || pendingOrder == null) return;
        Map<String, Object> data = pendingOrder;
        SharedPreferences prefs = pendingOrderPreferences();
        String savedPayload = prefs.getString("payload", "");
        ++priceRefreshVersion;
        submitting = true;
        setCheckoutInputsEnabled(false);
        btnXacNhanDatHang.setEnabled(false);
        btnXacNhanDatHang.setText("Đang xác nhận...");

        Task<Map<String, Object>> task = SupabaseStore.commitCartOrder(data);
        task.addOnSuccessListener(result -> {
            if (SupabaseStore.bool(result, "rejected") || SupabaseStore.bool(result, "requiresConfirmation")
                    || !SupabaseStore.str(result, "orderId").isEmpty()) {
                if (savedPayload.equals(prefs.getString("payload", ""))) prefs.edit().remove("payload").apply();
            }
        });
        task.addOnCompleteListener(this, t -> {
            submitting = false;
            if (!t.isSuccessful()) {
                showPendingOrder();
                SupabaseStore.message("Chưa xác định được kết quả. Bấm Thử xác nhận lại đơn để kiểm tra cùng yêu cầu.");
                return;
            }
            Map<String, Object> result = t.getResult();
            if (SupabaseStore.bool(result, "rejected")) {
                pendingOrder = null;
                setCheckoutInputsEnabled(true);
                SupabaseStore.message(SupabaseStore.str(result, "message"));
                if (SupabaseStore.bool(result, "cartConflict")) {
                    new AlertDialog.Builder(this)
                            .setMessage("Giỏ hàng đã thay đổi. Quay lại giỏ hàng để tải phiên bản mới nhất.")
                            .setPositiveButton("Về giỏ hàng", (dialog, which) -> finish())
                            .setOnCancelListener(dialog -> finish())
                            .show();
                } else {
                    refreshCartPrices();
                }
                return;
            }
            if (SupabaseStore.bool(result, "requiresConfirmation")) {
                pendingOrder = null;
                setCheckoutInputsEnabled(true);
                awaitingPriceConfirmation = true;
                hienThiBaoGia(result, checkoutItems);
                showChangedTotalConfirmation(SupabaseStore.num(data, "expectedTotal"), SupabaseStore.num(result, "total"));
                return;
            }

            String id = SupabaseStore.str(result, "orderId");
            if (id.isEmpty()) {
                showPendingOrder();
                SupabaseStore.message("Máy chủ chưa trả về mã đơn hàng. Vui lòng kiểm tra đơn trước khi thử lại.");
                return;
            }
            pendingOrder = null;
            QuanLyDatHangTam.setMaDonHengDaDat(id);
            QuanLyVoucher.setVoucherDangChon(null);
            SupabaseStore.message("Đặt hàng thành công.");
            Intent intent = new Intent(this, ChiTietDonHangActivity.class);
            intent.putExtra("MA_DON_HANG", id);
            if ("VNPAY".equals(SupabaseStore.str(data, "paymentMethod"))) {
                intent.putExtra("AUTO_PAY_VNPAY", true);
            }
            startActivity(intent);
            finish();
        });
    }

    private void showChangedTotalConfirmation(double previousTotal, double newTotal) {
        new AlertDialog.Builder(this)
                .setTitle("Tổng tiền đã thay đổi")
                .setMessage("Tổng tiền mới là " + SanPham.formatGia(newTotal)
                        + (previousTotal == newTotal ? "." : " thay vì "
                        + SanPham.formatGia(previousTotal) + "."))
                .setNegativeButton("Chưa xác nhận", null)
                .setPositiveButton("Xác nhận giá mới", (dialog, which) -> {
                    awaitingPriceConfirmation = false;
                    submit();
                })
                .show();
    }
}
