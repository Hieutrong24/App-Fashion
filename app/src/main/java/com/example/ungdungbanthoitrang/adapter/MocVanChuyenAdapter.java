package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;

import java.util.List;

public class MocVanChuyenAdapter extends RecyclerView.Adapter<MocVanChuyenAdapter.MocViewHolder> {

    public static class MocItem {
        private final String tenMoc;
        private final String thoiGian;
        private final boolean daHoanThanh;

        public MocItem(String tenMoc, String thoiGian, boolean daHoanThanh) {
            this.tenMoc = tenMoc;
            this.thoiGian = thoiGian;
            this.daHoanThanh = daHoanThanh;
        }

        public String getTenMoc() {
            return tenMoc;
        }

        public String getThoiGian() {
            return thoiGian;
        }

        public boolean isDaHoanThanh() {
            return daHoanThanh;
        }
    }

    private final List<MocItem> danhSachMoc;

    public MocVanChuyenAdapter(List<MocItem> danhSachMoc) {
        this.danhSachMoc = danhSachMoc;
    }

    @NonNull
    @Override
    public MocViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_moc_van_chuyen, parent, false);
        return new MocViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MocViewHolder holder, int position) {
        MocItem item = danhSachMoc.get(position);
        holder.tvTenMoc.setText(item.getTenMoc());
        holder.tvThoiGian.setText(item.getThoiGian());

        if (item.isDaHoanThanh()) {
            holder.tvTenMoc.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.mau_chinh));
            holder.viewCham.setBackgroundResource(R.drawable.bg_danh_muc_tron_chon);
            holder.viewLine.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.mau_chinh));
        } else {
            holder.tvTenMoc.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.mau_chu_phu));
            holder.viewCham.setBackgroundResource(R.drawable.bg_danh_muc_tron);
            holder.viewLine.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.mau_duong_vien));
        }

        if (position == danhSachMoc.size() - 1) {
            holder.viewLine.setVisibility(View.GONE);
        } else {
            holder.viewLine.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public int getItemCount() {
        return danhSachMoc != null ? danhSachMoc.size() : 0;
    }

    public static class MocViewHolder extends RecyclerView.ViewHolder {
        View viewCham;
        View viewLine;
        TextView tvTenMoc;
        TextView tvThoiGian;

        public MocViewHolder(@NonNull View itemView) {
            super(itemView);
            viewCham = itemView.findViewById(R.id.view_cham_timeline);
            viewLine = itemView.findViewById(R.id.view_duong_noi_timeline);
            tvTenMoc = itemView.findViewById(R.id.tv_ten_moc);
            tvThoiGian = itemView.findViewById(R.id.tv_thoi_gian_moc);
        }
    }
}
