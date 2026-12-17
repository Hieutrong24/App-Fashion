package com.example.ungdungbanthoitrang.adapter;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.BannerQuangCao;
import com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien;

import java.util.List;

public class BannerAdapter extends RecyclerView.Adapter<BannerAdapter.BannerViewHolder> {

    public interface OnBannerClickListener {
        void onBannerClick(BannerQuangCao banner);
        void onVideoCompleted(int position);
    }

    private final List<BannerQuangCao> danhSachBanner;
    private final OnBannerClickListener listener;

    public BannerAdapter(List<BannerQuangCao> danhSachBanner, OnBannerClickListener listener) {
        this.danhSachBanner = danhSachBanner;
        this.listener = listener;
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_banner_slide, parent, false);
        return new BannerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        QuanLyGiaoDien.apDungMauChoViewTree(holder.itemView);
        BannerQuangCao item = danhSachBanner.get(position);

        holder.tvTieuDe.setText(item.getTieuDe());
        holder.tvMoTa.setText(item.getMoTa());

        // Load cover image
        if (item.getDuongDanAnh() != null && !item.getDuongDanAnh().isEmpty()) {
            Glide.with(holder.imgCover)
                    .load(item.getDuongDanAnh())
                    .placeholder(R.drawable.bg_banner_quang_cao)
                    .into(holder.imgCover);
        } else {
            holder.imgCover.setImageResource(R.drawable.bg_banner_quang_cao);
        }

        // Handle Video vs Image Slide
        if (item.isVideo()) {
            holder.videoView.setVisibility(View.VISIBLE);
            holder.videoView.setVideoURI(Uri.parse(item.getDuongDanVideo()));

            holder.videoView.setOnPreparedListener(mp -> {
                try {
                    mp.setVolume(0f, 0f); // Muted audio
                    mp.setLooping(false);
                    holder.videoView.start();
                } catch (Exception ignored) {}
            });

            holder.videoView.setOnCompletionListener(mp -> {
                if (listener != null) {
                    listener.onVideoCompleted(position);
                }
            });

            holder.videoView.setOnErrorListener((mp, what, extra) -> {
                holder.videoView.setVisibility(View.GONE);
                holder.imgCover.setVisibility(View.VISIBLE);
                if (listener != null) {
                    listener.onVideoCompleted(position);
                }
                return true;
            });
        } else {
            if (holder.videoView.isPlaying()) {
                holder.videoView.stopPlayback();
            }
            holder.videoView.setVisibility(View.GONE);
            holder.imgCover.setVisibility(View.VISIBLE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBannerClick(item);
            }
        });
    }

    @Override
    public void onViewRecycled(@NonNull BannerViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder.videoView != null && holder.videoView.isPlaying()) {
            holder.videoView.stopPlayback();
        }
    }

    @Override
    public int getItemCount() {
        return danhSachBanner != null ? danhSachBanner.size() : 0;
    }

    public static class BannerViewHolder extends RecyclerView.ViewHolder {
        ImageView imgCover;
        VideoView videoView;
        TextView tvTieuDe;
        TextView tvMoTa;
        TextView btnAction;

        public BannerViewHolder(@NonNull View itemView) {
            super(itemView);
            imgCover = itemView.findViewById(R.id.img_banner_slide);
            videoView = itemView.findViewById(R.id.video_view_banner);
            tvTieuDe = itemView.findViewById(R.id.tv_banner_tieu_de);
            tvMoTa = itemView.findViewById(R.id.tv_banner_mo_ta);
            btnAction = itemView.findViewById(R.id.btn_banner_action);
        }
    }
}
