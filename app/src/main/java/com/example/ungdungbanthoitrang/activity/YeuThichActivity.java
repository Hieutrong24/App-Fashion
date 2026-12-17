package com.example.ungdungbanthoitrang.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.YeuThichAdapter;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.QuanLyYeuThich;

import java.util.List;

public class YeuThichActivity extends DataActivity {

    private ImageButton btnQuayLaiYeuThich;
    private RecyclerView dsSanPhamYeuThich;
    private LinearLayout khungYeuThichTrong;
    private Button btnTroVeMuaSam;

    private YeuThichAdapter adapter;
    private List<SanPham> listYeuThich;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_yeu_thich);
        anhXaViews();
        caiDatDanhSach();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLaiYeuThich = findViewById(R.id.btn_quay_lai_yeu_thich);
        dsSanPhamYeuThich = findViewById(R.id.ds_san_pham_yeu_thich);
        khungYeuThichTrong = findViewById(R.id.khung_yeu_thich_trong);
        btnTroVeMuaSam = findViewById(R.id.btn_tro_ve_mua_sam);
    }

    private void caiDatDanhSach() {
        listYeuThich = QuanLyYeuThich.getDanhSachYeuThich();

        adapter = new YeuThichAdapter(listYeuThich, new YeuThichAdapter.OnYeuThichListener() {
            @Override
            public void onItemClick(SanPham sanPham) {
                Intent intent = new Intent(YeuThichActivity.this, ChiTietSanPhamActivity.class);
                intent.putExtra("MA_SAN_PHAM", sanPham.getId());
                startActivity(intent);
            }

            @SuppressLint("NotifyDataSetChanged")
            @Override
            public void onXoaClick(SanPham sanPham, int position) {
                QuanLyYeuThich.xoaKhoiYeuThich(sanPham).addOnSuccessListener(YeuThichActivity.this, ignored -> {
                    adapter.notifyDataSetChanged();
                    kiemTraTrangThaiTrong();
                    Toast.makeText(YeuThichActivity.this, "Đã xóa khỏi sản phẩm yêu thích", Toast.LENGTH_SHORT).show();
                });
            }
        });

        dsSanPhamYeuThich.setLayoutManager(new LinearLayoutManager(this));
        dsSanPhamYeuThich.setAdapter(adapter);

        kiemTraTrangThaiTrong();
    }

    private void kiemTraTrangThaiTrong() {
        if (listYeuThich == null || listYeuThich.isEmpty()) {
            dsSanPhamYeuThich.setVisibility(View.GONE);
            khungYeuThichTrong.setVisibility(View.VISIBLE);
        } else {
            dsSanPhamYeuThich.setVisibility(View.VISIBLE);
            khungYeuThichTrong.setVisibility(View.GONE);
        }
    }

    private void caiDatSuKien() {
        btnQuayLaiYeuThich.setOnClickListener(v -> finish());

        btnTroVeMuaSam.setOnClickListener(v -> finish());
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
            kiemTraTrangThaiTrong();
        }
    }
}
