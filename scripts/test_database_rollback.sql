-- Optional diagnostic SQL: synthetic rows are ROLLED BACK and do not persist.
BEGIN;
DO $test$
DECLARE uid uuid:='00000000-0000-4000-8000-000000000123';cid uuid:='00000000-0000-4000-8000-000000000125';pid uuid:='00000000-0000-4000-8000-000000000124';oid uuid; tid uuid; review_line uuid; order_code text; address_id uuid; second_address_id uuid; result jsonb; n int;
BEGIN
 INSERT INTO auth.users(id,email,raw_user_meta_data) VALUES(uid,'test-migration-example@invalid.example','{"ho_ten":"Kiểm thử"}');
 IF NOT EXISTS(SELECT 1 FROM public.tai_khoan WHERE ma_tai_khoan=uid AND ma_vai_tro=1) THEN RAISE EXCEPTION 'profile trigger'; END IF;
 result:=public.xu_ly_cua_hang(uid,'ensureProfile','{}');
 IF NOT EXISTS(SELECT 1 FROM public.gio_hang WHERE ma_tai_khoan=uid) THEN RAISE EXCEPTION 'cart init'; END IF;
 result:=public.xu_ly_cua_hang(uid,'saveProfile',jsonb_build_object(
   'name','Khách thử','phone','0901234567','birthday','22/11/2001','gender','Nam',
   'avatar','https://example.supabase.co/storage/v1/object/public/avatars/'||uid::text||'/rollback.webp'));
 IF (SELECT ho_ten FROM public.tai_khoan WHERE ma_tai_khoan=uid)<>'Khách thử'
   OR (SELECT anh_dai_dien FROM public.tai_khoan WHERE ma_tai_khoan=uid)
     <> 'https://example.supabase.co/storage/v1/object/public/avatars/'||uid::text||'/rollback.webp'
   OR (SELECT data->>'avatar' FROM public.api_tai_khoan WHERE id=uid::text)
     <> 'https://example.supabase.co/storage/v1/object/public/avatars/'||uid::text||'/rollback.webp'
   THEN RAISE EXCEPTION 'profile save or avatar API projection'; END IF;
 UPDATE public.tai_khoan SET ma_vai_tro=2 WHERE ma_tai_khoan=uid;
 result:=public.xu_ly_cua_hang(uid,'saveCategory',jsonb_build_object('id',cid,'name','Áo','active',true));
 result:=public.xu_ly_cua_hang(uid,'saveProduct',jsonb_build_object('id',pid,'name','Áo giảm giá','categoryId',cid,'price',100000,'listPrice',100000,'regularPrice',100000,'stock',5,'sizes','S,M','colors','Đen,Trắng','imageUrl','https://example.invalid/first.jpg','active',true));
 IF (SELECT gia_ban FROM public.san_pham WHERE ma_san_pham=pid)<>100000 OR (SELECT gia_niem_yet FROM public.san_pham WHERE ma_san_pham=pid)<>100000 THEN RAISE EXCEPTION 'regular product price save'; END IF;
 IF jsonb_typeof((SELECT data->'variantStocks' FROM public.api_san_pham WHERE id::text=pid::text)) IS DISTINCT FROM 'array'
   OR jsonb_array_length((SELECT data->'variantStocks' FROM public.api_san_pham WHERE id::text=pid::text)) IS DISTINCT FROM 4
   OR EXISTS(
     SELECT 1
     FROM jsonb_array_elements((SELECT data->'variantStocks' FROM public.api_san_pham WHERE id::text=pid::text)) AS variants(variant)
     WHERE NOT (variant ? 'size' AND variant ? 'color' AND variant ? 'stock' AND variant ? 'sku')
   ) THEN RAISE EXCEPTION 'active variant stock API projection'; END IF;
 UPDATE public.bien_the_san_pham SET trang_thai=false
   WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen';
 IF jsonb_array_length((SELECT data->'variantStocks' FROM public.api_san_pham WHERE id::text=pid::text)) IS DISTINCT FROM 3
   THEN RAISE EXCEPTION 'inactive variants must be excluded from variantStocks'; END IF;
 UPDATE public.bien_the_san_pham SET trang_thai=true
   WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen';
 INSERT INTO public.hinh_anh_san_pham(ma_san_pham,duong_dan_anh,la_anh_chinh)
 VALUES(pid,'https://example.invalid/updated.jpg',false);
 result:=public.xu_ly_cua_hang(uid,'saveProduct',jsonb_build_object('id',pid,'name','Áo giảm giá','categoryId',cid,'price',100000,'listPrice',100000,'regularPrice',100000,'stock',5,'sizes','S,M','colors','Đen,Trắng','images',jsonb_build_array('https://example.invalid/updated.jpg','https://example.invalid/first.jpg'),'active',true));
 IF (SELECT count(*) FROM public.hinh_anh_san_pham WHERE ma_san_pham=pid AND la_anh_chinh IS TRUE)<>1
   OR (SELECT duong_dan_anh FROM public.hinh_anh_san_pham WHERE ma_san_pham=pid AND la_anh_chinh IS TRUE)<>'https://example.invalid/updated.jpg'
   OR (SELECT data->>'imageUrl' FROM public.api_san_pham WHERE id::text=pid::text)<>'https://example.invalid/updated.jpg'
   THEN RAISE EXCEPTION 'product primary image update'; END IF;
 IF (SELECT data->>'originalPrice' FROM public.api_san_pham WHERE id::text=pid::text)<>'100000' THEN RAISE EXCEPTION 'original price API projection'; END IF;
 result:=public.gia_ban_bien_the(pid,'S','Đen');
 IF (result->>'price')::numeric<>100000 OR (result->>'originalPrice')::numeric<>100000 THEN RAISE EXCEPTION 'regular variant price'; END IF;
 UPDATE public.bien_the_san_pham SET gia_ban_rieng=80000 WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen';
 result:=public.gia_ban_bien_the(pid,'S','Đen');
 IF (result->>'price')::numeric<>80000 OR (result->>'originalPrice')::numeric<>100000 THEN RAISE EXCEPTION 'variant override price'; END IF;
 UPDATE public.bien_the_san_pham SET gia_ban_rieng=NULL WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen';
 result:=public.xu_ly_cua_hang(uid,'saveProduct',jsonb_build_object(
   'id',pid,'name','Áo giảm giá','categoryId',cid,'price',100000,'regularPrice',100000,
   'stock',5,'sizes','S,M','colors','Đen,Trắng',
   'promotion',jsonb_build_object('type','PERCENT','value',10),
   'variantPrices',jsonb_build_array(jsonb_build_object(
     'size','S','color','Đen','regularPrice',90000
   ))
 ));
 result:=public.gia_ban_bien_the(pid,'S','Đen');
 IF (result->>'price')::numeric<>81000 THEN RAISE EXCEPTION 'saved percentage and variant price'; END IF;
 result:=public.xu_ly_cua_hang(uid,'saveProduct',jsonb_build_object(
   'id',pid,'name','Áo giảm giá','categoryId',cid,'price',100000,'regularPrice',100000,
   'stock',5,'sizes','S,M','colors','Đen,Trắng',
   'promotion',jsonb_build_object('type','FIXED_PRICE','value',90000),
   'variantPrices',jsonb_build_array(jsonb_build_object(
     'size','S','color','Đen','regularPrice',90000,'salePrice',80000
   ))
 ));
 result:=public.gia_ban_bien_the(pid,'S','Đen');
 IF (result->>'price')::numeric<>80000 THEN RAISE EXCEPTION 'saved fixed variant promotion'; END IF;
 result:=public.xu_ly_cua_hang(uid,'saveProduct',jsonb_build_object(
   'id',pid,'name','Áo giảm giá','categoryId',cid,'price',100000,'regularPrice',100000,
   'stock',5,'sizes','S,M','colors','Đen,Trắng','promotion',NULL,
   'variantPrices',jsonb_build_array(jsonb_build_object(
     'size','S','color','Đen','regularPrice',NULL,'salePrice',NULL
   ))
 ));
 result:=public.gia_ban_bien_the(pid,'S','Đen');
 IF (result->>'price')::numeric<>100000 THEN RAISE EXCEPTION 'promotion removal restores regular price'; END IF;
 UPDATE public.san_pham SET khuyen_mai=jsonb_build_object('type','PERCENT','value',10) WHERE ma_san_pham=pid;
 result:=public.gia_ban_bien_the(pid,'S','Đen');
 IF (result->>'price')::numeric<>90000 THEN RAISE EXCEPTION 'percentage product promotion price'; END IF;
 UPDATE public.san_pham SET khuyen_mai=jsonb_build_object('type','AMOUNT','value',5000) WHERE ma_san_pham=pid;
 result:=public.gia_ban_bien_the(pid,'S','Đen');
 IF (result->>'price')::numeric<>95000 THEN RAISE EXCEPTION 'fixed amount product promotion price'; END IF;
 UPDATE public.san_pham SET khuyen_mai=jsonb_build_object('type','FIXED_PRICE','value',90000) WHERE ma_san_pham=pid;
 UPDATE public.bien_the_san_pham SET gia_khuyen_mai_rieng=80000 WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen';
 result:=public.gia_ban_bien_the(pid,'S','Đen');
 IF (result->>'price')::numeric<>80000 THEN RAISE EXCEPTION 'variant sale price override'; END IF;
 UPDATE public.bien_the_san_pham SET gia_khuyen_mai_rieng=NULL WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen';
 UPDATE public.san_pham SET khuyen_mai=jsonb_build_object(
   'type','FIXED_PRICE','value',90000,
   'startAt',(now()-interval '2 days')::text,
   'endAt',(now()-interval '1 day')::text
 ) WHERE ma_san_pham=pid;
 result:=public.gia_ban_bien_the(pid,'S','Đen');
 IF (result->>'price')::numeric<>100000 THEN RAISE EXCEPTION 'expired product promotion must not apply'; END IF;
 UPDATE public.san_pham SET khuyen_mai=NULL WHERE ma_san_pham=pid;
 IF (SELECT sum(so_luong_ton) FROM public.bien_the_san_pham WHERE ma_san_pham=pid)<>5 THEN RAISE EXCEPTION 'inventory init'; END IF;
 IF NOT EXISTS(SELECT 1 FROM public.lich_su_kho WHERE ma_nguoi_thuc_hien=uid AND loai_bien_dong='NHAP' AND so_luong_thay_doi=5 AND so_luong_truoc=0 AND so_luong_sau=5) THEN RAISE EXCEPTION 'initial stock receipt history'; END IF;
 result:=public.xu_ly_cua_hang(uid,'saveProduct',jsonb_build_object('id',pid,'stockAddition',2,'stockSize','S','stockColor','Đen'));
 IF (SELECT sum(so_luong_ton) FROM public.bien_the_san_pham WHERE ma_san_pham=pid)<>7 THEN RAISE EXCEPTION 'inventory adjust'; END IF;
 IF NOT EXISTS(SELECT 1 FROM public.lich_su_kho WHERE ma_nguoi_thuc_hien=uid AND loai_bien_dong='NHAP' AND so_luong_thay_doi=2 AND so_luong_truoc=5 AND so_luong_sau=7) THEN RAISE EXCEPTION 'stock receipt history'; END IF;
 result:=public.xu_ly_cua_hang(uid,'saveProduct',jsonb_build_object('id',pid,'name','Áo giảm giá','categoryId',cid,'price',100000,'listPrice',100000,'regularPrice',100000,'stock',7,'stockAddition',3,'stockSize','M','stockColor','Trắng','sizes','S,M,L','colors','Đen,Trắng,Be','active',true));
 IF (SELECT so_luong_ton FROM public.bien_the_san_pham WHERE ma_san_pham=pid AND kich_co='M' AND mau_sac='Trắng')<>3 THEN RAISE EXCEPTION 'variant stock receipt'; END IF;
 IF result->>'stockAddition' IS DISTINCT FROM '3' OR result->>'stock' IS DISTINCT FROM '10'
   OR NOT (
     (result#>>'{variantStock,size}' IS NOT DISTINCT FROM 'M'
       AND result#>>'{variantStock,color}' IS NOT DISTINCT FROM 'Trắng'
       AND result#>>'{variantStock,stock}' IS NOT DISTINCT FROM '3')
     OR (result->>'variantStock' IS NOT DISTINCT FROM '3'
       AND EXISTS(SELECT 1 FROM public.bien_the_san_pham
         WHERE ma_bien_the=(result->>'variantId')::uuid
           AND ma_san_pham=pid AND kich_co='M' AND mau_sac='Trắng' AND so_luong_ton=3))
   ) THEN RAISE EXCEPTION 'stock addition response must identify confirmed variant and totals'; END IF;
 IF (SELECT count(*) FROM public.bien_the_san_pham WHERE ma_san_pham=pid)<>4
   THEN RAISE EXCEPTION 'stock addition must not create variants from size/color cross product'; END IF;
 IF NOT EXISTS(SELECT 1 FROM public.lich_su_kho WHERE ma_nguoi_thuc_hien=uid AND loai_bien_dong='NHAP' AND so_luong_thay_doi=3 AND so_luong_truoc=0 AND so_luong_sau=3) THEN RAISE EXCEPTION 'variant stock receipt history'; END IF;
 IF (SELECT sum(so_luong_ton) FROM public.bien_the_san_pham WHERE ma_san_pham=pid)<>10 THEN RAISE EXCEPTION 'variant stock total'; END IF;
 result:=public.xu_ly_cua_hang(uid,'saveProduct',jsonb_build_object('id','00000000-0000-4000-8000-000000000126','name','Áo giá thường','categoryId',cid,'regularPrice',90000,'stock',0,'sizes','S','colors','Đen','active',true));
 IF (SELECT gia_ban FROM public.san_pham WHERE ma_san_pham='00000000-0000-4000-8000-000000000126')<>90000 OR (SELECT gia_niem_yet FROM public.san_pham WHERE ma_san_pham='00000000-0000-4000-8000-000000000126')<>90000 THEN RAISE EXCEPTION 'regular product price save'; END IF;
 IF (SELECT data->>'reviewCount' FROM public.api_san_pham WHERE id::text='00000000-0000-4000-8000-000000000126')<>'0'
   OR (SELECT data->>'soldCount' FROM public.api_san_pham WHERE id::text='00000000-0000-4000-8000-000000000126')<>'0' THEN RAISE EXCEPTION 'empty product card metrics'; END IF;
 result:=public.xu_ly_cua_hang(uid,'saveVoucher',jsonb_build_object('code','KIEMTHU10','name','Giảm 10%','percent',true,'value',0.1,'minimum',100000,'limit',3,'startAt',extract(epoch from now()-interval '1 day')*1000,'endAt',extract(epoch from now()+interval '1 day')*1000,'active',true));
 UPDATE public.tai_khoan SET ma_vai_tro=1 WHERE ma_tai_khoan=uid;
 result:=public.quan_ly_dia_chi_giao_hang(uid,'saveAddress',jsonb_build_object('name','Khách thử','phone','0901234567','address','1 Đường A','type','Nhà riêng','default',true));
 address_id:=(result->>'id')::uuid;
 result:=public.quan_ly_dia_chi_giao_hang(uid,'saveAddress',jsonb_build_object('id',address_id,'name','Khách thử đã sửa','phone','0901234567','address','2 Đường A','type','Nhà riêng','default',true));
 IF (result->>'id')::uuid<>address_id OR (SELECT count(*) FROM public.dia_chi_giao_hang WHERE ma_tai_khoan=uid AND trang_thai IS TRUE)<>1 THEN RAISE EXCEPTION 'address update must preserve UUID and row'; END IF;
 result:=public.quan_ly_dia_chi_giao_hang(uid,'saveAddress',jsonb_build_object('name','Khách phụ','phone','0912345678','address','3 Đường B','type','Văn phòng','default',false));
 second_address_id:=(result->>'id')::uuid;
 result:=public.quan_ly_dia_chi_giao_hang(uid,'setDefaultAddress',jsonb_build_object('id',second_address_id));
 result:=public.dong_bo_gio_hang_va_yeu_thich(uid,jsonb_build_object('revision',0,'cart',jsonb_build_array(jsonb_build_object('productId',pid,'size','S','color','Đen','quantity',2)),'addresses','[]'::jsonb,'favorites',jsonb_build_array(jsonb_build_object('productId',pid))));
 IF NOT EXISTS (SELECT 1 FROM public.chi_tiet_gio_hang c JOIN public.gio_hang g USING (ma_gio_hang)
   WHERE g.ma_tai_khoan=uid AND c.so_luong=2) THEN RAISE EXCEPTION 'cart save'; END IF;
 IF (SELECT count(*) FROM public.dia_chi_giao_hang WHERE ma_tai_khoan=uid AND trang_thai IS TRUE AND mac_dinh=true)<>1
   OR NOT EXISTS(SELECT 1 FROM public.dia_chi_giao_hang WHERE ma_dia_chi=address_id AND ten_nguoi_nhan='Khách thử đã sửa')
   THEN RAISE EXCEPTION 'state sync must not rewrite addresses or defaults'; END IF;
 IF NOT EXISTS (SELECT 1 FROM public.san_pham_yeu_thich
   WHERE ma_tai_khoan=uid AND ma_san_pham=pid) THEN RAISE EXCEPTION 'favorite'; END IF;
 result:=public.dat_hang_voi_uu_dai_gio_hang(uid,jsonb_build_object('requestId','123e4567-e89b-12d3-a456-426614174000','addressId',second_address_id,'recipient','Khách phụ','phone','0912345678','address','3 Đường B','shippingCode','standard','paymentMethod','COD','voucher','KIEMTHU10','expectedTotal',195000,'items',jsonb_build_array(jsonb_build_object('productId',pid,'size','S','color','Đen','quantity',2))));
 oid:=(result->>'orderId')::uuid;
 IF (SELECT tong_tien FROM public.don_hang WHERE ma_don_hang=oid)<>195000 THEN RAISE EXCEPTION 'total with voucher'; END IF;
 IF NOT EXISTS(
   SELECT 1 FROM public.hoa_don h
   JOIN public.don_hang d ON d.ma_don_hang=h.ma_don_hang
   WHERE h.ma_don_hang=oid
     AND h.tam_tinh=d.tam_tinh
     AND h.phi_van_chuyen=d.phi_van_chuyen
     AND h.so_tien_giam=d.so_tien_giam
     AND h.tong_tien=d.tong_tien
 ) THEN RAISE EXCEPTION 'invoice totals must match the order'; END IF;
 IF (SELECT ma_dia_chi FROM public.don_hang WHERE ma_don_hang=oid)<>second_address_id THEN RAISE EXCEPTION 'order address foreign key'; END IF;
 result:=public.quan_ly_dia_chi_giao_hang(uid,'deleteAddress',jsonb_build_object('id',second_address_id));
 IF (SELECT trang_thai FROM public.dia_chi_giao_hang WHERE ma_dia_chi=second_address_id) IS DISTINCT FROM false
   OR (SELECT ma_dia_chi FROM public.don_hang WHERE ma_don_hang=oid)<>second_address_id
   OR (SELECT count(*) FROM public.dia_chi_giao_hang WHERE ma_tai_khoan=uid AND trang_thai IS TRUE AND mac_dinh IS TRUE)<>1
   THEN RAISE EXCEPTION 'order-referenced address soft delete and default reassignment'; END IF;
 IF (SELECT so_luong_ton FROM public.bien_the_san_pham WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen')<>5 THEN RAISE EXCEPTION 'stock deduct'; END IF;
 SELECT ma_chi_tiet_don INTO review_line FROM public.chi_tiet_don_hang WHERE ma_don_hang=oid AND ma_san_pham=pid LIMIT 1;
 SELECT so_don_hang INTO order_code FROM public.don_hang WHERE ma_don_hang=oid;
 UPDATE public.don_hang SET trang_thai_don='DA_GIAO' WHERE ma_don_hang=oid;
 result:=public.xu_ly_cua_hang(uid,'saveReview',jsonb_build_object('orderId',oid,'detailId',review_line,'stars',5,'text','Kiểm thử thống kê'));
 IF (SELECT data->>'ratingAverage' FROM public.api_san_pham WHERE id::text=pid::text)<>'5.0'
   OR (SELECT data->>'reviewCount' FROM public.api_san_pham WHERE id::text=pid::text)<>'1'
   OR (SELECT data->>'soldCount' FROM public.api_san_pham WHERE id::text=pid::text)<>'2' THEN RAISE EXCEPTION 'visible review and delivered sales metrics'; END IF;
 UPDATE public.don_hang SET so_don_hang='DEMO-DT-metric-test' WHERE ma_don_hang=oid;
 IF (SELECT data->>'soldCount' FROM public.api_san_pham WHERE id::text=pid::text)<>'0' THEN RAISE EXCEPTION 'demo order excluded from sold metrics'; END IF;
 UPDATE public.don_hang SET so_don_hang=order_code,trang_thai_don='CHO_XAC_NHAN' WHERE ma_don_hang=oid;
 result:=public.xu_ly_cua_hang(uid,'updateOrderStatus',jsonb_build_object('orderId',oid,'status','Đã hủy'));
 IF (SELECT so_luong_ton FROM public.bien_the_san_pham WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen')<>7 THEN RAISE EXCEPTION 'stock restore'; END IF;
 result:=public.xu_ly_cua_hang(uid,'sendSupport','{"text":"Cần hỗ trợ"}');tid:=(result->>'ticketId')::uuid;
 result:=public.xu_ly_cua_hang(uid,'markMessagesRead',jsonb_build_object('ticketId',tid));
END $test$;
ROLLBACK;
