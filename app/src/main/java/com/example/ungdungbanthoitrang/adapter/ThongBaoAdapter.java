
package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.ThongBao;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ThongBaoAdapter
        extends RecyclerView.Adapter<ThongBaoAdapter.ThongBaoViewHolder> {

    public interface OnThongBaoClickListener {
        void onThongBaoClick(ThongBao thongBao);
    }

    private final List<ThongBao> danhSachThongBao;
    private final OnThongBaoClickListener listener;

    public ThongBaoAdapter(
            List<ThongBao> danhSachThongBao,
            OnThongBaoClickListener listener
    ) {
        this.danhSachThongBao = danhSachThongBao;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ThongBaoViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_thong_bao, parent, false);

        return new ThongBaoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ThongBaoViewHolder holder,
            int position
    ) {
        com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien.apDungMauChoViewTree(holder.itemView);
        ThongBao tb = danhSachThongBao.get(position);

        // Hiển thị tiêu đề
        holder.tvTieuDe.setText(tb.getTieuDe());

        // Hiển thị nội dung
        holder.tvNoiDung.setText(tb.getNoiDung());

        // Hiển thị thời gian tạo thông báo
        holder.tvThoiGian.setText(
                dinhDangThoiGian(tb.getNgayTao())
        );

        // Trạng thái đã đọc / chưa đọc
        holder.viewChuaDoc.setVisibility(
                tb.getDaDoc() ? View.GONE : View.VISIBLE
        );

        // Xử lý khi nhấn thông báo
        holder.itemView.setOnClickListener(v -> {
            int viTri = holder.getBindingAdapterPosition();

            if (viTri == RecyclerView.NO_POSITION) {
                return;
            }

            ThongBao thongBao = danhSachThongBao.get(viTri);

            if (!thongBao.getDaDoc()) {
                thongBao.setDaDoc(true);
                notifyItemChanged(viTri);
            }

            if (listener != null) {
                listener.onThongBaoClick(thongBao);
            }
        });
    }

    // Định dạng thời gian từ timestamp
    private String dinhDangThoiGian(long ngayTao) {
        if (ngayTao <= 0) {
            return "";
        }

        SimpleDateFormat dinhDang =
                new SimpleDateFormat(
                        "dd/MM/yyyy HH:mm",
                        Locale.getDefault()
                );

        return dinhDang.format(new Date(ngayTao));
    }

    @Override
    public int getItemCount() {
        return danhSachThongBao != null
                ? danhSachThongBao.size()
                : 0;
    }

    public static class ThongBaoViewHolder
            extends RecyclerView.ViewHolder {

        ImageView imgIcon;
        TextView tvTieuDe;
        TextView tvNoiDung;
        TextView tvThoiGian;
        View viewChuaDoc;

        public ThongBaoViewHolder(@NonNull View itemView) {
            super(itemView);

            imgIcon = itemView.findViewById(
                    R.id.img_item_thong_bao
            );

            tvTieuDe = itemView.findViewById(
                    R.id.tv_item_tieu_de_thong_bao
            );

            tvNoiDung = itemView.findViewById(
                    R.id.tv_item_noi_dung_thong_bao
            );

            tvThoiGian = itemView.findViewById(
                    R.id.tv_item_thoi_gian_thong_bao
            );

            viewChuaDoc = itemView.findViewById(
                    R.id.view_chua_doc
            );
        }
    }
}
