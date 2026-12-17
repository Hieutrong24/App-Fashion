package com.example.ungdungbanthoitrang.activity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.model.VoucherItem;
import com.example.ungdungbanthoitrang.repository.QuanLyGioHang;
import com.example.ungdungbanthoitrang.repository.QuanLyVoucher;

import java.util.List;

public class ChiTietMaGiamGiaActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private ConstraintLayout layoutThongTinMa;
    private TextView txtTenMa;
    private TextView txtGiaTriGiam;
    private TextView txtTrangThaiMa;
    private TextView txtMaGiamGia;
    private TextView txtDonHangToiThieu;
    private TextView txtGiamToiDa;
    private TextView txtThoiHan;
    private TextView txtDieuKienApDung;
    private TextView txtHuongDanSuDung;
    private Button btnSaoChepMa;
    private Button btnSuDungNgay;

    private VoucherItem voucherHienTai;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chi_tiet_ma_giam_gia);

        layDuLieuIntent();
        anhXaViews();
        hienThiThongTin();
        caiDatSuKien();
    }

    private void layDuLieuIntent() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("MA_VOUCHER")) {
            String ma = intent.getStringExtra("MA_VOUCHER");
            voucherHienTai = QuanLyVoucher.timVoucher(ma);
        }
        if (voucherHienTai == null) {
            
            List<VoucherItem> list = QuanLyVoucher.getDanhSachVoucher();
            if (!list.isEmpty()) {
                voucherHienTai = list.get(0);
            }
        }
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        layoutThongTinMa = findViewById(R.id.layout_thong_tin_ma);
        txtTenMa = findViewById(R.id.txt_ten_ma);
        txtGiaTriGiam = findViewById(R.id.txt_gia_tri_giam);
        txtTrangThaiMa = findViewById(R.id.txt_trang_thai_ma);
        txtMaGiamGia = findViewById(R.id.txt_ma_giam_gia);
        txtDonHangToiThieu = findViewById(R.id.txt_don_hang_toi_thieu);
        txtGiamToiDa = findViewById(R.id.txt_giam_toi_da);
        txtThoiHan = findViewById(R.id.txt_thoi_han);
        txtDieuKienApDung = findViewById(R.id.txt_dieu_kien_ap_dung);
        txtHuongDanSuDung = findViewById(R.id.txt_huong_dan_su_dung);
        btnSaoChepMa = findViewById(R.id.btn_sao_chep_ma);
        btnSuDungNgay = findViewById(R.id.btn_su_dung_ngay);
    }

    private void hienThiThongTin() {
        if (voucherHienTai != null) {
            txtTenMa.setText(voucherHienTai.getMaGiamGia());
            txtGiaTriGiam.setText(voucherHienTai.getTenVoucher());
            txtMaGiamGia.setText(voucherHienTai.getMaGiamGia());
            txtDonHangToiThieu.setText(SanPham.formatGia(voucherHienTai.getMinDonHang()));
            txtGiamToiDa.setText("50.000 đ (Mô phỏng)");
            txtThoiHan.setText(voucherHienTai.getHanSuDung());
            txtDieuKienApDung.setText("Áp dụng cho tất cả sản phẩm thời trang trong giỏ hàng đạt giá trị tối thiểu.");
            txtHuongDanSuDung.setText("Sao chép mã hoặc nhấn 'Sử dụng ngay' để áp dụng trực tiếp cho đơn hàng.");
        }
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        btnSaoChepMa.setOnClickListener(v -> {
            if (voucherHienTai != null) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Mã giảm giá", voucherHienTai.getMaGiamGia());
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "Đã sao chép mã: " + voucherHienTai.getMaGiamGia(), Toast.LENGTH_SHORT).show();
            }
        });

        btnSuDungNgay.setOnClickListener(v -> {
            if (voucherHienTai != null) {
                double tamTinh = QuanLyGioHang.tinhTongTien();
                if (tamTinh < voucherHienTai.getMinDonHang()) {
                    Toast.makeText(this, "Đơn hàng chưa đạt giá trị tối thiểu " + SanPham.formatGia(voucherHienTai.getMinDonHang()), Toast.LENGTH_SHORT).show();
                    return;
                }

                QuanLyVoucher.setVoucherDangChon(voucherHienTai);
                Toast.makeText(this, "Đã áp dụng mã: " + voucherHienTai.getMaGiamGia(), Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }
}
