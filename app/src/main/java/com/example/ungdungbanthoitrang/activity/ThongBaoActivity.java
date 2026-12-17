package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.ThongBaoAdapter;
import com.example.ungdungbanthoitrang.model.ThongBao;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaDocument;
import com.example.ungdungbanthoitrang.supabase.SupaSubscription;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ThongBaoActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private TextView btnDanhDauDaDoc;

    private TextView locTatCa;
    private TextView locDonHang;
    private TextView locKhuyenMai;

    private RecyclerView dsThongBao;
    private LinearLayout khungThongBaoTrong;

    private ThongBaoAdapter adapter;
    private final List<ThongBao> danhSachGoc = new ArrayList<>();
    private final List<ThongBao> danhSachHienTai = new ArrayList<>();
    private SupaSubscription listener;

    private String loaiBoLoc = "TAT_CA";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_thong_bao);

        if (SupabaseStore.auth.getUid() == null) {
            finish();
            return;
        }

        anhXaViews();
        caiDatSuKien();
        caiDatDanhSach();
        taiDanhSachThongBao();
    }

    private void anhXaViews() {
        btnQuayLai = findViewById(R.id.btn_quay_lai_thong_bao);
        btnDanhDauDaDoc = findViewById(R.id.btn_danh_dau_da_doc);

        locTatCa = findViewById(R.id.loc_tat_ca);
        locDonHang = findViewById(R.id.loc_don_hang);
        locKhuyenMai = findViewById(R.id.loc_khuyen_mai);

        dsThongBao = findViewById(R.id.ds_thong_bao);
        khungThongBaoTrong = findViewById(R.id.khung_thong_bao_trong);
    }

    private void caiDatDanhSach() {
        adapter = new ThongBaoAdapter(danhSachHienTai, thongBao -> {
            if (thongBao.getMaThongBao() != null && !thongBao.getMaThongBao().isEmpty()) {
                SupabaseStore.db.collection("ThongBao")
                        .document(thongBao.getMaThongBao())
                        .update(SupabaseStore.map("read", true, "readAt", System.currentTimeMillis()))
                        .addOnFailureListener(SupabaseStore::error);
            }

            String maDonHang = thongBao.getMaDonHang();
            if (maDonHang != null && !maDonHang.isEmpty()) {
                Intent intent = new Intent(ThongBaoActivity.this, ChiTietDonHangActivity.class);
                intent.putExtra("MA_DON_HANG", maDonHang);
                startActivity(intent);
            } else {
                new AlertDialog.Builder(ThongBaoActivity.this)
                        .setTitle(thongBao.getTieuDe())
                        .setMessage(thongBao.getNoiDung())
                        .setPositiveButton("Đóng", null)
                        .show();
            }
        });

        dsThongBao.setLayoutManager(new LinearLayoutManager(this));
        dsThongBao.setAdapter(adapter);
    }

    private void caiDatSuKien() {
        btnQuayLai.setOnClickListener(v -> finish());

        btnDanhDauDaDoc.setOnClickListener(v -> {
            for (ThongBao tb : danhSachGoc) {
                if (!tb.getDaDoc() && tb.getMaThongBao() != null) {
                    SupabaseStore.db.collection("ThongBao")
                            .document(tb.getMaThongBao())
                            .update(SupabaseStore.map("read", true, "readAt", System.currentTimeMillis()))
                            .addOnFailureListener(SupabaseStore::error);
                }
            }
            Toast.makeText(this, "Đã đánh dấu tất cả là đã đọc", Toast.LENGTH_SHORT).show();
        });

        locTatCa.setOnClickListener(v -> chonBoLoc("TAT_CA"));
        locDonHang.setOnClickListener(v -> chonBoLoc("DON_HANG"));
        locKhuyenMai.setOnClickListener(v -> chonBoLoc("KHUYEN_MAI"));
    }

    private void chonBoLoc(String loai) {
        loaiBoLoc = loai;
        locTatCa.setBackgroundResource("TAT_CA".equals(loai) ? R.drawable.bg_chip_chon : R.drawable.bg_chip_khong_chon);
        locTatCa.setTextColor(getResources().getColor("TAT_CA".equals(loai) ? R.color.white : R.color.mau_chu_chinh, getTheme()));

        locDonHang.setBackgroundResource("DON_HANG".equals(loai) ? R.drawable.bg_chip_chon : R.drawable.bg_chip_khong_chon);
        locDonHang.setTextColor(getResources().getColor("DON_HANG".equals(loai) ? R.color.white : R.color.mau_chu_chinh, getTheme()));

        locKhuyenMai.setBackgroundResource("KHUYEN_MAI".equals(loai) ? R.drawable.bg_chip_chon : R.drawable.bg_chip_khong_chon);
        locKhuyenMai.setTextColor(getResources().getColor("KHUYEN_MAI".equals(loai) ? R.color.white : R.color.mau_chu_chinh, getTheme()));

        locThongBao();
    }

    private void taiDanhSachThongBao() {
        listener = SupabaseStore.db.collection("ThongBao")
                .whereEqualTo("userId", SupabaseStore.auth.getUid())
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        SupabaseStore.error(error);
                        return;
                    }
                    danhSachGoc.clear();
                    if (snapshot != null) {
                        for (SupaDocument d : snapshot.getDocuments()) {
                            Map<String, Object> m = d.getData();
                            ThongBao tb = new ThongBao();
                            tb.setMaThongBao(d.getId());
                            tb.setMaTaiKhoan(SupabaseStore.str(m, "userId"));
                            tb.setTieuDe(SupabaseStore.str(m, "title"));
                            tb.setNoiDung(SupabaseStore.str(m, "body"));
                            tb.setMaDonHang(SupabaseStore.str(m, "orderId"));
                            tb.setNgayTao((long) SupabaseStore.num(m, "createdAt"));
                            tb.setDaDoc(SupabaseStore.bool(m, "read"));
                            danhSachGoc.add(tb);
                        }
                    }
                    danhSachGoc.sort((a, b) -> Long.compare(b.getNgayTao(), a.getNgayTao()));
                    locThongBao();
                });
    }

    private void locThongBao() {
        danhSachHienTai.clear();
        for (ThongBao tb : danhSachGoc) {
            boolean isDonHang = (tb.getMaDonHang() != null && !tb.getMaDonHang().isEmpty())
                    || (tb.getTieuDe() != null && tb.getTieuDe().toLowerCase().contains("đơn hàng"));

            if ("DON_HANG".equals(loaiBoLoc) && !isDonHang) continue;
            if ("KHUYEN_MAI".equals(loaiBoLoc) && isDonHang) continue;

            danhSachHienTai.add(tb);
        }

        if (danhSachHienTai.isEmpty()) {
            dsThongBao.setVisibility(View.GONE);
            khungThongBaoTrong.setVisibility(View.VISIBLE);
        } else {
            dsThongBao.setVisibility(View.VISIBLE);
            khungThongBaoTrong.setVisibility(View.GONE);
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    protected void onDestroy() {
        if (listener != null) listener.remove();
        super.onDestroy();
    }
}
