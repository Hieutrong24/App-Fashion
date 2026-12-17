package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.SanPham;

import java.util.List;

public class YeuThichAdapter extends RecyclerView.Adapter<YeuThichAdapter.YeuThichViewHolder> {

    public interface OnYeuThichListener {
        void onItemClick(SanPham sanPham);
        void onXoaClick(SanPham sanPham, int position);
    }

    private final List<SanPham> danhSachYeuThich;
    private final OnYeuThichListener listener;

    public YeuThichAdapter(List<SanPham> danhSachYeuThich, OnYeuThichListener listener) {
        this.danhSachYeuThich = danhSachYeuThich;
        this.listener = listener;
    }

    @NonNull
    @Override
    public YeuThichViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_san_pham_yeu_thich, parent, false);
        return new YeuThichViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull YeuThichViewHolder holder, int position) {
        com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien.apDungMauChoViewTree(holder.itemView);
        SanPham sanPham = danhSachYeuThich.get(position);
        holder.tvTen.setText(sanPham.getTenSanPham());
        holder.tvGia.setText(sanPham.getGiaSanPham());
        com.bumptech.glide.Glide.with(holder.imgAnh).load(sanPham.getHinhAnh()).placeholder(sanPham.getAnhResId()).into(holder.imgAnh);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(sanPham);
            }
        });

        holder.btnXoa.setOnClickListener(v -> {
            if (listener != null) {
                listener.onXoaClick(sanPham, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return danhSachYeuThich != null ? danhSachYeuThich.size() : 0;
    }

    public static class YeuThichViewHolder extends RecyclerView.ViewHolder {
        TextView tvTen;
        TextView tvGia;
        ImageView imgAnh;
        ImageButton btnXoa;

        public YeuThichViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTen = itemView.findViewById(R.id.tv_ten_san_pham_yeu_thich);
            tvGia = itemView.findViewById(R.id.tv_gia_san_pham_yeu_thich);
            imgAnh = itemView.findViewById(R.id.img_san_pham_yeu_thich);
            btnXoa = itemView.findViewById(R.id.btn_xoa_yeu_thich);
        }
    }
}
