package com.example.ungdungbanthoitrang.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.TinNhan;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_GUI = 1;
    private static final int VIEW_TYPE_NHAN = 2;

    private final List<TinNhan> danhSachTinNhan;

    public ChatAdapter(List<TinNhan> danhSachTinNhan) {
        this.danhSachTinNhan = danhSachTinNhan;
    }


    @Override
    public int getItemViewType(int position) {
        TinNhan tinNhan = danhSachTinNhan.get(position);

        String maNguoiGui = tinNhan.getMaTaiKhoanGui();
        String maNguoiDungHienTai = SupabaseStore.auth.getUid();

        if (maNguoiDungHienTai != null
                && maNguoiDungHienTai.equals(maNguoiGui)) {
            return VIEW_TYPE_GUI;
        }

        return VIEW_TYPE_NHAN;
    }


    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_GUI) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tin_nhan_gui, parent, false);
            return new GuiViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tin_nhan_nhan, parent, false);
            return new NhanViewHolder(view);
        }
    }

    private String dinhDangThoiGian(TinNhan tinNhan) {
        long thoiGian = tinNhan.getThoiGianGui();

        if (thoiGian <= 0) {
            return "";
        }

        SimpleDateFormat dinhDang = new SimpleDateFormat(
                "HH:mm",
                Locale.getDefault()
        );

        return dinhDang.format(new Date(thoiGian));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        TinNhan tinNhan = danhSachTinNhan.get(position);
        if (holder instanceof GuiViewHolder) {
            GuiViewHolder vh = (GuiViewHolder) holder;
            vh.tvNoiDung.setText(tinNhan.getNoiDung());
            String time = dinhDangThoiGian(tinNhan);
            vh.tvThoiGian.setText(time.isEmpty() ? "" :
                    time + (tinNhan.getDaDoc() ? " · Đã đọc" : " · Đã gửi"));
        } else if (holder instanceof NhanViewHolder) {
            NhanViewHolder vh = (NhanViewHolder) holder;
            vh.tvNoiDung.setText(tinNhan.getNoiDung());
            vh.tvThoiGian.setText(dinhDangThoiGian(tinNhan));
        }
    }

    @Override
    public int getItemCount() {
        return danhSachTinNhan != null ? danhSachTinNhan.size() : 0;
    }

    public static class GuiViewHolder extends RecyclerView.ViewHolder {
        TextView tvNoiDung;
        TextView tvThoiGian;

        public GuiViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNoiDung = itemView.findViewById(R.id.tv_tin_nhan_gui);
            tvThoiGian = itemView.findViewById(R.id.tv_thoi_gian_gui);
        }
    }

    public static class NhanViewHolder extends RecyclerView.ViewHolder {
        TextView tvNoiDung;
        TextView tvThoiGian;

        public NhanViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNoiDung = itemView.findViewById(R.id.tv_tin_nhan_nhan);
            tvThoiGian = itemView.findViewById(R.id.tv_thoi_gian_nhan);
        }
    }
}
