package com.example.ungdungbanthoitrang.repository;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.DanhMuc;
import com.example.ungdungbanthoitrang.model.SanPham;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class KhoDuLieuMau {

    public static List<SanPham> getDanhSachSanPham() {
        return SupabaseStore.products;
    }

    public static List<DanhMuc> getDanhSachDanhMuc() {
        // Nếu đã có danh sách danh mục, trả về một bản sao của danh sách.
        if (!SupabaseStore.categoryItems.isEmpty()) {
            return new ArrayList<>(SupabaseStore.categoryItems);
        }

        // Lấy tên danh mục, loại tên trùng và sắp xếp theo thứ tự tự nhiên.
        Set<String> tenDanhMuc = new TreeSet<>();
        tenDanhMuc.addAll(SupabaseStore.categories.values());

        List<DanhMuc> ketQua = new ArrayList<>();

        for (String ten : tenDanhMuc) {
            DanhMuc danhMuc = new DanhMuc(
                    ten,
                    R.drawable.ic_thoi_trang_placeholder
            );
            ketQua.add(danhMuc);
        }

        return ketQua;
    }

    public static SanPham timSanPhamTheoId(String id) {
        for (SanPham sanPham : SupabaseStore.products) {
            if (sanPham.getId().equals(id)) {
                return sanPham;
            }
        }

        return null;
    }
}