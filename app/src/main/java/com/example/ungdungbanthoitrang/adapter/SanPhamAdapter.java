package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.QuanLyYeuThich;

import java.util.List;
import java.util.Locale;

public class SanPhamAdapter extends RecyclerView.Adapter<SanPhamAdapter.SanPhamViewHolder> {

    public interface OnSanPhamClickListener {
        void onSanPhamClick(SanPham sanPham);
        void onYeuThichClick(SanPham sanPham, int position);
    }

    private final List<SanPham> danhSachSanPham;
    private OnSanPhamClickListener listener;

    public SanPhamAdapter(List<SanPham> danhSachSanPham) {
        this.danhSachSanPham = danhSachSanPham;
    }

    public SanPhamAdapter(List<SanPham> danhSachSanPham, OnSanPhamClickListener listener) {
        this.danhSachSanPham = danhSachSanPham;
        this.listener = listener;
    }

    @NonNull
    @Override
    public SanPhamViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_san_pham, parent, false);
        return new SanPhamViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SanPhamViewHolder holder, int position) {
        com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien.apDungMauChoViewTree(holder.itemView);
        SanPham sanPham = danhSachSanPham.get(position);
        holder.tvTenSanPham.setText(sanPham.getTenSanPham());
        hienThiThongKe(holder, sanPham);
        double salePrice = sanPham.getGiaSo();
        holder.tvGiaSanPham.setText(SanPham.formatGia(salePrice));
        double listPrice = sanPham.getGiaNiemYetSo();
        boolean discounted = listPrice > salePrice;
        holder.tvGiaNiemYet.setTextColor(android.graphics.Color.parseColor("#6B7280"));
        if (discounted) {
            holder.tvGiaNiemYet.setVisibility(View.VISIBLE);
            holder.tvGiamGia.setVisibility(View.VISIBLE);
            holder.tvGiaNiemYet.setText(SanPham.formatGia(listPrice));
            holder.tvGiaSanPham.setTextColor(android.graphics.Color.parseColor("#B91C1C"));
            holder.tvGiamGia.setTextColor(android.graphics.Color.parseColor("#B91C1C"));
            holder.tvGiaNiemYet.setPaintFlags(
                    holder.tvGiaNiemYet.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvGiamGia.setText("-" + Math.round((listPrice - salePrice) * 100 / listPrice) + "%");
        } else {
            holder.tvGiaSanPham.setTextColor(android.graphics.Color.parseColor("#374151"));
            holder.tvGiaNiemYet.setVisibility(View.INVISIBLE);
            holder.tvGiamGia.setVisibility(View.GONE);
        }
        com.bumptech.glide.Glide.with(holder.imgSanPham).load(sanPham.getHinhAnh()).placeholder(sanPham.getAnhResId()).into(holder.imgSanPham);

        boolean isYeuThich = QuanLyYeuThich.isYeuThich(sanPham);
        if (isYeuThich) {
            holder.btnYeuThichSanPham.setImageResource(R.drawable.ic_yeu_thich_day);
        } else {
            holder.btnYeuThichSanPham.setImageResource(R.drawable.ic_yeu_thich);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSanPhamClick(sanPham);
            }
        });

        holder.btnYeuThichSanPham.setOnClickListener(v -> {
            if(!com.example.ungdungbanthoitrang.repository.SupabaseStore.ready){holder.itemView.getContext().startActivity(new android.content.Intent(holder.itemView.getContext(),com.example.ungdungbanthoitrang.activity.DangNhapActivity.class));return;}
            QuanLyYeuThich.toggleYeuThich(sanPham).addOnSuccessListener(favorite -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) notifyItemChanged(pos);
                if (listener != null) listener.onYeuThichClick(sanPham, pos);
            });
        });
    }

    private void hienThiThongKe(SanPhamViewHolder holder, SanPham sanPham) {
        SpannableStringBuilder text = new SpannableStringBuilder();
        int reviewCount = sanPham.getSoLuotDanhGia();
        int soldCount = sanPham.getSoLuongDaBan();

        if (reviewCount > 0) {
            text.append("★ ");
            String rating = String.format(new Locale("vi", "VN"), "%.1f",
                    sanPham.getDiemDanhGiaTrungBinh());
            text.append(rating).append(" (").append(String.valueOf(reviewCount)).append(")");
        }
        if (soldCount > 0) {
            if (text.length() > 0) text.append(" · ");
            text.append("Đã bán ").append(String.valueOf(soldCount));
        }

        if (text.length() == 0) {
            holder.tvDanhGiaVaDaBan.setText("");
            holder.tvDanhGiaVaDaBan.setVisibility(View.INVISIBLE);
            return;
        }

        SpannableString styledText = new SpannableString(text);
        if (reviewCount > 0) {
            styledText.setSpan(new ForegroundColorSpan(android.graphics.Color.parseColor("#F5A623")),
                    0, 1, SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        holder.tvDanhGiaVaDaBan.setText(styledText);
        holder.tvDanhGiaVaDaBan.setTextColor(android.graphics.Color.parseColor("#4B5563"));
        holder.tvDanhGiaVaDaBan.setVisibility(View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return danhSachSanPham != null ? danhSachSanPham.size() : 0;
    }

    public static class SanPhamViewHolder extends RecyclerView.ViewHolder {
        TextView tvTenSanPham;
        TextView tvGiaSanPham;
        TextView tvGiaNiemYet;
        TextView tvGiamGia;
        TextView tvDanhGiaVaDaBan;
        ImageView imgSanPham;
        ImageButton btnYeuThichSanPham;

        public SanPhamViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTenSanPham = itemView.findViewById(R.id.tv_ten_san_pham);
            tvGiaSanPham = itemView.findViewById(R.id.tv_gia_san_pham);
            tvGiaNiemYet = itemView.findViewById(R.id.tv_gia_niem_yet_san_pham);
            tvGiamGia = itemView.findViewById(R.id.tv_phan_tram_giam_san_pham);
            tvDanhGiaVaDaBan = itemView.findViewById(R.id.tv_danh_gia_va_da_ban_san_pham);
            imgSanPham = itemView.findViewById(R.id.img_san_pham);
            btnYeuThichSanPham = itemView.findViewById(R.id.btn_yeu_thich_san_pham);
        }
    }
}
