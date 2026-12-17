package com.example.ungdungbanthoitrang.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.DanhMucAdapter;
import com.example.ungdungbanthoitrang.model.DanhMuc;
import com.example.ungdungbanthoitrang.repository.KhoDuLieuMau;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class DanhMucActivity extends DataActivity {

    private ImageButton btnQuayLaiDanhMuc;
    private EditText edtTimKiemDanhMuc;
    private TabLayout tabNhomDanhMuc;
    private RecyclerView dsDanhMuc;

    private DanhMucAdapter adapter;
    private List<DanhMuc> listGoc;
    private List<DanhMuc> listHienTai;
    private final List<String> danhSachNhom = new ArrayList<>();
    private String nhomDangChon = "Tất cả";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_danh_muc);

        anhXaViews();
        caiDatDanhSach();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLaiDanhMuc = findViewById(R.id.btn_quay_lai_danh_muc);
        edtTimKiemDanhMuc = findViewById(R.id.edt_tim_kiem_danh_muc);
        tabNhomDanhMuc = findViewById(R.id.tab_nhom_danh_muc);
        dsDanhMuc = findViewById(R.id.ds_danh_muc);
    }

    private void caiDatDanhSach() {
        listGoc = KhoDuLieuMau.getDanhSachDanhMuc();
        listHienTai = new ArrayList<>();

        danhSachNhom.clear();
        danhSachNhom.add("Tất cả");
        for (DanhMuc dm : listGoc) {
            String nhom = dm.getNhomDanhMuc();
            if (!danhSachNhom.contains(nhom)) {
                danhSachNhom.add(nhom);
            }
        }

        tabNhomDanhMuc.removeAllTabs();
        for (String nhom : danhSachNhom) {
            tabNhomDanhMuc.addTab(tabNhomDanhMuc.newTab().setText(nhom));
        }

        adapter = new DanhMucAdapter(listHienTai, danhMuc -> {
            Intent intent = new Intent(DanhMucActivity.this, DanhSachSanPhamActivity.class);
            intent.putExtra("TEN_DANH_MUC", danhMuc.getTenDanhMuc());
            intent.putExtra("MA_DANH_MUC", danhMuc.getMaDanhMuc());
            startActivity(intent);
        });
        dsDanhMuc.setLayoutManager(new GridLayoutManager(this, 2));
        dsDanhMuc.setAdapter(adapter);

        locDanhMuc("");
    }

    private void caiDatSuKien() {
        btnQuayLaiDanhMuc.setOnClickListener(v -> finish());

        tabNhomDanhMuc.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab != null && tab.getText() != null) {
                    nhomDangChon = tab.getText().toString();
                    locDanhMuc(edtTimKiemDanhMuc.getText().toString().trim());
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { }
        });

        edtTimKiemDanhMuc.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                locDanhMuc(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void locDanhMuc(String tuKhoa) {
        listHienTai.clear();
        String tuKhoaThuong = tuKhoa.toLowerCase();

        for (DanhMuc dm : listGoc) {
            boolean phuHopNhom = nhomDangChon.equals("Tất cả") || dm.getNhomDanhMuc().equalsIgnoreCase(nhomDangChon);
            boolean phuHopTuKhoa = tuKhoaThuong.isEmpty()
                    || dm.getTenDanhMuc().toLowerCase().contains(tuKhoaThuong)
                    || dm.getTenHienThi().toLowerCase().contains(tuKhoaThuong);

            if (phuHopNhom && phuHopTuKhoa) {
                listHienTai.add(dm);
            }
        }
        adapter.notifyDataSetChanged();
    }

    @Override protected boolean requiresLogin(){return false;}

    @Override protected void onCloudChanged(){if(!isFinishing())recreate();}

}
