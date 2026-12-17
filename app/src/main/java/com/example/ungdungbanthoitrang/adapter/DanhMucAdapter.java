package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.DanhMuc;

import java.util.List;

public class DanhMucAdapter extends RecyclerView.Adapter<DanhMucAdapter.DanhMucViewHolder> {

    public interface OnDanhMucClickListener {
        void onDanhMucClick(DanhMuc danhMuc);
    }

    private final List<DanhMuc> danhSachDanhMuc;
    private OnDanhMucClickListener listener;
    private boolean isCompact = false;

    public DanhMucAdapter(List<DanhMuc> danhSachDanhMuc) {
        this.danhSachDanhMuc = danhSachDanhMuc;
    }

    public DanhMucAdapter(List<DanhMuc> danhSachDanhMuc, OnDanhMucClickListener listener) {
        this.danhSachDanhMuc = danhSachDanhMuc;
        this.listener = listener;
    }

    public DanhMucAdapter(List<DanhMuc> danhSachDanhMuc, boolean isCompact, OnDanhMucClickListener listener) {
        this.danhSachDanhMuc = danhSachDanhMuc;
        this.isCompact = isCompact;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DanhMucViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutRes = isCompact ? R.layout.item_danh_muc_trang_chu : R.layout.item_danh_muc;
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutRes, parent, false);
        return new DanhMucViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DanhMucViewHolder holder, int position) {
        com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien.apDungMauChoViewTree(holder.itemView);
        DanhMuc danhMuc = danhSachDanhMuc.get(position);
        holder.tvTenDanhMuc.setText(danhMuc.getTenHienThi());
        String imageUrl = danhMuc.getImageUrl();
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            holder.imgDanhMuc.setImageResource(danhMuc.getIconResId());
        } else {
            com.bumptech.glide.Glide.with(holder.imgDanhMuc)
                    .load(imageUrl)
                    .centerCrop()
                    .placeholder(danhMuc.getIconResId())
                    .error(danhMuc.getIconResId())
                    .into(holder.imgDanhMuc);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDanhMucClick(danhMuc);
            }
        });
    }

    @Override
    public int getItemCount() {
        return danhSachDanhMuc != null ? danhSachDanhMuc.size() : 0;
    }

    public static class DanhMucViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenDanhMuc;
        ImageView imgDanhMuc;

        public DanhMucViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenDanhMuc = itemView.findViewById(R.id.tv_ten_danh_muc);
            imgDanhMuc = itemView.findViewById(R.id.img_danh_muc);
        }
    }
}
