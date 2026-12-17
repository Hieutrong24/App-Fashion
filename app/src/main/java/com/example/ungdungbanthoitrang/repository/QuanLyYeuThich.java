package com.example.ungdungbanthoitrang.repository;

import com.example.ungdungbanthoitrang.model.SanPham;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class QuanLyYeuThich {

    private static final List<SanPham> danhSachYeuThich = new ArrayList<>();
    private static Task<Void> hangDoi = Tasks.forResult(null);

    public static List<SanPham> getDanhSachYeuThich() {
        return danhSachYeuThich;
    }

    public static boolean isYeuThich(SanPham sanPham) {
        if (sanPham == null) return false;
        for (SanPham sp : danhSachYeuThich) {
            if (sp.getId().equals(sanPham.getId())) {
                return true;
            }
        }
        return false;
    }

    public static Task<Boolean> toggleYeuThich(SanPham sanPham) {
        return capNhatYeuThich(sanPham, false);
    }

    public static Task<Boolean> xoaKhoiYeuThich(SanPham sanPham) {
        return capNhatYeuThich(sanPham, true);
    }

    private static Task<Boolean> capNhatYeuThich(SanPham sanPham, boolean xoa) {
        String uid = SupabaseStore.auth.getUid();
        Task<Boolean> update = hangDoi.continueWithTask(previous -> {
            if (sanPham == null || uid == null || !SupabaseStore.ready || !uid.equals(SupabaseStore.auth.getUid())) {
                return Tasks.forException(new IllegalStateException("Không thể cập nhật sản phẩm yêu thích."));
            }
            boolean yeuThich = !xoa && !isYeuThich(sanPham);
            return SupabaseStore.call("setFavorite", SupabaseStore.map("productId", sanPham.getId(),
                    "favorite", yeuThich)).continueWith(task -> {
                if (!task.isSuccessful()) throw Objects.requireNonNull(task.getException());
                if (!uid.equals(SupabaseStore.auth.getUid())) {
                    throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                }
                danhSachYeuThich.removeIf(item -> item.getId().equals(sanPham.getId()));
                if (yeuThich) danhSachYeuThich.add(sanPham);
                sanPham.setYeuThich(yeuThich);
                return yeuThich;
            });
        });
        hangDoi = update.continueWith(task -> (Void) null);
        return update.addOnFailureListener(SupabaseStore::error);
    }
}
