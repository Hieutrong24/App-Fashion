package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.MucGioHang;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class GioHangAdapter extends RecyclerView.Adapter<GioHangAdapter.GioHangViewHolder> {

    public interface OnGioHangChangeListener {
        void onCapNhatSoLuong(MucGioHang item, int soLuongMoi);
        void onXoaItem(MucGioHang item);
        void onSelectionChanged(MucGioHang item, boolean selected);
    }

    private final List<MucGioHang> danhSachGioHang;
    private final OnGioHangChangeListener listener;
    private final boolean showSelection;
    private final Map<MucGioHang, Integer> stockLimits = new IdentityHashMap<>();
    private boolean actionsEnabled = true;

    public GioHangAdapter(List<MucGioHang> danhSachGioHang, OnGioHangChangeListener listener) {
        this(danhSachGioHang, listener, false);
    }

    public GioHangAdapter(List<MucGioHang> danhSachGioHang, OnGioHangChangeListener listener,
                          boolean showSelection) {
        this.danhSachGioHang = danhSachGioHang;
        this.listener = listener;
        this.showSelection = showSelection;
    }

    @NonNull
    @Override
    public GioHangViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_gio_hang, parent, false);
        return new GioHangViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GioHangViewHolder holder, int position) {
        com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien.apDungMauChoViewTree(holder.itemView);
        MucGioHang item = danhSachGioHang.get(position);
        SanPham sp = item.getSanPham();

        holder.tvTen.setText(sp.getTenSanPham());
        holder.tvGia.setText(SanPham.formatGia(item.getGiaDonVi()));
        com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien
                .apDungCheckboxGioHang(holder.checkBox);
        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setVisibility(showSelection ? View.VISIBLE : View.GONE);
        holder.checkBox.setChecked(item.isSelectedForCheckout());
        holder.checkBox.setEnabled(actionsEnabled);
        holder.checkBox.setContentDescription("Chọn " + sp.getTenSanPham()
                + ", size " + item.getKichCo() + ", màu " + item.getMauSac());
        holder.checkBox.setOnCheckedChangeListener((button, checked) -> {
            item.setSelectedForCheckout(checked);
            if (listener != null) listener.onSelectionChanged(item, checked);
        });

        String imgUrl = sp.getHinhAnh();
        if (imgUrl == null || imgUrl.isEmpty()) {
            if (sp.getId() != null) {
                SanPham cached = com.example.ungdungbanthoitrang.repository.KhoDuLieuMau.timSanPhamTheoId(sp.getId());
                if (cached != null && cached.getHinhAnh() != null && !cached.getHinhAnh().isEmpty()) {
                    imgUrl = cached.getHinhAnh();
                }
            }
            if (imgUrl == null || imgUrl.isEmpty()) {
                for (SanPham p : com.example.ungdungbanthoitrang.repository.KhoDuLieuMau.getDanhSachSanPham()) {
                    if (sp.getTenSanPham() != null && sp.getTenSanPham().equalsIgnoreCase(p.getTenSanPham())) {
                        imgUrl = p.getHinhAnh();
                        break;
                    }
                }
            }
        }

        if (imgUrl != null && !imgUrl.isEmpty()) {
            holder.imgAnh.setPadding(0, 0, 0, 0);
            com.bumptech.glide.Glide.with(holder.imgAnh)
                    .load(imgUrl)
                    .centerCrop()
                    .placeholder(sp.getAnhResId())
                    .into(holder.imgAnh);
        } else {
            holder.imgAnh.setImageResource(sp.getAnhResId());
        }
        
        holder.tvSizeMau.setText("Size: " + item.getKichCo() + " | Màu: " + item.getMauSac());
        Integer available = stockLimits.get(item);
        holder.tvTonKho.setVisibility(available == null ? View.GONE : View.VISIBLE);
        if (available != null) {
            holder.tvTonKho.setText(available == 0 ? "Hết hàng hoặc không còn bán"
                    : "Trong kho chỉ còn " + available + " sản phẩm");
        }
        holder.tvSoLuong.setText(String.valueOf(item.getSoLuong()));

        holder.btnGiam.setOnClickListener(v -> {
            if (actionsEnabled && listener != null) {
                int newQty = item.getSoLuong() - 1;
                listener.onCapNhatSoLuong(item, newQty);
            }
        });
        holder.btnGiam.setEnabled(actionsEnabled);

        boolean canIncrease = actionsEnabled && (available == null || item.getSoLuong() < available);
        holder.btnTang.setOnClickListener(v -> {
            if (canIncrease && listener != null) {
                int newQty = item.getSoLuong() + 1;
                listener.onCapNhatSoLuong(item, newQty);
            }
        });
        holder.btnTang.setEnabled(canIncrease);
        holder.btnTang.setAlpha(canIncrease ? 1f : 0.4f);

        holder.btnXoa.setOnClickListener(v -> {
            if (actionsEnabled && listener != null) {
                listener.onXoaItem(item);
            }
        });
        holder.btnXoa.setEnabled(actionsEnabled);
    }

    @Override
    public int getItemCount() {
        return danhSachGioHang != null ? danhSachGioHang.size() : 0;
    }

    public void setActionsEnabled(boolean enabled) {
        actionsEnabled = enabled;
        notifyDataSetChanged();
    }

    public boolean setStockIssues(Map<String, Object> quote) {
        stockLimits.clear();
        List<Map<String, Object>> issues = SupabaseStore.rows(quote, "stockIssues");
        for (Map<String, Object> issue : issues) {
            for (MucGioHang item : danhSachGioHang) {
                if (item.getSanPham().getId().equals(SupabaseStore.str(issue, "productId"))
                        && item.getKichCo().equals(SupabaseStore.str(issue, "size"))
                        && item.getMauSac().equals(SupabaseStore.str(issue, "color"))) {
                    stockLimits.put(item, (int) SupabaseStore.num(issue, "available"));
                    break;
                }
            }
        }
        notifyDataSetChanged();
        return !issues.isEmpty();
    }

    public static class GioHangViewHolder extends RecyclerView.ViewHolder {
        TextView tvTen;
        TextView tvSizeMau;
        TextView tvTonKho;
        TextView tvGia;
        ImageView imgAnh;
        CheckBox checkBox;
        TextView btnXoa;
        TextView btnGiam;
        TextView tvSoLuong;
        TextView btnTang;

        public GioHangViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTen = itemView.findViewById(R.id.tv_ten_san_pham_gio_hang);
            tvSizeMau = itemView.findViewById(R.id.tv_size_mau_gio_hang);
            tvTonKho = itemView.findViewById(R.id.tv_ton_kho_gio_hang);
            tvGia = itemView.findViewById(R.id.tv_gia_san_pham_gio_hang);
            imgAnh = itemView.findViewById(R.id.img_san_pham_gio_hang);
            checkBox = itemView.findViewById(R.id.checkbox_chon_gio_hang);
            btnXoa = itemView.findViewById(R.id.btn_xoa_gio_hang);
            btnGiam = itemView.findViewById(R.id.btn_giam_gio_hang);
            tvSoLuong = itemView.findViewById(R.id.tv_so_luong_gio_hang);
            btnTang = itemView.findViewById(R.id.btn_tang_gio_hang);
        }
    }
}
