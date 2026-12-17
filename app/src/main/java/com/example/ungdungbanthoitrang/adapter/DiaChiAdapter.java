package com.example.ungdungbanthoitrang.adapter;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.DiaChiItem;

import java.util.List;

public class DiaChiAdapter extends RecyclerView.Adapter<DiaChiAdapter.DiaChiViewHolder> {

    public interface OnDiaChiListener {
        void onChinhSua(DiaChiItem item, int position);
        void onXoa(DiaChiItem item, int position);
        void onDatMacDinh(DiaChiItem item, int position);
        default void onChon(DiaChiItem item, int position) { }
    }

    private final List<DiaChiItem> danhSachDiaChi;
    private final OnDiaChiListener listener;

    public DiaChiAdapter(List<DiaChiItem> danhSachDiaChi, OnDiaChiListener listener) {
        this.danhSachDiaChi = danhSachDiaChi;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DiaChiViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_quan_ly_dia_chi, parent, false);
        return new DiaChiViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DiaChiViewHolder holder, @SuppressLint("RecyclerView") int position) {
        com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien.apDungMauChoViewTree(holder.itemView);
        DiaChiItem item = danhSachDiaChi.get(position);
        holder.txtTenNguoiNhan.setText(item.getTenNguoiNhan());
        holder.txtSoDienThoai.setText(item.getSoDienThoai());
        holder.txtDiaChiChiTiet.setText(item.getDiaChiChiTiet());
        holder.txtLoaiDiaChi.setText(item.getLoaiDiaChi());
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onChon(item, holder.getBindingAdapterPosition());
        });

        if (item.isMacDinh()) {
            holder.txtDiaChiMacDinh.setVisibility(View.VISIBLE);
            holder.btnDatMacDinh.setVisibility(View.GONE);
        } else {
            holder.txtDiaChiMacDinh.setVisibility(View.GONE);
            holder.btnDatMacDinh.setVisibility(View.VISIBLE);
        }

        holder.btnChinhSua.setOnClickListener(v -> {
            if (listener != null) listener.onChinhSua(item, holder.getBindingAdapterPosition());
        });

        holder.btnXoa.setOnClickListener(v -> {
            if (listener != null) listener.onXoa(item, holder.getBindingAdapterPosition());
        });

        holder.btnDatMacDinh.setOnClickListener(v -> {
            if (listener != null) listener.onDatMacDinh(item, holder.getBindingAdapterPosition());
        });
    }

    @Override
    public int getItemCount() {
        return danhSachDiaChi != null ? danhSachDiaChi.size() : 0;
    }

    public static class DiaChiViewHolder extends RecyclerView.ViewHolder {
        TextView txtTenNguoiNhan;
        TextView txtSoDienThoai;
        TextView txtDiaChiChiTiet;
        TextView txtLoaiDiaChi;
        TextView txtDiaChiMacDinh;
        TextView btnChinhSua;
        TextView btnXoa;
        TextView btnDatMacDinh;

        public DiaChiViewHolder(@NonNull View itemView) {
            super(itemView);
            txtTenNguoiNhan = itemView.findViewById(R.id.txt_ten_nguoi_nhan);
            txtSoDienThoai = itemView.findViewById(R.id.txt_so_dien_thoai);
            txtDiaChiChiTiet = itemView.findViewById(R.id.txt_dia_chi_chi_tiet);
            txtLoaiDiaChi = itemView.findViewById(R.id.txt_loai_dia_chi);
            txtDiaChiMacDinh = itemView.findViewById(R.id.txt_dia_chi_mac_dinh);
            btnChinhSua = itemView.findViewById(R.id.btn_chinh_sua_dia_chi);
            btnXoa = itemView.findViewById(R.id.btn_xoa_dia_chi);
            btnDatMacDinh = itemView.findViewById(R.id.btn_dat_mac_dinh);
        }
    }
}
