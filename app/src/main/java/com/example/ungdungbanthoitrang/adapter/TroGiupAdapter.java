package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.DanhMucTroGiup;

import java.util.List;

public class TroGiupAdapter extends RecyclerView.Adapter<TroGiupAdapter.TroGiupViewHolder> {

    public interface OnTroGiupClickListener {
        void onDanhMucClick(DanhMucTroGiup danhMuc);
    }

    private final List<DanhMucTroGiup> danhSachDanhMuc;
    private final OnTroGiupClickListener listener;

    public TroGiupAdapter(List<DanhMucTroGiup> danhSachDanhMuc, OnTroGiupClickListener listener) {
        this.danhSachDanhMuc = danhSachDanhMuc;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TroGiupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_danh_muc_tro_giup, parent, false);
        return new TroGiupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TroGiupViewHolder holder, int position) {
        DanhMucTroGiup dm = danhSachDanhMuc.get(position);
        holder.tvTieuDe.setText(dm.getTieuDe());
        holder.tvMoTa.setText(dm.getMoTa());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDanhMucClick(dm);
            }
        });
    }

    @Override
    public int getItemCount() {
        return danhSachDanhMuc != null ? danhSachDanhMuc.size() : 0;
    }

    public static class TroGiupViewHolder extends RecyclerView.ViewHolder {
        TextView tvTieuDe;
        TextView tvMoTa;

        public TroGiupViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTieuDe = itemView.findViewById(R.id.tv_item_tieu_de_danh_muc);
            tvMoTa = itemView.findViewById(R.id.tv_item_mo_ta_danh_muc);
        }
    }
}
