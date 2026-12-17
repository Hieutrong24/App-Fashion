package com.example.ungdungbanthoitrang.repository;

import com.example.ungdungbanthoitrang.model.MucGioHang;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class QuanLyGioHang {

    private static final List<MucGioHang> danhSachGioHang = new ArrayList<>();

    public static List<MucGioHang> getDanhSachGioHang() {
        return danhSachGioHang;
    }

    public static int soLuongCuaBienThe(String productId, String kichCo, String mauSac) {
        for (MucGioHang item : danhSachGioHang) {
            if (item.getSanPham().getId().equals(productId)
                    && item.getKichCo().equals(kichCo)
                    && item.getMauSac().equals(mauSac)) {
                return item.getSoLuong();
            }
        }
        return 0;
    }

    public static void apDungThemVaoGio(SanPham sanPham, String kichCo, String mauSac,
                                        int soLuong, double giaDonVi, double giaNiemYetDonVi) {
        for (MucGioHang item : danhSachGioHang) {
            if (item.getSanPham().getId().equals(sanPham.getId())
                    && item.getKichCo().equals(kichCo)
                    && item.getMauSac().equals(mauSac)) {
                item.setSoLuong(item.getSoLuong() + soLuong);
                item.setPrices(giaDonVi, giaNiemYetDonVi);
                item.setSelectedForCheckout(true);
                return;
            }
        }
        MucGioHang item = new MucGioHang(sanPham, kichCo, mauSac, soLuong);
        item.setPrices(giaDonVi, giaNiemYetDonVi);
        danhSachGioHang.add(item);
    }

    // Thêm vào giỏ bằng giá có sẵn trên sản phẩm.
    public static void themVaoGio(
            SanPham sanPham,
            String kichCo,
            String mauSac,
            int soLuong
    ) {
        if (sanPham == null) {
            return;
        }

        themVaoGio(
                sanPham,
                kichCo,
                mauSac,
                soLuong,
                sanPham.getGiaSo(),
                sanPham.getGiaNiemYetSo()
        );
    }

    // Thêm vào giỏ bằng đơn giá và giá niêm yết được truyền vào.
    public static void themVaoGio(
            SanPham sanPham,
            String kichCo,
            String mauSac,
            int soLuong,
            double giaDonVi,
            double giaNiemYetDonVi
    ) {
        if (sanPham == null) {
            return;
        }

        for (MucGioHang mucGioHang : danhSachGioHang) {
            boolean cungSanPham =
                    mucGioHang.getSanPham().getId().equals(sanPham.getId());

            if (cungSanPham
                    && mucGioHang.getKichCo().equals(kichCo)
                    && mucGioHang.getMauSac().equals(mauSac)) {
                int soLuongMoi = mucGioHang.getSoLuong() + soLuong;

                mucGioHang.setSoLuong(soLuongMoi);
                mucGioHang.setPrices(giaDonVi, giaNiemYetDonVi);
                mucGioHang.setSelectedForCheckout(true);

                SupabaseStore.saveState();
                return;
            }
        }

        MucGioHang mucMoi = new MucGioHang(
                sanPham,
                kichCo,
                mauSac,
                soLuong
        );

        mucMoi.setPrices(giaDonVi, giaNiemYetDonVi);
        danhSachGioHang.add(mucMoi);

        SupabaseStore.saveState();
    }

    public static Task<Void> capNhatSoLuong(int position, int soLuongMoi) {
        if (position < 0 || position >= danhSachGioHang.size()) {
            return Tasks.forException(new IllegalArgumentException("Không tìm thấy sản phẩm trong giỏ hàng."));
        }

        return SupabaseStore.setCartQuantity(danhSachGioHang.get(position), soLuongMoi);
    }

    public static double tinhTongTien() {
        double tongTien = 0;

        for (MucGioHang mucGioHang : danhSachGioHang) {
            tongTien += mucGioHang.getTongGia();
        }

        return tongTien;
    }

    public static List<MucGioHang> getDanhSachDaChonThanhToan() {
        List<MucGioHang> danhSachDaChon = new ArrayList<>();

        for (MucGioHang mucGioHang : danhSachGioHang) {
            if (mucGioHang.isSelectedForCheckout()) {
                danhSachDaChon.add(mucGioHang);
            }
        }

        return danhSachDaChon;
    }

    public static double tinhTongTienDaChon() {
        double tongTien = 0;

        for (MucGioHang mucGioHang : danhSachGioHang) {
            if (mucGioHang.isSelectedForCheckout()) {
                tongTien += mucGioHang.getTongGia();
            }
        }

        return tongTien;
    }

    public static void xoaCacMuc(Collection<MucGioHang> items) {
        if (items != null && danhSachGioHang.removeAll(items)) {
            SupabaseStore.saveState();
        }
    }

    public static int layTongSoLuong() {
        int tongSoLuong = 0;

        for (MucGioHang mucGioHang : danhSachGioHang) {
            tongSoLuong += mucGioHang.getSoLuong();
        }

        return tongSoLuong;
    }
}
