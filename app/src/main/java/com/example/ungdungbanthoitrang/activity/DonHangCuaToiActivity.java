package com.example.ungdungbanthoitrang.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.DonHangAdapter;
import com.example.ungdungbanthoitrang.model.DonHang;
import com.example.ungdungbanthoitrang.repository.QuanLyDonHang;

import java.util.ArrayList;
import java.util.List;

public class DonHangCuaToiActivity extends DataActivity {

    private ImageButton btnQuayLaiDonHang;
    private RecyclerView dsDonHang;
    private LinearLayout khungDonHangTrong;

    private TextView tabTatCa;
    private TextView tabChoXacNhan;
    private TextView tabDangXuLy;
    private TextView tabDangGiao;
    private TextView tabDaGiao;
    private TextView tabDaHuy;

    private DonHangAdapter adapter;
    private List<DonHang> listTatCa;
    private List<DonHang> listHienThi;
    private String trangThaiHienTai = "Tất cả";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_don_hang_cua_toi);
        anhXaViews();
        caiDatDanhSach();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLaiDonHang = findViewById(R.id.btn_quay_lai_don_hang);
        dsDonHang = findViewById(R.id.ds_don_hang);
        khungDonHangTrong = findViewById(R.id.khung_don_hang_trong);

        tabTatCa = findViewById(R.id.tab_tat_ca);
        tabChoXacNhan = findViewById(R.id.tab_cho_xac_nhan);
        tabDangXuLy = findViewById(R.id.tab_dang_xu_ly);
        tabDangGiao = findViewById(R.id.tab_dang_giao);
        tabDaGiao = findViewById(R.id.tab_da_giao);
        tabDaHuy = findViewById(R.id.tab_da_huy);
    }

    private void caiDatDanhSach() {
        listTatCa = QuanLyDonHang.getDanhSachDonHang();
        listHienThi = new ArrayList<>(listTatCa);

        adapter = new DonHangAdapter(listHienThi, donHang -> {
            Intent intent = new Intent(DonHangCuaToiActivity.this, ChiTietDonHangActivity.class);
            intent.putExtra("MA_DON_HANG", donHang.getMaDonHang());
            startActivity(intent);
        });

        dsDonHang.setLayoutManager(new LinearLayoutManager(this));
        dsDonHang.setAdapter(adapter);

        capNhatTrangThaiTrong();
    }

    private void caiDatSuKien() {
        btnQuayLaiDonHang.setOnClickListener(v -> finish());

        TextView[] tabs = {tabTatCa, tabChoXacNhan, tabDangXuLy, tabDangGiao, tabDaGiao, tabDaHuy};
        String[] trangThais = {"Tất cả", "Chờ xác nhận", "Đang xử lý", "Đang giao", "Đã giao", "Đã hủy"};

        for (int i = 0; i < tabs.length; i++) {
            final int index = i;
            tabs[i].setOnClickListener(v -> {
                trangThaiHienTai = trangThais[index];
                highlightTab(tabs, index);
                locDonHangTheoTrangThai(trangThaiHienTai);
            });
        }
    }

    private void highlightTab(TextView[] tabs, int selectedIndex) {
        for (int i = 0; i < tabs.length; i++) {
            if (i == selectedIndex) {
                tabs[i].setBackgroundResource(R.drawable.bg_chip_chon);
                tabs[i].setTextColor(Color.WHITE);
            } else {
                tabs[i].setBackgroundResource(R.drawable.bg_chip_khong_chon);
                tabs[i].setTextColor(ContextCompat.getColor(this, R.color.mau_chu_chinh));
            }
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private void locDonHangTheoTrangThai(String trangThai) {
        listHienThi.clear();
        if ("Tất cả".equals(trangThai)) {
            listHienThi.addAll(listTatCa);
        } else {
            for (DonHang dh : listTatCa) {
                if (dh.getTrangThai() != null && dh.getTrangThai().equalsIgnoreCase(trangThai)) {
                    listHienThi.add(dh);
                }
            }
        }
        adapter.notifyDataSetChanged();
        capNhatTrangThaiTrong();
    }

    private void capNhatTrangThaiTrong() {
        if (listHienThi == null || listHienThi.isEmpty()) {
            dsDonHang.setVisibility(View.GONE);
            khungDonHangTrong.setVisibility(View.VISIBLE);
        } else {
            dsDonHang.setVisibility(View.VISIBLE);
            khungDonHangTrong.setVisibility(View.GONE);
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    protected void onResume() {
        super.onResume();
        listTatCa = QuanLyDonHang.getDanhSachDonHang();
        locDonHangTheoTrangThai(trangThaiHienTai);
    }

    @Override protected void onCloudChanged(){if(listHienThi!=null)locDonHangTheoTrangThai(trangThaiHienTai);}

}
