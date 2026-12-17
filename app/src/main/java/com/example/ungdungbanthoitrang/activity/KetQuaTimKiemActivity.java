package com.example.ungdungbanthoitrang.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.SanPhamAdapter;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.KhoDuLieuMau;

import java.util.ArrayList;
import java.util.List;

public class KetQuaTimKiemActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private EditText edtTuKhoa;
    private TextView txtSoKetQua;
    private Button btnBoLoc;
    private Button btnSapXep;
    private RecyclerView rvKetQuaTimKiem;
    private LinearLayout layoutKhongCoKetQua;

    private SanPhamAdapter adapter;
    private List<SanPham> listGoc;
    private List<SanPham> listHienThi;
    private String tuKhoaHienTai = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ket_qua_tim_kiem);

        layDuLieuIntent();
        anhXaViews();
        caiDatDanhSach();
        caiDatSuKien();
    }

    private void layDuLieuIntent() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("TU_KHOA")) {
            tuKhoaHienTai = intent.getStringExtra("TU_KHOA");
            if (tuKhoaHienTai == null) tuKhoaHienTai = "";
        }
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        edtTuKhoa = findViewById(R.id.edt_tu_khoa);
        txtSoKetQua = findViewById(R.id.txt_so_ket_qua);
        btnBoLoc = findViewById(R.id.btn_bo_loc);
        btnSapXep = findViewById(R.id.btn_sap_xep);
        rvKetQuaTimKiem = findViewById(R.id.rv_ket_qua_tim_kiem);
        layoutKhongCoKetQua = findViewById(R.id.layout_khong_co_ket_qua);

        edtTuKhoa.setText(tuKhoaHienTai);
    }

    private void caiDatDanhSach() {
        listGoc = KhoDuLieuMau.getDanhSachSanPham();
        listHienThi = new ArrayList<>();
        locTheoTuKhoa(tuKhoaHienTai);

        adapter = new SanPhamAdapter(listHienThi, new SanPhamAdapter.OnSanPhamClickListener() {
            @Override
            public void onSanPhamClick(SanPham sanPham) {
                Intent intent = new Intent(KetQuaTimKiemActivity.this, ChiTietSanPhamActivity.class);
                intent.putExtra("MA_SAN_PHAM", sanPham.getId());
                startActivity(intent);
            }

            @Override
            public void onYeuThichClick(SanPham sanPham, int position) {
                
            }
        });

        rvKetQuaTimKiem.setLayoutManager(new GridLayoutManager(this, 2));
        rvKetQuaTimKiem.setAdapter(adapter);
    }

    @SuppressLint("NotifyDataSetChanged")
    private void locTheoTuKhoa(String keyword) {

        listHienThi.clear();listHienThi.addAll(com.example.ungdungbanthoitrang.repository.BoLocSanPham.apply(listGoc,keyword));if(adapter!=null)adapter.notifyDataSetChanged();capNhatTrangThai();
    }

    private void capNhatTrangThai() {
        txtSoKetQua.setText(getString(R.string.so_luong_san_pham_f, listHienThi.size()));
        if (listHienThi.isEmpty()) {
            rvKetQuaTimKiem.setVisibility(View.GONE);
            layoutKhongCoKetQua.setVisibility(View.VISIBLE);
        } else {
            rvKetQuaTimKiem.setVisibility(View.VISIBLE);
            layoutKhongCoKetQua.setVisibility(View.GONE);
        }
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        edtTuKhoa.setOnEditorActionListener((v, actionId, event) -> {
            tuKhoaHienTai = edtTuKhoa.getText().toString().trim();
            locTheoTuKhoa(tuKhoaHienTai);
            return true;
        });

        btnBoLoc.setOnClickListener(v -> {
            Intent intent = new Intent(KetQuaTimKiemActivity.this, BoLocSanPhamActivity.class);
            startActivity(intent);
        });

        btnSapXep.setOnClickListener(v -> {
            Intent intent = new Intent(KetQuaTimKiemActivity.this, SapXepSanPhamActivity.class);
            startActivity(intent);
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            locTheoTuKhoa(edtTuKhoa.getText().toString().trim());
        }
    }

    @Override protected boolean requiresLogin(){return false;}

    @Override protected void onCloudChanged(){if(listHienThi!=null){listGoc=com.example.ungdungbanthoitrang.repository.SupabaseStore.products;locTheoTuKhoa(tuKhoaHienTai);}}

}
