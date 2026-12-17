package com.example.ungdungbanthoitrang.adapter;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.DonHang;
import com.example.ungdungbanthoitrang.model.MucGioHang;
import com.example.ungdungbanthoitrang.model.SanPham;

import java.util.List;

public class DonHangAdapter extends RecyclerView.Adapter<DonHangAdapter.DonHangViewHolder> {

    public interface OnDonHangClickListener {
        void onXemChiTiet(DonHang donHang);
    }

    private final List<DonHang> danhSachDonHang;
    private final OnDonHangClickListener listener;

    public DonHangAdapter(List<DonHang> danhSachDonHang, OnDonHangClickListener listener) {
        this.danhSachDonHang = danhSachDonHang;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DonHangViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_don_hang, parent, false);
        return new DonHangViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull DonHangViewHolder holder, int position) {
        DonHang donHang = danhSachDonHang.get(position);
        holder.tvMaDon.setText(donHang.getMaDonHang());
        holder.tvTrangThai.setText(donHang.getTrangThai());

        if (donHang.getDanhSachSanPham() != null && !donHang.getDanhSachSanPham().isEmpty()) {
            MucGioHang itemDauTien = donHang.getDanhSachSanPham().get(0);
            holder.tvTenSanPham.setText(itemDauTien.getSanPham().getTenSanPham());

            String imgUrl = itemDauTien.getSanPham().getHinhAnh();
            if (imgUrl == null || imgUrl.isEmpty()) {
                if (itemDauTien.getSanPham().getId() != null) {
                    SanPham cached = com.example.ungdungbanthoitrang.repository.KhoDuLieuMau.timSanPhamTheoId(itemDauTien.getSanPham().getId());
                    if (cached != null && cached.getHinhAnh() != null && !cached.getHinhAnh().isEmpty()) {
                        imgUrl = cached.getHinhAnh();
                    }
                }
                if (imgUrl == null || imgUrl.isEmpty()) {
                    for (SanPham p : com.example.ungdungbanthoitrang.repository.KhoDuLieuMau.getDanhSachSanPham()) {
                        if (itemDauTien.getSanPham().getTenSanPham() != null && itemDauTien.getSanPham().getTenSanPham().equalsIgnoreCase(p.getTenSanPham())) {
                            imgUrl = p.getHinhAnh();
                            break;
                        }
                    }
                }
            }

            if (imgUrl != null && !imgUrl.isEmpty()) {
                holder.imgSanPham.setPadding(0, 0, 0, 0);
                com.bumptech.glide.Glide.with(holder.imgSanPham)
                        .load(imgUrl)
                        .centerCrop()
                        .placeholder(R.drawable.ic_thoi_trang_placeholder)
                        .into(holder.imgSanPham);
            } else {
                holder.imgSanPham.setImageResource(itemDauTien.getSanPham().getAnhResId());
            }

            int tongSoLuong = 0;
            for (MucGioHang m : donHang.getDanhSachSanPham()) {
                tongSoLuong += m.getSoLuong();
            }
            holder.tvSoLuongNgay.setText("SL: " + tongSoLuong + " | " + donHang.getNgayDat());
        }

        holder.tvTongTien.setText(SanPham.formatGia(donHang.getTongTien()));

        holder.btnXemChiTiet.setOnClickListener(v -> {
            if (listener != null) {
                listener.onXemChiTiet(donHang);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onXemChiTiet(donHang);
            }
        });
    }

    @Override
    public int getItemCount() {
        return danhSachDonHang != null ? danhSachDonHang.size() : 0;
    }

    public static class DonHangViewHolder extends RecyclerView.ViewHolder {
        TextView tvMaDon;
        TextView tvTrangThai;
        ImageView imgSanPham;
        TextView tvTenSanPham;
        TextView tvSoLuongNgay;
        TextView tvTongTien;
        Button btnXemChiTiet;

        public DonHangViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMaDon = itemView.findViewById(R.id.tv_item_ma_don);
            tvTrangThai = itemView.findViewById(R.id.tv_item_trang_thai);
            imgSanPham = itemView.findViewById(R.id.img_item_don_hang);
            tvTenSanPham = itemView.findViewById(R.id.tv_item_ten_san_pham);
            tvSoLuongNgay = itemView.findViewById(R.id.tv_item_so_luong_ngay);
            tvTongTien = itemView.findViewById(R.id.tv_item_tong_tien);
            btnXemChiTiet = itemView.findViewById(R.id.btn_item_xem_chi_tiet);
        }
    }
}
