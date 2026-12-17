package com.example.ungdungbanthoitrang.activity;

import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.text.TextUtils;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.GioHangAdapter;
import com.example.ungdungbanthoitrang.model.MucGioHang;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HoaDonDonHangActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private TextView tvMaHoaDon;
    private TextView tvNgayLapHoaDon;
    private TextView tvThongTinKhachHang;

    private RecyclerView dsSanPhamHoaDon;

    private TextView tvTamTinhHoaDon;
    private TextView tvPhiVanChuyenHoaDon;
    private TextView tvGiamGiaHoaDon;
    private TextView tvTongThanhToanHoaDon;
    private TextView tvMaVachText;

    private Button btnInHoaDon;

    private String id;
    private Map<String, Object> invoiceData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hoa_don_don_hang);

        id = getIntent().getStringExtra("MA_DON_HANG");
        if (id == null || id.contains("/")) {
            finish();
            return;
        }

        anhXaViews();
        caiDatSuKien();
        taiDuLieuHoaDon();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai_hoa_don);
        if (SupabaseStore.admin) {
            ViewGroup.LayoutParams backButtonParams = btnQuayLai.getLayoutParams();
            int touchTargetSize = Math.round(48 * getResources().getDisplayMetrics().density);
            backButtonParams.width = touchTargetSize;
            backButtonParams.height = touchTargetSize;
            btnQuayLai.setLayoutParams(backButtonParams);
            btnQuayLai.setImageTintList(android.content.res.ColorStateList.valueOf(
                    getColor(R.color.admin_text_primary)));
        }
        tvMaHoaDon = findViewById(R.id.tv_ma_hoa_don);
        tvNgayLapHoaDon = findViewById(R.id.tv_ngay_lap_hoa_don);
        tvThongTinKhachHang = findViewById(R.id.tv_thong_tin_khach_hang);

        dsSanPhamHoaDon = findViewById(R.id.ds_san_pham_hoa_don);

        tvTamTinhHoaDon = findViewById(R.id.tv_tam_tinh_hoa_don);
        tvPhiVanChuyenHoaDon = findViewById(R.id.tv_phi_van_chuyen_hoa_don);
        tvGiamGiaHoaDon = findViewById(R.id.tv_giam_gia_hoa_don);
        tvTongThanhToanHoaDon = findViewById(R.id.tv_tong_thanh_toan_hoa_don);
        tvMaVachText = findViewById(R.id.tv_ma_vach_text);

        btnInHoaDon = findViewById(R.id.btn_in_hoa_don);
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());
        btnInHoaDon.setOnClickListener(v -> inHoaDon());
    }

    private void taiDuLieuHoaDon() {
        SupabaseStore.hydrateInvoice(id).addOnSuccessListener(this, m -> {
            invoiceData = m;
            hienThiHoaDon(m);
        }).addOnFailureListener(SupabaseStore::error);
    }

    private void hienThiHoaDon(Map<String, Object> m) {
        String invoiceNumber = SupabaseStore.str(m, "invoiceNumber");
        if (TextUtils.isEmpty(invoiceNumber)) invoiceNumber = "HD-" + id;
        tvMaHoaDon.setText("Mã hóa đơn: " + invoiceNumber);

        long createdAt = (long) SupabaseStore.num(m, "createdAt");
        String ngayFormat = createdAt > 0 ? new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(createdAt)) : "";
        tvNgayLapHoaDon.setText("Ngày lập: " + ngayFormat);

        String recipient = SupabaseStore.str(m, "recipient");
        String phone = SupabaseStore.str(m, "phone");
        String address = SupabaseStore.str(m, "address");
        tvThongTinKhachHang.setText("Khách hàng: " + recipient + "\nĐiện thoại: " + phone + "\nĐịa chỉ: " + address);

        List<MucGioHang> items = SupabaseStore.items(SupabaseStore.rows(m, "items"));
        GioHangAdapter adapter = new GioHangAdapter(items, null);
        dsSanPhamHoaDon.setLayoutManager(new LinearLayoutManager(this));
        dsSanPhamHoaDon.setAdapter(adapter);

        double subtotal = SupabaseStore.num(m, "subtotal");
        double shipping = SupabaseStore.num(m, "shipping");
        double discount = SupabaseStore.num(m, "discount");
        double total = SupabaseStore.num(m, "total");

        tvTamTinhHoaDon.setText(SanPham.formatGia(subtotal));
        tvPhiVanChuyenHoaDon.setText(SanPham.formatGia(shipping));
        tvGiamGiaHoaDon.setText("- " + SanPham.formatGia(discount));
        tvTongThanhToanHoaDon.setText(SanPham.formatGia(total));

        tvMaVachText.setText("*" + invoiceNumber + "*");
    }

    private void inHoaDon() {
        if (invoiceData == null) return;

        Map<String, Object> m = invoiceData;
        StringBuilder h = new StringBuilder("<html><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width, initial-scale=1'><style>body{font-family:sans-serif;padding:24px;color:#111}table{width:100%;border-collapse:collapse}td,th{border:1px solid #bbb;padding:8px;text-align:left}</style></head><body><h2>HÓA ĐƠN BÁN HÀNG</h2>");
        h.append("<p>Mã: ").append(esc(SupabaseStore.str(m, "invoiceNumber"))).append("<br>Người nhận: ").append(esc(SupabaseStore.str(m, "recipient"))).append("<br>Địa chỉ: ").append(esc(SupabaseStore.str(m, "address"))).append("<br>Trạng thái đơn: ").append(esc(SupabaseStore.str(m, "status"))).append("<br>Thanh toán: ").append(esc(SupabaseStore.str(m, "paymentStatus"))).append("</p><table><tr><th>Sản phẩm</th><th>Số lượng</th><th>Đơn giá</th></tr>");
        for (Map<String, Object> i : SupabaseStore.rows(m, "items")) {
            h.append("<tr><td>").append(esc(SupabaseStore.str(i, "name") + " / " + SupabaseStore.str(i, "size") + " / " + SupabaseStore.str(i, "color"))).append("</td><td>").append((int) SupabaseStore.num(i, "quantity")).append("</td><td>").append(SanPham.formatGia(SupabaseStore.num(i, "price"))).append("</td></tr>");
        }
        h.append("</table><p>Tiền hàng: ").append(SanPham.formatGia(SupabaseStore.num(m, "subtotal"))).append("<br>Giảm giá: ").append(SanPham.formatGia(SupabaseStore.num(m, "discount"))).append("<br>Vận chuyển: ").append(SanPham.formatGia(SupabaseStore.num(m, "shipping"))).append("</p><h3>Tổng tiền: ").append(SanPham.formatGia(SupabaseStore.num(m, "total"))).append("</h3><p>Phiếu bán hàng của ứng dụng, không phải hóa đơn điện tử thuế.</p></body></html>");

        WebView printWeb = new WebView(this);
        printWeb.getSettings().setJavaScriptEnabled(false);
        printWeb.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                PrintManager pm = (PrintManager) getSystemService(PRINT_SERVICE);
                if (pm != null) {
                    pm.print("Hoa_don_" + id, view.createPrintDocumentAdapter("Hoa_don_" + id), new PrintAttributes.Builder().build());
                }
            }
        });
        printWeb.loadDataWithBaseURL(null, h.toString(), "text/html", "UTF-8", null);
    }

    private String esc(String s) {
        return TextUtils.htmlEncode(s);
    }

    @Override
    protected boolean requiresLogin() {
        return false;
    }
}
