package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.PhuongThucThanhToanItem;

import java.util.List;

public class PhuongThucThanhToanDaLuuAdapter extends RecyclerView.Adapter<PhuongThucThanhToanDaLuuAdapter.ThanhToanViewHolder> {

    public interface OnThanhToanDaLuuListener {
        void onChonMacDinh(PhuongThucThanhToanItem item);
        void onXoa(PhuongThucThanhToanItem item);
    }

    private final List<PhuongThucThanhToanItem> danhSachThanhToan;
    private final OnThanhToanDaLuuListener listener;
    private boolean actionsEnabled = true;

    public PhuongThucThanhToanDaLuuAdapter(List<PhuongThucThanhToanItem> danhSachThanhToan, OnThanhToanDaLuuListener listener) {
        this.danhSachThanhToan = danhSachThanhToan;
        this.listener = listener;
    }

    public void setActionsEnabled(boolean actionsEnabled) {
        this.actionsEnabled = actionsEnabled;
    }

    @NonNull
    @Override
    public ThanhToanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_phuong_thuc_thanh_toan_da_luu, parent, false);
        return new ThanhToanViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ThanhToanViewHolder holder, int position) {
        PhuongThucThanhToanItem item = danhSachThanhToan.get(position);
        holder.txtTenPhuongThuc.setText(item.getTenPhuongThuc());
        holder.txtThongTinThanhToan.setText(item.getThongTinChe());
        holder.txtThongTinThanhToan.setVisibility(item.getThongTinChe().isEmpty() ? View.GONE : View.VISIBLE);

        if (item.isMacDinh()) {
            holder.txtPhuongThucMacDinh.setVisibility(View.VISIBLE);
            holder.btnChonMacDinh.setVisibility(View.GONE);
        } else {
            holder.txtPhuongThucMacDinh.setVisibility(View.GONE);
            holder.btnChonMacDinh.setVisibility(View.VISIBLE);
        }

        holder.btnChonMacDinh.setEnabled(actionsEnabled);
        holder.btnXoa.setEnabled(actionsEnabled);
        holder.btnChonMacDinh.setOnClickListener(v -> listener.onChonMacDinh(item));
        holder.btnXoa.setOnClickListener(v -> listener.onXoa(item));
    }

    @Override
    public int getItemCount() {
        return danhSachThanhToan != null ? danhSachThanhToan.size() : 0;
    }

    public static class ThanhToanViewHolder extends RecyclerView.ViewHolder {
        ImageView imgBieuTuong;
        TextView txtTenPhuongThuc;
        TextView txtThongTinThanhToan;
        TextView txtPhuongThucMacDinh;
        TextView btnChonMacDinh;
        TextView btnXoa;

        public ThanhToanViewHolder(@NonNull View itemView) {
            super(itemView);
            imgBieuTuong = itemView.findViewById(R.id.img_bieu_tuong_thanh_toan);
            txtTenPhuongThuc = itemView.findViewById(R.id.txt_ten_phuong_thuc);
            txtThongTinThanhToan = itemView.findViewById(R.id.txt_thong_tin_thanh_toan);
            txtPhuongThucMacDinh = itemView.findViewById(R.id.txt_phuong_thuc_mac_dinh);
            btnChonMacDinh = itemView.findViewById(R.id.btn_chon_mac_dinh);
            btnXoa = itemView.findViewById(R.id.btn_xoa_phuong_thuc);
        }
    }
}
