package com.example.ungdungbanthoitrang.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.example.ungdungbanthoitrang.model.SanPham;

public class BoLocSanPham {

    public static double min = 0;
    public static double max = Double.MAX_VALUE;

    public static String category = "Tất cả";
    public static String sort = "Mặc định";

    public static List<SanPham> apply(List<SanPham> source, String keyword) {
        List<SanPham> result = new ArrayList<>();
        String tuKhoa = keyword.toLowerCase(Locale.ROOT);

        for (SanPham sanPham : source) {
            double gia = sanPham.getGiaSo();
            String danhMuc = sanPham.getMaDanhMuc();

            boolean dungKhoangGia =
                    gia >= min && gia <= max;

            boolean dungDanhMuc =
                    category.equals("Tất cả") || category.equals(danhMuc);

            if (dungKhoangGia && dungDanhMuc) {
                String tenThuong =
                        sanPham.getTenSanPham().toLowerCase(Locale.ROOT);

                String danhMucThuong =
                        danhMuc.toLowerCase(Locale.ROOT);

                boolean khopTuKhoa =
                        tenThuong.contains(tuKhoa)
                                || danhMucThuong.contains(tuKhoa);

                if (khopTuKhoa) {
                    result.add(sanPham);
                }
            }
        }

        if (sort.equals("Giá tăng dần")) {
            result.sort((a, b) ->
                    Double.compare(a.getGiaSo(), b.getGiaSo()));
        } else if (sort.equals("Giá giảm dần")) {
            result.sort((a, b) ->
                    Double.compare(b.getGiaSo(), a.getGiaSo()));
        } else if (sort.equals("Tên sản phẩm")) {
            result.sort((a, b) ->
                    a.getTenSanPham().compareToIgnoreCase(b.getTenSanPham()));
        }

        return result;
    }
}