package com.example.ungdungbanthoitrang.supabase;
import java.util.*;
/** Compatibility read projections of the normalized Vietnamese PostgreSQL schema. */
public final class SupaTables {
 private SupaTables(){}
 private static final Map<String,String> NAMES=new HashMap<>();
 static {
  NAMES.put("DanhMuc","api_danh_muc");
  NAMES.put("SanPham","api_san_pham");
  NAMES.put("MaGiamGia","api_ma_giam_gia");
  NAMES.put("TaiKhoan","api_tai_khoan");
  NAMES.put("GioHang","api_gio_hang");
  NAMES.put("ChiTietGioHang","api_chi_tiet_gio_hang");
  NAMES.put("DiaChiGiaoHang","api_dia_chi_giao_hang");
  NAMES.put("YeuThich","api_yeu_thich");
  NAMES.put("DonHang","api_don_hang");
  NAMES.put("ChiTietDonHang","api_chi_tiet_don_hang");
  NAMES.put("LichSuTrangThai","api_lich_su_trang_thai");
  NAMES.put("HoaDon","api_hoa_don");
  NAMES.put("ChiTietHoaDon","api_chi_tiet_hoa_don");
  NAMES.put("DanhGia","api_danh_gia");
  NAMES.put("YeuCauHoTro","api_yeu_cau_ho_tro");
  NAMES.put("TinNhan","api_tin_nhan");
  NAMES.put("ThongBao","api_thong_bao");
  NAMES.put("chu_de_giao_dien","chu_de_giao_dien");
  NAMES.put("cau_hinh_giao_dien","cau_hinh_giao_dien");
  NAMES.put("anh_quang_cao","anh_quang_cao");
  NAMES.put("quang_cao","anh_quang_cao");
 }
 public static String view(String legacy){
   String result=NAMES.get(legacy);
   if(result==null)throw new IllegalArgumentException("Chưa ánh xạ bảng: "+legacy);
   return result;
 }
}
