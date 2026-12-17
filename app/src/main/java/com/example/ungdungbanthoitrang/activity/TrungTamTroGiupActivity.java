package com.example.ungdungbanthoitrang.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.TroGiupAdapter;
import com.example.ungdungbanthoitrang.model.DanhMucTroGiup;

import java.util.ArrayList;
import java.util.List;

public class TrungTamTroGiupActivity extends DataActivity {

    private ImageButton btnQuayLaiTroGiup;
    private EditText edtTimKiemTroGiup;
    private RecyclerView dsDanhMucTroGiup;
    private Button btnMoCauHoiThuongGap;
    private Button btnMoChatHoTro;

    private TroGiupAdapter adapter;
    private List<DanhMucTroGiup> listGoc;
    private List<DanhMucTroGiup> listHienTai;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trung_tam_tro_giup);
        anhXaViews();
        caiDatDanhSach();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLaiTroGiup = findViewById(R.id.btn_quay_lai_tro_giup);
        edtTimKiemTroGiup = findViewById(R.id.edt_tim_kiem_tro_giup);
        dsDanhMucTroGiup = findViewById(R.id.ds_danh_muc_tro_giup);
        btnMoCauHoiThuongGap = findViewById(R.id.btn_mo_cau_hoi_thuong_gap);
        btnMoChatHoTro = findViewById(R.id.btn_mo_chat_ho_tro);
    }

    private void caiDatDanhSach() {
        listGoc = new ArrayList<>();
        listGoc.add(new DanhMucTroGiup("TAI_KHOAN", "Tài khoản", "Hướng dẫn đăng ký, đăng nhập và bảo mật thông tin cá nhân"));
        listGoc.add(new DanhMucTroGiup("DAT_HANG", "Đặt hàng", "Quy trình đặt mua sản phẩm, giỏ hàng và mã giảm giá"));
        listGoc.add(new DanhMucTroGiup("THANH_TOAN", "Thanh toán", "Các phương thức thanh toán COD, chuyển khoản và ví điện tử"));
        listGoc.add(new DanhMucTroGiup("VAN_CHUYEN", "Vận chuyển", "Thời gian giao hàng, phí vận chuyển và theo dõi đơn hàng"));
        listGoc.add(new DanhMucTroGiup("DOI_TRA", "Đổi trả sản phẩm", "Chính sách đổi trả, hoàn tiền và bảo hành sản phẩm"));
        listGoc.add(new DanhMucTroGiup("KHUYEN_MAI", "Khuyến mãi", "Săn mã giảm giá, chương trình ưu đãi và quà tặng"));
        listGoc.add(new DanhMucTroGiup("LIEN_HE", "Liên hệ hỗ trợ", "Kết nối trực tiếp với nhân viên chăm sóc khách hàng"));

        listHienTai = new ArrayList<>(listGoc);

        adapter = new TroGiupAdapter(listHienTai, danhMuc -> {
            Intent intent = new Intent(TrungTamTroGiupActivity.this, CauHoiThuongGapActivity.class);
            intent.putExtra("DANH_MUC_FAQ", danhMuc.getMaDanhMuc());
            startActivity(intent);
        });

        dsDanhMucTroGiup.setLayoutManager(new LinearLayoutManager(this));
        dsDanhMucTroGiup.setAdapter(adapter);
    }

    private void caiDatSuKien() {
        btnQuayLaiTroGiup.setOnClickListener(v -> finish());

        btnMoCauHoiThuongGap.setOnClickListener(v -> {
            Intent intent = new Intent(TrungTamTroGiupActivity.this, CauHoiThuongGapActivity.class);
            startActivity(intent);
        });

        btnMoChatHoTro.setOnClickListener(v -> {
            Intent intent = new Intent(TrungTamTroGiupActivity.this, ChatHoTroActivity.class);
            startActivity(intent);
        });

        edtTimKiemTroGiup.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                locTroGiup(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void locTroGiup(String tuKhoa) {
        listHienTai.clear();
        if (tuKhoa.isEmpty()) {
            listHienTai.addAll(listGoc);
        } else {
            String tuKhoaThuong = tuKhoa.toLowerCase();
            for (DanhMucTroGiup dm : listGoc) {
                if (dm.getTieuDe().toLowerCase().contains(tuKhoaThuong) || dm.getMoTa().toLowerCase().contains(tuKhoaThuong)) {
                    listHienTai.add(dm);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }
}
