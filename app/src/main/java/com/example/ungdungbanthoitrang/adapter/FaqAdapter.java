package com.example.ungdungbanthoitrang.adapter;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.CauHoi;

import java.util.List;

public class FaqAdapter extends RecyclerView.Adapter<FaqAdapter.FaqViewHolder> {

    private final List<CauHoi> danhSachCauHoi;

    public FaqAdapter(List<CauHoi> danhSachCauHoi) {
        this.danhSachCauHoi = danhSachCauHoi;
    }

    @NonNull
    @Override
    public FaqViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cau_hoi_thuong_gap, parent, false);
        return new FaqViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FaqViewHolder holder, @SuppressLint("RecyclerView") int position) {
        CauHoi ch = danhSachCauHoi.get(position);
        holder.tvCauHoi.setText(ch.getCauHoi());
        holder.tvCauTraLoi.setText(ch.getCauTraLoi());

        if (ch.isMoRong()) {
            holder.tvCauTraLoi.setVisibility(View.VISIBLE);
            holder.tvMuiTen.setText("▲");
        } else {
            holder.tvCauTraLoi.setVisibility(View.GONE);
            holder.tvMuiTen.setText("▼");
        }

        holder.itemView.setOnClickListener(v -> {
            boolean trangThaiMoi = !ch.isMoRong();
            ch.setMoRong(trangThaiMoi);
            notifyItemChanged(position);
        });
    }

    @Override
    public int getItemCount() {
        return danhSachCauHoi != null ? danhSachCauHoi.size() : 0;
    }

    public static class FaqViewHolder extends RecyclerView.ViewHolder {
        TextView tvCauHoi;
        TextView tvCauTraLoi;
        TextView tvMuiTen;

        public FaqViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCauHoi = itemView.findViewById(R.id.tv_item_cau_hoi);
            tvCauTraLoi = itemView.findViewById(R.id.tv_item_cau_tra_loi);
            tvMuiTen = itemView.findViewById(R.id.tv_item_mui_ten);
        }
    }
}
