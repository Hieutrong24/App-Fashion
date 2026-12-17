package com.example.ungdungbanthoitrang.adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.ChuDeGiaoDien;

import java.util.List;

public class ChuDeGiaoDienAdapter extends RecyclerView.Adapter<ChuDeGiaoDienAdapter.ViewHolder> {

    public interface OnChuDeClickListener {
        void onChuDeClick(ChuDeGiaoDien chuDe);
    }

    private final List<ChuDeGiaoDien> danhSachChuDe;
    private final OnChuDeClickListener listener;

    public ChuDeGiaoDienAdapter(List<ChuDeGiaoDien> danhSachChuDe, OnChuDeClickListener listener) {
        this.danhSachChuDe = danhSachChuDe;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chu_de_da_luu, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChuDeGiaoDien chuDe = danhSachChuDe.get(position);
        holder.tvTenChuDe.setText(chuDe.getTenChuDe());
        holder.tvChiTietMau.setText(chuDe.getMauNen() + " | " + chuDe.getMauChuDao() + " | " + chuDe.getMauChu());

        setCircleColor(holder.viewMauNen, chuDe.getMauNen());
        setCircleColor(holder.viewMauChuDao, chuDe.getMauChuDao());
        setCircleColor(holder.viewMauChu, chuDe.getMauChu());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onChuDeClick(chuDe);
            }
        });
    }

    private void setCircleColor(View view, String hexColor) {
        try {
            int colorInt = Color.parseColor(hexColor);
            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.OVAL);
            drawable.setColor(colorInt);
            drawable.setStroke(1, Color.LTGRAY);
            view.setBackground(drawable);
        } catch (Exception e) {
            // fallback
        }
    }

    @Override
    public int getItemCount() {
        return danhSachChuDe != null ? danhSachChuDe.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenChuDe;
        TextView tvChiTietMau;
        View viewMauNen;
        View viewMauChuDao;
        View viewMauChu;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenChuDe = itemView.findViewById(R.id.tv_item_ten_chu_de);
            tvChiTietMau = itemView.findViewById(R.id.tv_item_chi_tiet_mau);
            viewMauNen = itemView.findViewById(R.id.view_mau_nen);
            viewMauChuDao = itemView.findViewById(R.id.view_mau_chu_dao);
            viewMauChu = itemView.findViewById(R.id.view_mau_chu);
        }
    }
}
