package com.example.ungdungbanthoitrang.activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.GioHangAdapter;
import com.example.ungdungbanthoitrang.model.MucGioHang;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaSubscription;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OrderDetailsActivity extends DataActivity {

    private SupaSubscription listener;
    private String id;

    private ImageButton btnQuayLai;
    private TextView tvMaDonHang;
    private TextView tvTrangThaiDon;
    private TextView tvNgayDatHang;
    private TextView tvThongTinNguoiNhan;

    private RecyclerView dsSanPhamTrongDon;

    private TextView tvTienHangDon;
    private TextView tvPhiVanChuyenDon;
    private TextView tvGiamGiaDon;
    private TextView tvGiamPhiShipDon;
    private View dongGiamPhiShipDon;
    private TextView tvTongTienDon;
    private TextView tvPhuongThucVaTrangThaiTt;

    private LinearLayout khungAdminCapNhat;
    private Spinner spTrangThaiAdmin;
    private Button btnCapNhatTrangThaiAdmin;
    private Button btnDoiSoatVnpay;

    private LinearLayout danhSachLichSuTrangThai;

    private Button btnHuyDonHang;
    private Button btnThanhToanVnpay;
    private Button btnDanhGiaSanPham;
    private Button btnXemHoaDon;

    private boolean submittingPayment = false;
    private boolean shouldAutoPay = false;
    private boolean autoPayTriggered = false;

    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private int pollCount = 0;
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) return;
            nhatKiemTraTrangThaiDon();
            pollCount++;
            if (pollCount < 3) {
                pollHandler.postDelayed(this, 4000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_don_hang);

        id = getIntent().getStringExtra("MA_DON_HANG");
        if (id == null || id.contains("/")) {
            finish();
            return;
        }

        if (getIntent().hasExtra("AUTO_PAY_VNPAY")) {
            shouldAutoPay = getIntent().getBooleanExtra("AUTO_PAY_VNPAY", false);
            getIntent().removeExtra("AUTO_PAY_VNPAY");
        }

        anhXaViews();
        caiDatSuKien();

        listener = SupabaseStore.db.collection("DonHang").document(id).addSnapshotListener((d, e) -> {
            if (e != null) {
                SupabaseStore.error(e);
                return;
            }
            if (d == null || !d.exists()) {
                Toast.makeText(this, "Không tìm thấy đơn hàng.", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            nhatKiemTraTrangThaiDon();
        });
    }

    private void nhatKiemTraTrangThaiDon() {
        SupabaseStore.hydrateOrder(id)
                .addOnSuccessListener(this, this::show)
                .addOnFailureListener(SupabaseStore::error);
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai_chi_tiet_don);
        if (SupabaseStore.admin) {
            ViewGroup.LayoutParams backButtonParams = btnQuayLai.getLayoutParams();
            int touchTargetSize = Math.round(48 * getResources().getDisplayMetrics().density);
            backButtonParams.width = touchTargetSize;
            backButtonParams.height = touchTargetSize;
            btnQuayLai.setLayoutParams(backButtonParams);
            btnQuayLai.setImageTintList(android.content.res.ColorStateList.valueOf(
                    getColor(R.color.admin_text_primary)));
        }
        tvMaDonHang = findViewById(R.id.tv_ma_don_hang);
        tvTrangThaiDon = findViewById(R.id.tv_trang_thai_don);
        tvNgayDatHang = findViewById(R.id.tv_ngay_dat_hang);
        tvThongTinNguoiNhan = findViewById(R.id.tv_thong_tin_nguoi_nhan);

        dsSanPhamTrongDon = findViewById(R.id.ds_san_pham_trong_don);

        tvTienHangDon = findViewById(R.id.tv_tien_hang_don);
        tvPhiVanChuyenDon = findViewById(R.id.tv_phi_van_chuyen_don);
        tvGiamGiaDon = findViewById(R.id.tv_giam_gia_don);
        tvGiamPhiShipDon = findViewById(R.id.tv_giam_phi_van_chuyen_don);
        dongGiamPhiShipDon = findViewById(R.id.dong_giam_phi_van_chuyen_don);
        tvTongTienDon = findViewById(R.id.tv_tong_tien_don);
        tvPhuongThucVaTrangThaiTt = findViewById(R.id.tv_phuong_thuc_va_trang_thai_tt);

        khungAdminCapNhat = findViewById(R.id.khung_admin_cap_nhat);
        spTrangThaiAdmin = findViewById(R.id.sp_trang_thai_admin);
        btnCapNhatTrangThaiAdmin = findViewById(R.id.btn_cap_nhat_trang_thai_admin);
        if (SupabaseStore.admin) {
            LinearLayout parent = (LinearLayout) khungAdminCapNhat.getParent();
            btnDoiSoatVnpay = new Button(this);
            btnDoiSoatVnpay.setText("Đối soát và hoàn tiền VNPay");
            btnDoiSoatVnpay.setAllCaps(false);
            btnDoiSoatVnpay.setVisibility(View.GONE);
            parent.addView(btnDoiSoatVnpay, parent.indexOfChild(khungAdminCapNhat) + 1);
            btnDoiSoatVnpay.setOnClickListener(v -> taiDoiSoatVnpay());
        }

        danhSachLichSuTrangThai = findViewById(R.id.danh_sach_lich_su_trang_thai);

        btnHuyDonHang = findViewById(R.id.btn_huy_don_hang);
        btnThanhToanVnpay = findViewById(R.id.btn_thanh_toan_vnpay);
        btnDanhGiaSanPham = findViewById(R.id.btn_danh_gia_san_pham);
        btnXemHoaDon = findViewById(R.id.btn_xem_hoa_don);
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        btnXemHoaDon.setOnClickListener(v -> {
            Intent intent = new Intent(this, HoaDonDonHangActivity.class);
            intent.putExtra("MA_DON_HANG", id);
            startActivity(intent);
        });
    }

    private void show(Map<String, Object> m) {
        String status = SupabaseStore.str(m, "status");
        String shortId = id.length() > 16 ? id.substring(0, 16) + "..." : id;
        tvMaDonHang.setText("Mã đơn: " + shortId);
        tvTrangThaiDon.setText(status);

        long createdAt = (long) SupabaseStore.num(m, "createdAt");
        if (createdAt > 0) {
            String ngayFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(createdAt));
            tvNgayDatHang.setText("Ngày đặt: " + ngayFormat);
        } else {
            tvNgayDatHang.setText("");
        }

        String recipient = SupabaseStore.str(m, "recipient");
        String phone = SupabaseStore.str(m, "phone");
        String address = SupabaseStore.str(m, "address");
        tvThongTinNguoiNhan.setText(recipient + " (" + phone + ")\n" + address);

        List<MucGioHang> items = SupabaseStore.items(SupabaseStore.rows(m, "items"));
        GioHangAdapter adapter = new GioHangAdapter(items, null);
        dsSanPhamTrongDon.setLayoutManager(new LinearLayoutManager(this));
        dsSanPhamTrongDon.setAdapter(adapter);

        double subtotal = SupabaseStore.num(m, "subtotal");
        double shipping = SupabaseStore.num(m, "shipping");
        double discount = SupabaseStore.num(m, "discount");
        double shippingDiscount = SupabaseStore.num(m, "shippingDiscount");
        double total = SupabaseStore.num(m, "total");

        tvTienHangDon.setText(SanPham.formatGia(subtotal));
        tvPhiVanChuyenDon.setText(SanPham.formatGia(shipping + shippingDiscount));
        tvGiamGiaDon.setText("- " + SanPham.formatGia(discount));
        tvGiamPhiShipDon.setText("- " + SanPham.formatGia(shippingDiscount));
        dongGiamPhiShipDon.setVisibility(shippingDiscount > 0 ? View.VISIBLE : View.GONE);
        tvTongTienDon.setText(SanPham.formatGia(total));

        String paymentMethod = SupabaseStore.str(m, "paymentMethod");
        String paymentStatus = SupabaseStore.str(m, "paymentStatus");

        String paymentStatusText;
        boolean paid = isPaid(paymentStatus);
        if (paid) {
            paymentStatusText = "Đã thanh toán";
        } else if ("refunded".equals(paymentStatus) || "DA_HOAN_TIEN".equals(paymentStatus)) {
            paymentStatusText = "Đã hoàn tiền";
        } else if ("CHO_THANH_TOAN".equals(paymentStatus)) {
            paymentStatusText = "Đang chờ xác nhận thanh toán";
        } else if ("cancelled".equals(paymentStatus) || "THAT_BAI".equals(paymentStatus)) {
            paymentStatusText = "Thanh toán không thành công";
        } else {
            paymentStatusText = "Chờ thanh toán";
        }

        tvPhuongThucVaTrangThaiTt.setText("Phương thức: " + paymentMethod + " (" + paymentStatusText + ")");

        danhSachLichSuTrangThai.removeAllViews();
        List<Map<String, Object>> historyList = SupabaseStore.rows(m, "history");
        for (Map<String, Object> h : historyList) {
            TextView itemTv = new TextView(this);
            String hStatus = SupabaseStore.str(h, "status");
            long atTime = (long) SupabaseStore.num(h, "at");
            String atStr = atTime > 0 ? new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(atTime)) : "";
            itemTv.setText("• " + hStatus + " — " + atStr);
            itemTv.setTextSize(13);
            itemTv.setPadding(0, 6, 0, 6);
            itemTv.setTextColor(getResources().getColor(R.color.mau_chu_phu, getTheme()));
            danhSachLichSuTrangThai.addView(itemTv);
        }

        btnHuyDonHang.setVisibility(View.GONE);
        btnThanhToanVnpay.setVisibility(View.GONE);
        btnDanhGiaSanPham.setVisibility(View.GONE);

        if (SupabaseStore.admin) {
            boolean refundBeforeCancel = requiresVnpayRefund(status, paymentMethod, paymentStatus);
            if (btnDoiSoatVnpay != null) {
                btnDoiSoatVnpay.setVisibility("VNPAY".equals(paymentMethod) ? View.VISIBLE : View.GONE);
                btnDoiSoatVnpay.setText(refundBeforeCancel
                        ? "Hủy và hoàn tiền VNPay" : "Đối soát và hoàn tiền VNPay");
            }
            khungAdminCapNhat.setVisibility(View.VISIBLE);
            List<String> options = new ArrayList<>();
            if (status.equals("Chờ xác nhận")) {
                options.add("Đang xử lý");
                options.add("Đã hủy");
            } else if (status.equals("Đang xử lý")) {
                options.add("Đang giao");
                options.add("Đã hủy");
            } else if (status.equals("Đang giao")) {
                options.add("Đã giao");
            }

            if (!options.isEmpty()) {
                spTrangThaiAdmin.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, options));
                btnCapNhatTrangThaiAdmin.setOnClickListener(v -> {
                    String next = spTrangThaiAdmin.getSelectedItem().toString();
                    if ("Đã hủy".equals(next) && refundBeforeCancel) {
                        taiDoiSoatVnpay();
                        return;
                    }
                    new AlertDialog.Builder(this)
                            .setMessage("Chuyển trạng thái sang '" + next + "'?")
                            .setPositiveButton("Đồng ý", (a, b) -> updateStatus(next))
                            .setNegativeButton("Hủy", null)
                            .show();
                });
            } else {
                khungAdminCapNhat.setVisibility(View.GONE);
            }
        } else {
            khungAdminCapNhat.setVisibility(View.GONE);

            hienThiNutHuyChoKhach(status, paymentMethod, paid);

            if ("VNPAY".equals(paymentMethod) && !paid && status.equals("Chờ xác nhận")) {
                btnThanhToanVnpay.setVisibility(View.VISIBLE);
                btnThanhToanVnpay.setEnabled(!submittingPayment);
                btnThanhToanVnpay.setOnClickListener(v -> thucHienThanhToanVnpay());

                if (shouldAutoPay && !autoPayTriggered) {
                    autoPayTriggered = true;
                    shouldAutoPay = false;
                    thucHienThanhToanVnpay();
                }
            }

            if (status.equals("Đã giao")) {
                btnDanhGiaSanPham.setVisibility(View.VISIBLE);
                btnDanhGiaSanPham.setOnClickListener(v -> {
                    Intent intent = new Intent(this, DanhGiaSanPhamActivity.class);
                    intent.putExtra("MA_DON_HANG", id);
                    startActivity(intent);
                });
            }
        }
    }

    private void hienThiNutHuyChoKhach(String status, String paymentMethod, boolean paid) {
        boolean coTheTuHuy = "Chờ xác nhận".equals(status) && !paid;
        btnHuyDonHang.setVisibility(View.VISIBLE);
        btnHuyDonHang.setText(coTheTuHuy ? R.string.nut_huy_don_hang : R.string.vi_sao_khong_the_huy_don);
        btnHuyDonHang.setTextColor(getColor(coTheTuHuy ? R.color.mau_do : R.color.mau_chu_chinh));

        btnHuyDonHang.setOnClickListener(v -> {
            if (coTheTuHuy) {
                new AlertDialog.Builder(this)
                        .setMessage(R.string.xac_nhan_huy_don_hang)
                        .setPositiveButton(R.string.dong_y, (dialog, which) -> updateStatus("Đã hủy"))
                        .setNegativeButton(R.string.huy, null)
                        .show();
            } else {
                hienThiLyDoKhongTheHuy(status, paid && "VNPAY".equals(paymentMethod));
            }
        });
    }

    private void hienThiLyDoKhongTheHuy(String status, boolean daThanhToanVnpay) {
        int message;
        switch (status) {
            case "Đã hủy":
                message = R.string.ly_do_don_da_huy;
                break;
            case "Đã giao":
                message = R.string.ly_do_don_da_giao;
                break;
            case "Đang giao":
                message = R.string.ly_do_don_dang_giao;
                break;
            default:
                if (daThanhToanVnpay) {
                    message = R.string.ly_do_don_da_thanh_toan_vnpay;
                } else if ("Đang xử lý".equals(status)) {
                    message = R.string.ly_do_don_dang_xu_ly;
                } else {
                    message = R.string.ly_do_don_khong_the_huy;
                }
                break;
        }
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.vi_sao_khong_the_huy_don)
                .setMessage(message)
                .setNegativeButton(R.string.dong_dialog, null);
        if (!"Đã hủy".equals(status)) {
            dialog.setPositiveButton(R.string.lien_he_ho_tro_don_hang, (view, which) ->
                    startActivity(new Intent(this, ChatHoTroActivity.class)));
        }
        dialog.show();
    }

    private void taiDoiSoatVnpay() {
        btnDoiSoatVnpay.setEnabled(false);
        SupabaseStore.call("getPaymentReconciliation", SupabaseStore.map("orderId", id))
                .addOnCompleteListener(this, task -> {
                    btnDoiSoatVnpay.setEnabled(true);
                    if (task.isSuccessful()) hienThiDoiSoatVnpay(task.getResult());
                    else SupabaseStore.error(task.getException());
                });
    }

    private void hienThiDoiSoatVnpay(Map<String, Object> result) {
        List<Map<String, Object>> entries = SupabaseStore.rows(result, "entries");
        boolean canRequestRefund = SupabaseStore.bool(result, "canRequestRefund");
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle("Đối soát VNPay")
                .setNegativeButton("Đóng", null);
        if (entries.isEmpty()) {
            dialog.setMessage(canRequestRefund
                    ? "Đơn VNPay đã thanh toán. Hãy tạo yêu cầu hủy và hoàn tiền. Sau khi hoàn qua cổng VNPay, quay lại đây để nhập mã giao dịch hoàn tiền."
                    : "Đơn này chưa có giao dịch đối soát hoặc giao dịch đủ điều kiện hủy và hoàn tiền.");
        } else {
            String[] options = new String[entries.size()];
            for (int i = 0; i < entries.size(); i++) {
                Map<String, Object> entry = entries.get(i);
                String reason = SupabaseStore.str(entry, "reason");
                String label;
                switch (reason) {
                    case "DA_HUY": label = "Thanh toán sau khi hủy"; break;
                    case "TRUNG_THANH_TOAN": label = "Thanh toán trùng"; break;
                    default: label = "Hủy đơn đã thanh toán"; break;
                }
                options[i] = label + " · " + SanPham.formatGia(SupabaseStore.num(entry, "amount"))
                        + (SupabaseStore.bool(entry, "refunded") ? " · Đã hoàn tiền" : " · Chờ hoàn tiền");
            }
            dialog.setItems(options, (view, index) -> hienThiGiaoDichDoiSoat(entries.get(index)));
        }
        if (canRequestRefund) {
            dialog.setPositiveButton("Yêu cầu hủy và hoàn tiền", (view, which) ->
                    new AlertDialog.Builder(this)
                            .setMessage("Đơn sẽ dừng xử lý cho đến khi quản trị xác nhận khoản hoàn tiền.")
                            .setNegativeButton("Quay lại", (confirm, button) -> taiDoiSoatVnpay())
                            .setPositiveButton("Tạo yêu cầu", (confirm, button) ->
                                    guiThaoTacDoiSoat("requestPaymentRefund", SupabaseStore.map("orderId", id)))
                            .show());
        }
        dialog.show();
    }

    private void hienThiGiaoDichDoiSoat(Map<String, Object> entry) {
        String details = "Giao dịch VNPay " + SupabaseStore.str(entry, "gatewayReference")
                + "\nSố tiền " + SanPham.formatGia(SupabaseStore.num(entry, "amount"));
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle("Giao dịch đối soát")
                .setNegativeButton("Quay lại", (view, which) -> taiDoiSoatVnpay());
        if (SupabaseStore.bool(entry, "refunded")) {
            dialog.setMessage(details + "\nMã hoàn tiền " + SupabaseStore.str(entry, "refundReference")).show();
            return;
        }
        EditText reference = new EditText(this);
        reference.setSingleLine(true);
        reference.setHint("Mã giao dịch hoàn tiền");
        AlertDialog confirm = dialog
                .setMessage(details + "\nNhập mã sau khi xác nhận VNPay đã hoàn đúng số tiền.")
                .setView(reference)
                .setPositiveButton("Đã hoàn tiền", null)
                .create();
        confirm.setOnShowListener(ignored -> confirm.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = reference.getText().toString().trim();
            if (value.isEmpty() || value.length() > 150) {
                reference.setError("Nhập mã giao dịch hoàn tiền hợp lệ.");
                return;
            }
            confirm.dismiss();
            guiThaoTacDoiSoat("confirmPaymentRefund", SupabaseStore.map("orderId", id,
                    "transactionId", SupabaseStore.str(entry, "transactionId"), "refundReference", value));
        }));
        confirm.show();
    }

    private void guiThaoTacDoiSoat(String action, Map<String, Object> payload) {
        btnDoiSoatVnpay.setEnabled(false);
        SupabaseStore.call(action, payload).addOnCompleteListener(this, task -> {
            btnDoiSoatVnpay.setEnabled(true);
            if (!task.isSuccessful()) {
                SupabaseStore.error(task.getException());
                return;
            }
            hienThiDoiSoatVnpay(task.getResult());
            nhatKiemTraTrangThaiDon();
        });
    }

    private void thucHienThanhToanVnpay() {
        if (submittingPayment) return;
        if (!SupabaseStore.ready || SupabaseStore.auth.getUid() == null) {
            Toast.makeText(this, "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.", Toast.LENGTH_SHORT).show();
            return;
        }

        submittingPayment = true;
        btnThanhToanVnpay.setEnabled(false);

        SupabaseStore.call("createPayment", SupabaseStore.map("orderId", id)).addOnCompleteListener(this, task -> {
            submittingPayment = false;
            btnThanhToanVnpay.setEnabled(true);

            if (!task.isSuccessful() || task.getResult() == null) {
                SupabaseStore.error(task.getException());
                return;
            }

            Map<String, Object> result = task.getResult();
            String url = result.containsKey("url") ? String.valueOf(result.get("url")) : "";
            if (TextUtils.isEmpty(url) || !url.startsWith("https://")) {
                Toast.makeText(this, "Không thể tạo liên kết thanh toán VNPay.", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, "Không thể mở trình duyệt thanh toán: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void updateStatus(String status) {
        SupabaseStore.call("updateOrderStatus", SupabaseStore.map("orderId", id, "status", status))
                .addOnFailureListener(this, error -> {
                    if (SupabaseStore.admin && "Đã hủy".equals(status)) {
                        moDoiSoatNeuDonDaThanhToan(error);
                    } else {
                        SupabaseStore.error(error);
                    }
                });
    }

    private void moDoiSoatNeuDonDaThanhToan(Exception cancellationError) {
        SupabaseStore.db.collection("DonHang").document(id).get().addOnCompleteListener(this, task -> {
            if (task.isSuccessful() && task.getResult().exists()) {
                Map<String, Object> order = task.getResult().getData();
                if (requiresVnpayRefund(SupabaseStore.str(order, "status"),
                        SupabaseStore.str(order, "paymentMethod"),
                        SupabaseStore.str(order, "paymentStatus"))) {
                    nhatKiemTraTrangThaiDon();
                    taiDoiSoatVnpay();
                    return;
                }
            }
            SupabaseStore.error(cancellationError);
        });
    }

    static boolean requiresVnpayRefund(String status, String paymentMethod, String paymentStatus) {
        return "VNPAY".equals(paymentMethod) && isPaid(paymentStatus)
                && ("Chờ xác nhận".equals(status) || "Đang xử lý".equals(status));
    }

    private static boolean isPaid(String paymentStatus) {
        return "success".equals(paymentStatus) || "DA_THANH_TOAN".equals(paymentStatus);
    }

    @Override
    protected void onResume() {
        super.onResume();
        nhatKiemTraTrangThaiDon();
        pollCount = 0;
        pollHandler.removeCallbacks(pollRunnable);
        pollHandler.postDelayed(pollRunnable, 2000);
    }

    @Override
    protected void onPause() {
        pollHandler.removeCallbacks(pollRunnable);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        pollHandler.removeCallbacksAndMessages(null);
        if (listener != null) listener.remove();
        super.onDestroy();
    }
}
