package com.example.ungdungbanthoitrang.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.SanPhamAdapter;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.KhoDuLieuMau;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DanhSachSanPhamActivity extends DataActivity {

    private ImageButton btnQuayLaiDanhSach;
    private TextView tvTieuDeDanhSach;
    private EditText edtTimKiemSanPham;
    private Button btnLocSanPham;
    private Button btnSapXepSanPham;
    private TextView tvSoLuongSanPham;
    private RecyclerView dsSanPham;

    private SanPhamAdapter adapter;
    private List<SanPham> listGoc;
    private List<SanPham> listHienTai;

    private boolean isGiaTangDan = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_danh_sach_san_pham);

        layDuLieuIntent();
        anhXaViews();
        caiDatDanhSach();
        caiDatSuKien();
    }

    private void layDuLieuIntent() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("TEN_DANH_MUC")) {
            String ten = intent.getStringExtra("TEN_DANH_MUC");
            if (ten != null && !ten.isEmpty()) {
                tvTieuDeDanhSach = findViewById(R.id.tv_tieu_de_danh_sach);
                if (tvTieuDeDanhSach != null) {
                    tvTieuDeDanhSach.setText(ten);
                }
            }
        }
    }

    private void anhXaViews() {
        btnQuayLaiDanhSach = findViewById(R.id.btn_quay_lai_danh_sach);
        if (tvTieuDeDanhSach == null) {
            tvTieuDeDanhSach = findViewById(R.id.tv_tieu_de_danh_sach);
        }
        edtTimKiemSanPham = findViewById(R.id.edt_tim_kiem_san_pham);
        btnLocSanPham = findViewById(R.id.btn_loc_san_pham);
        btnSapXepSanPham = findViewById(R.id.btn_sap_xep_san_pham);
        tvSoLuongSanPham = findViewById(R.id.tv_so_luong_san_pham);
        dsSanPham = findViewById(R.id.ds_san_pham);
    }

    private void caiDatDanhSach() {
        listGoc = KhoDuLieuMau.getDanhSachSanPham();
        listHienTai = new ArrayList<>();
        String categoryId=getIntent().getStringExtra("MA_DANH_MUC");
        String categoryName=getIntent().getStringExtra("TEN_DANH_MUC");
        for(SanPham sp:listGoc) {
            boolean matchesCategory = categoryId != null && !categoryId.isEmpty()
                    ? categoryId.equals(sp.getMaDanhMucId())
                    : categoryName == null || categoryName.equals(sp.getMaDanhMuc());
            if(matchesCategory)listHienTai.add(sp);
        }
        listGoc=new ArrayList<>(listHienTai);

        adapter = new SanPhamAdapter(listHienTai, new SanPhamAdapter.OnSanPhamClickListener() {
            @Override
            public void onSanPhamClick(SanPham sanPham) {
                Intent intent = new Intent(DanhSachSanPhamActivity.this, ChiTietSanPhamActivity.class);
                intent.putExtra("MA_SAN_PHAM", sanPham.getId());
                startActivity(intent);
            }

            @Override
            public void onYeuThichClick(SanPham sanPham, int position) {
                
            }
        });

        dsSanPham.setLayoutManager(new GridLayoutManager(this, 2));
        dsSanPham.setAdapter(adapter);

        capNhatSoLuongText();
    }

    private void caiDatSuKien() {
        btnQuayLaiDanhSach.setOnClickListener(v -> finish());

        edtTimKiemSanPham.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                locSanPham(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        btnSapXepSanPham.setOnClickListener(v -> sapXepSanPham());

        btnLocSanPham.setOnClickListener(v -> startActivity(new Intent(this,BoLocSanPhamActivity.class)));
    }

    @SuppressLint("NotifyDataSetChanged")
    private void locSanPham(String tuKhoa) {

        listHienTai.clear();listHienTai.addAll(com.example.ungdungbanthoitrang.repository.BoLocSanPham.apply(listGoc,tuKhoa));adapter.notifyDataSetChanged();capNhatSoLuongText();
    }

    @SuppressLint("NotifyDataSetChanged")
    private void sapXepSanPham() {
        if (isGiaTangDan) {
            Collections.sort(listHienTai, (s1, s2) -> Double.compare(s1.getGiaSo(), s2.getGiaSo()));
            Toast.makeText(this, "Sắp xếp theo giá: Thấp đến Cao", Toast.LENGTH_SHORT).show();
        } else {
            Collections.sort(listHienTai, (s1, s2) -> Double.compare(s2.getGiaSo(), s1.getGiaSo()));
            Toast.makeText(this, "Sắp xếp theo giá: Cao đến Thấp", Toast.LENGTH_SHORT).show();
        }
        isGiaTangDan = !isGiaTangDan;
        adapter.notifyDataSetChanged();
    }

    private void capNhatSoLuongText() {
        tvSoLuongSanPham.setText(getString(R.string.so_luong_san_pham_f, listHienTai.size()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            locSanPham(edtTimKiemSanPham.getText().toString().trim());
        }
    }

    @Override protected boolean requiresLogin(){return false;}

    @Override protected void onCloudChanged(){if(dsSanPham!=null)caiDatDanhSach();}

}
