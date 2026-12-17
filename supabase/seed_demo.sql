-- TÙY CHỌN. Chỉ chạy trên database mới/trống để minh họa sản phẩm.
-- Không tự động chạy cùng app; không thêm dữ liệu mẫu vào cửa hàng đang hoạt động.
DO $seed$
DECLARE ao uuid; quan uuid; phu_kien uuid; p uuid;
BEGIN
 INSERT INTO public.danh_muc(ten_danh_muc,mo_ta) VALUES('Áo thời trang','Áo nam và nữ') RETURNING ma_danh_muc INTO ao;
 INSERT INTO public.danh_muc(ten_danh_muc,mo_ta) VALUES('Quần thời trang','Quần dài và quần short') RETURNING ma_danh_muc INTO quan;
 INSERT INTO public.danh_muc(ten_danh_muc,mo_ta) VALUES('Phụ kiện','Phụ kiện phối đồ') RETURNING ma_danh_muc INTO phu_kien;
 INSERT INTO public.san_pham(ma_danh_muc,ten_san_pham,mo_ta,gia_ban,gia_niem_yet) VALUES(ao,'Áo thun basic trắng','Cotton mềm, form unisex',149000,149000) RETURNING ma_san_pham INTO p;
 INSERT INTO public.bien_the_san_pham(ma_san_pham,ma_hang_hoa,kich_co,mau_sac,so_luong_ton) VALUES
 (p,'TEST-ATHUN-S-TRANG-'||left(p::text,8),'S','Trắng',15),(p,'TEST-ATHUN-M-TRANG-'||left(p::text,8),'M','Trắng',15),
 (p,'TEST-ATHUN-L-TRANG-'||left(p::text,8),'L','Trắng',10),(p,'TEST-ATHUN-M-DEN-'||left(p::text,8),'M','Đen',10);
 INSERT INTO public.san_pham(ma_danh_muc,ten_san_pham,mo_ta,gia_ban,gia_niem_yet) VALUES(ao,'Áo polo đen','Polo lịch sự',229000,229000) RETURNING ma_san_pham INTO p;
 INSERT INTO public.bien_the_san_pham(ma_san_pham,ma_hang_hoa,kich_co,mau_sac,so_luong_ton) VALUES
 (p,'TEST-POLO-M-DEN-'||left(p::text,8),'M','Đen',15),(p,'TEST-POLO-L-DEN-'||left(p::text,8),'L','Đen',20);
 INSERT INTO public.san_pham(ma_danh_muc,ten_san_pham,mo_ta,gia_ban,gia_niem_yet) VALUES(quan,'Quần jean xanh','Jean basic dễ phối',339000,339000) RETURNING ma_san_pham INTO p;
 INSERT INTO public.bien_the_san_pham(ma_san_pham,ma_hang_hoa,kich_co,mau_sac,so_luong_ton) VALUES
 (p,'TEST-JEAN-M-XANH-'||left(p::text,8),'M','Xanh ngọc',12),(p,'TEST-JEAN-L-XANH-'||left(p::text,8),'L','Xanh ngọc',13);
 INSERT INTO public.ma_giam_gia(ma_ap_dung,ten_chuong_trinh,loai_giam,gia_tri_giam,gia_tri_don_toi_thieu,so_lan_su_dung_toi_da,ngay_bat_dau,ngay_ket_thuc)
 VALUES('CHAOBAN','Giảm 10%','PHAN_TRAM',10,200000,100,now()-interval '1 day',now()+interval '60 days') ON CONFLICT(ma_ap_dung) DO NOTHING;
END $seed$;
