package com.example.ungdungbanthoitrang.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.VoucherAdapter;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.model.VoucherItem;
import com.example.ungdungbanthoitrang.repository.QuanLyGioHang;
import com.example.ungdungbanthoitrang.repository.QuanLyVoucher;

import java.util.List;

public class MaGiamGiaActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private EditText edtNhapMaGiamGia;
    private Button btnApDungMa;
    private RecyclerView rvDanhSachMaGiamGia;
    private TextView txtThongBaoMa;

    private VoucherAdapter adapter;
    private List<VoucherItem> danhSachVoucher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ma_giam_gia);

        anhXaViews();
        caiDatDanhSach();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        edtNhapMaGiamGia = findViewById(R.id.edt_nhap_ma_giam_gia);
        btnApDungMa = findViewById(R.id.btn_ap_dung_ma);
        rvDanhSachMaGiamGia = findViewById(R.id.rv_danh_sach_ma_giam_gia);
        txtThongBaoMa = findViewById(R.id.txt_thong_bao_ma);
    }

    private void caiDatDanhSach() {
        danhSachVoucher = QuanLyVoucher.getDanhSachVoucher();

        adapter = new VoucherAdapter(danhSachVoucher, this::apDungVoucher);

        rvDanhSachMaGiamGia.setLayoutManager(new LinearLayoutManager(this));
        rvDanhSachMaGiamGia.setAdapter(adapter);
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        btnApDungMa.setOnClickListener(v -> {
            String ma = edtNhapMaGiamGia.getText().toString().trim();
            if (ma.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập mã giảm giá", Toast.LENGTH_SHORT).show();
                return;
            }

            VoucherItem vItem = QuanLyVoucher.timVoucher(ma);
            if (vItem == null) {
                hienThiThongBaoLoi("Mã giảm giá không tồn tại hoặc đã hết hạn.");
            } else {
                apDungVoucher(vItem);
            }
        });
    }

    private void apDungVoucher(VoucherItem voucher) {
        double tamTinh = QuanLyGioHang.tinhTongTien();
        if (tamTinh < voucher.getMinDonHang()) {
            hienThiThongBaoLoi("Đơn hàng chưa đạt giá trị tối thiểu " + SanPham.formatGia(voucher.getMinDonHang()));
            return;
        }

        QuanLyVoucher.setVoucherDangChon(voucher);
        Toast.makeText(this, "Áp dụng mã giảm giá thành công: " + voucher.getMaGiamGia(), Toast.LENGTH_SHORT).show();
        finish();
    }

    private void hienThiThongBaoLoi(String msg) {
        txtThongBaoMa.setText(msg);
        txtThongBaoMa.setTextColor(ContextCompat.getColor(this, R.color.mau_do));
        txtThongBaoMa.setVisibility(View.VISIBLE);
    }

    @Override protected void onCloudChanged(){if(adapter!=null)adapter.notifyDataSetChanged();}

}
