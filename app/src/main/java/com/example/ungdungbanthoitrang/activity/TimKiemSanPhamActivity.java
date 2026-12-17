package com.example.ungdungbanthoitrang.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.QuanLyTimKiemTam;

import java.util.List;

public class TimKiemSanPhamActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private EditText edtTuKhoa;
    private TextView btnTimKiem;
    private RecyclerView rvLichSuTimKiem;
    private TextView btnXoaLichSu;
    private RecyclerView rvTuKhoaPhoBien;

    private List<String> danhSachLichSu;
    private LichSuSearchAdapter lichSuAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tim_kiem_san_pham);

        anhXaViews();
        caiDatDanhSach();
        caiDatSuKien();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        edtTuKhoa = findViewById(R.id.edt_tu_khoa);
        btnTimKiem = findViewById(R.id.btn_tim_kiem);
        rvLichSuTimKiem = findViewById(R.id.rv_lich_su_tim_kiem);
        btnXoaLichSu = findViewById(R.id.btn_xoa_lich_su);
        rvTuKhoaPhoBien = findViewById(R.id.rv_tu_khoa_pho_bien);
    }

    private void caiDatDanhSach() {
        danhSachLichSu = QuanLyTimKiemTam.getLichSuTimKiem();
        lichSuAdapter = new LichSuSearchAdapter(danhSachLichSu, new LichSuSearchAdapter.OnLichSuListener() {
            @Override
            public void onTuKhoaClick(String tuKhoa) {
                thucHienTimKiem(tuKhoa);
            }

            @SuppressLint("NotifyDataSetChanged")
            @Override
            public void onXoaItem(String tuKhoa) {
                QuanLyTimKiemTam.xoaTuKhoa(tuKhoa);
                lichSuAdapter.notifyDataSetChanged();
            }
        });

        rvLichSuTimKiem.setLayoutManager(new LinearLayoutManager(this));
        rvLichSuTimKiem.setAdapter(lichSuAdapter);

        
        List<String> phoBien = new java.util.ArrayList<>();
        phoBien.add("Áo thun nam");
        phoBien.add("Váy nữ");
        phoBien.add("Quần jean");
        phoBien.add("Áo sơ mi");
        phoBien.add("Áo khoác");
        phoBien.add("Giày thể thao");

        LichSuSearchAdapter phoBienAdapter = new LichSuSearchAdapter(phoBien, new LichSuSearchAdapter.OnLichSuListener() {
            @Override
            public void onTuKhoaClick(String tuKhoa) {
                thucHienTimKiem(tuKhoa);
            }

            @Override
            public void onXoaItem(String tuKhoa) {
                
            }
        });
        rvTuKhoaPhoBien.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvTuKhoaPhoBien.setAdapter(phoBienAdapter);
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        btnTimKiem.setOnClickListener(v -> {
            String tuKhoa = edtTuKhoa.getText().toString().trim();
            if (!tuKhoa.isEmpty()) {
                thucHienTimKiem(tuKhoa);
            } else {
                Toast.makeText(this, "Vui lòng nhập từ khóa tìm kiếm", Toast.LENGTH_SHORT).show();
            }
        });

        edtTuKhoa.setOnEditorActionListener((v, actionId, event) -> {
            String tuKhoa = edtTuKhoa.getText().toString().trim();
            if (!tuKhoa.isEmpty()) {
                thucHienTimKiem(tuKhoa);
                return true;
            }
            return false;
        });

        btnXoaLichSu.setOnClickListener(v -> {
            QuanLyTimKiemTam.xoaTatCa();
            if (lichSuAdapter != null) {
                lichSuAdapter.notifyDataSetChanged();
            }
            Toast.makeText(this, "Đã xóa lịch sử tìm kiếm", Toast.LENGTH_SHORT).show();
        });
    }

    private void thucHienTimKiem(String tuKhoa) {
        QuanLyTimKiemTam.themTuKhoa(tuKhoa);
        Intent intent = new Intent(TimKiemSanPhamActivity.this, KetQuaTimKiemActivity.class);
        intent.putExtra("TU_KHOA", tuKhoa);
        startActivity(intent);
    }

    public static class LichSuSearchAdapter extends RecyclerView.Adapter<LichSuSearchAdapter.ViewHolder> {
        public interface OnLichSuListener {
            void onTuKhoaClick(String tuKhoa);
            void onXoaItem(String tuKhoa);
        }

        private final List<String> list;
        private final OnLichSuListener listener;

        public LichSuSearchAdapter(List<String> list, OnLichSuListener listener) {
            this.list = list;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_1, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String item = list.get(position);
            TextView tv = (TextView) holder.itemView;
            tv.setText(item);
            tv.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.mau_chu_chinh));
            tv.setPadding(16, 16, 16, 16);
            tv.setOnClickListener(v -> {
                if (listener != null) listener.onTuKhoaClick(item);
            });
        }

        @Override
        public int getItemCount() {
            return list != null ? list.size() : 0;
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
            }
        }
    }

    @Override protected boolean requiresLogin(){return false;}
}
