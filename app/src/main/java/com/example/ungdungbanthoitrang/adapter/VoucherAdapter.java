package com.example.ungdungbanthoitrang.adapter;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.activity.ChiTietMaGiamGiaActivity;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.model.VoucherItem;

import java.util.List;

public class VoucherAdapter extends RecyclerView.Adapter<VoucherAdapter.VoucherViewHolder> {

    public interface OnVoucherSelectListener {
        void onSuDungVoucher(VoucherItem voucher);
    }

    private final List<VoucherItem> danhSachVoucher;
    private final OnVoucherSelectListener listener;

    public VoucherAdapter(List<VoucherItem> danhSachVoucher, OnVoucherSelectListener listener) {
        this.danhSachVoucher = danhSachVoucher;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VoucherViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ma_giam_gia, parent, false);
        return new VoucherViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VoucherViewHolder holder, @SuppressLint("RecyclerView") int position) {
        VoucherItem v = danhSachVoucher.get(position);
        holder.txtTenMa.setText(v.getMaGiamGia());
        holder.txtGiaTriGiam.setText(v.getTenVoucher());
        holder.txtDieuKien.setText("Đơn hàng tối thiểu " + SanPham.formatGia(v.getMinDonHang()));
        holder.txtHanSuDung.setText(v.getHanSuDung());

        holder.btnSuDung.setOnClickListener(view -> {
            if (listener != null) {
                listener.onSuDungVoucher(v);
            }
        });

        holder.itemView.setOnClickListener(view -> {
            android.content.Context context = view.getContext();
            Intent intent = new Intent(context, ChiTietMaGiamGiaActivity.class);
            intent.putExtra("MA_VOUCHER", v.getMaGiamGia());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return danhSachVoucher != null ? danhSachVoucher.size() : 0;
    }

    public static class VoucherViewHolder extends RecyclerView.ViewHolder {
        TextView txtTenMa;
        TextView txtGiaTriGiam;
        TextView txtDieuKien;
        TextView txtHanSuDung;
        TextView txtTrangThaiMa;
        Button btnSuDung;

        public VoucherViewHolder(@NonNull View itemView) {
            super(itemView);
            txtTenMa = itemView.findViewById(R.id.txt_ten_ma);
            txtGiaTriGiam = itemView.findViewById(R.id.txt_gia_tri_giam);
            txtDieuKien = itemView.findViewById(R.id.txt_dieu_kien);
            txtHanSuDung = itemView.findViewById(R.id.txt_han_su_dung);
            txtTrangThaiMa = itemView.findViewById(R.id.txt_trang_thai_ma);
            btnSuDung = itemView.findViewById(R.id.btn_su_dung_ma);
        }
    }
}
