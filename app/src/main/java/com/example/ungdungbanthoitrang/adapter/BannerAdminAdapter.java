package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.BannerQuangCao;

import java.util.List;

public class BannerAdminAdapter extends RecyclerView.Adapter<BannerAdminAdapter.ViewHolder> {

    public interface OnBannerAdminClickListener {
        void onSuaBannerClick(BannerQuangCao banner);
    }

    private final List<BannerQuangCao> danhSachBanner;
    private final OnBannerAdminClickListener listener;

    public BannerAdminAdapter(List<BannerQuangCao> danhSachBanner, OnBannerAdminClickListener listener) {
        this.danhSachBanner = danhSachBanner;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_banner_admin, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BannerQuangCao banner = danhSachBanner.get(position);
        holder.tvTieuDe.setText(banner.getTieuDe());
        holder.tvLoai.setText((banner.isVideo() ? "Video" : "Hình ảnh")
                + " · Thứ tự " + banner.getThuTu());
        boolean active = banner.isHoatDong();
        int statusColor = active ? 0xFF15803D : 0xFF64748B;
        holder.tvTrangThai.setText(active ? "Đang hoạt động" : "Đã ẩn");
        holder.tvTrangThai.setTextColor(statusColor);
        GradientDrawable statusBackground = new GradientDrawable();
        statusBackground.setColor(active ? 0xFFDCFCE7 : 0xFFF1F5F9);
        statusBackground.setCornerRadius(holder.tvTrangThai.getResources()
                .getDisplayMetrics().density * 12);
        holder.tvTrangThai.setBackground(statusBackground);

        if (banner.getDuongDanAnh() != null && !banner.getDuongDanAnh().isEmpty()) {
            Glide.with(holder.imgThumb)
                    .load(banner.getDuongDanAnh())
                    .placeholder(R.drawable.bg_banner_quang_cao)
                    .error(R.drawable.bg_banner_quang_cao)
                    .into(holder.imgThumb);
        } else {
            Glide.with(holder.imgThumb).clear(holder.imgThumb);
            holder.imgThumb.setImageResource(R.drawable.bg_banner_quang_cao);
        }

        holder.btnSua.setContentDescription("Sửa banner " + banner.getTieuDe());
        holder.btnSua.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSuaBannerClick(banner);
            }
        });
    }

    @Override
    public int getItemCount() {
        return danhSachBanner != null ? danhSachBanner.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgThumb;
        TextView tvTieuDe;
        TextView tvLoai;
        TextView tvTrangThai;
        Button btnSua;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumb = itemView.findViewById(R.id.img_banner_thumb);
            tvTieuDe = itemView.findViewById(R.id.tv_item_tieu_de_banner);
            tvLoai = itemView.findViewById(R.id.tv_item_loai_banner);
            tvTrangThai = itemView.findViewById(R.id.tv_item_trang_thai_banner);
            btnSua = itemView.findViewById(R.id.btn_sua_banner);
        }
    }
}
