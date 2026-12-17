-- BAN THOI TRANG — relational backend for 25 Vietnamese tables.
-- Invoke only from a trusted Edge Function with a verified Supabase Auth token.
-- SECURITY INVOKER + EXECUTE only service_role: not callable by mobile/anon.
CREATE OR REPLACE FUNCTION public.xu_ly_cua_hang(p_nguoi_dung uuid,p_hanh_dong text,p_du_lieu jsonb DEFAULT '{}'::jsonb)
RETURNS jsonb LANGUAGE plpgsql SECURITY INVOKER SET search_path = '' AS $BODY$
DECLARE
 u public.tai_khoan%ROWTYPE; ad boolean; id uuid; target uuid; obj jsonb;
 k text; code text; st text; newst text; pay text; phone text; addr text; recipient text;
 product uuid; variant uuid; cat uuid; order_id uuid; line_id uuid; ticket uuid;
 quantity integer; inventory integer; oldstock integer; lim integer; revision bigint; variant_stock integer;
 amount numeric(15,0); subtotal numeric(15,0); shipping numeric(15,0); discount numeric(15,0); grand numeric(15,0);
 v public.ma_giam_gia%ROWTYPE; p public.san_pham%ROWTYPE; vr public.bien_the_san_pham%ROWTYPE; od public.don_hang%ROWTYPE;
 prior public.tai_khoan%ROWTYPE; outjson jsonb; img text; sizes text[]; colors text[]; sz text; col text;
 created timestamp with time zone; ended timestamp with time zone; count_rows int; exists_id uuid; delta integer;
BEGIN
 SELECT * INTO u FROM public.tai_khoan WHERE ma_tai_khoan=p_nguoi_dung;
 IF NOT FOUND OR u.trang_thai IS NOT TRUE THEN RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa'; END IF;
 ad:=u.ma_vai_tro=2;
 IF p_hanh_dong='ensureProfile' THEN
   INSERT INTO public.gio_hang(ma_tai_khoan) VALUES(p_nguoi_dung) ON CONFLICT(ma_tai_khoan) DO NOTHING;
   RETURN jsonb_build_object('ok',true);
 ELSIF p_hanh_dong='saveProfile' THEN
   UPDATE public.tai_khoan SET ho_ten=left(coalesce(p_du_lieu->>'name',''),150),so_dien_thoai=left(coalesce(p_du_lieu->>'phone',''),20),
     ngay_sinh=CASE WHEN coalesce(p_du_lieu->>'birthday','')='' THEN null
       WHEN (p_du_lieu->>'birthday') ~ '^\d{4}-\d{2}-\d{2}$' THEN (p_du_lieu->>'birthday')::date
       WHEN (p_du_lieu->>'birthday') ~ '^\d{2}/\d{2}/\d{4}$' THEN to_date(p_du_lieu->>'birthday','DD/MM/YYYY') ELSE null END,
     gioi_tinh=left(coalesce(p_du_lieu->>'gender',''),20),
     anh_dai_dien=CASE WHEN coalesce(p_du_lieu->>'avatar','') <> ''
       THEN left(p_du_lieu->>'avatar',2048) ELSE anh_dai_dien END
     WHERE ma_tai_khoan=p_nguoi_dung;
   RETURN jsonb_build_object('ok',true);
 ELSIF p_hanh_dong='saveState' THEN
   -- Synchronize owner-only personal data within a single DB transaction.
   SELECT phien_ban INTO revision FROM public.gio_hang WHERE ma_tai_khoan=p_nguoi_dung FOR UPDATE;
   IF NOT FOUND THEN INSERT INTO public.gio_hang(ma_tai_khoan) VALUES(p_nguoi_dung) RETURNING phien_ban INTO revision; END IF;
   IF (p_du_lieu ? 'revision') AND (p_du_lieu->>'revision')::bigint <> revision THEN
      RAISE EXCEPTION 'Giỏ hàng đã thay đổi trên thiết bị khác. Hãy tải lại.';
   END IF;
   DELETE FROM public.chi_tiet_gio_hang WHERE ma_gio_hang=(SELECT ma_gio_hang FROM public.gio_hang WHERE ma_tai_khoan=p_nguoi_dung);
   FOR obj IN SELECT value FROM jsonb_array_elements(coalesce(p_du_lieu->'cart','[]'::jsonb)) LOOP
      product:=(obj->>'productId')::uuid; sz:=obj->>'size';col:=obj->>'color';quantity:=(obj->>'quantity')::integer;
      IF quantity<1 OR quantity>99 THEN RAISE EXCEPTION 'Số lượng giỏ hàng không hợp lệ'; END IF;
      SELECT ma_bien_the,so_luong_ton INTO variant,variant_stock FROM public.bien_the_san_pham WHERE ma_san_pham=product AND kich_co=sz AND mau_sac=col AND trang_thai=true FOR UPDATE;
      IF variant IS NULL THEN RAISE EXCEPTION 'Kích cỡ hoặc màu sắc sản phẩm không tồn tại'; END IF;
      IF quantity>variant_stock THEN RAISE EXCEPTION 'Không đủ tồn kho cho size/màu đã chọn. Trong kho còn % sản phẩm',variant_stock; END IF;
      INSERT INTO public.chi_tiet_gio_hang(ma_gio_hang,ma_bien_the,so_luong)
        VALUES((SELECT ma_gio_hang FROM public.gio_hang WHERE ma_tai_khoan=p_nguoi_dung),variant,quantity)
        ON CONFLICT (ma_gio_hang,ma_bien_the) DO UPDATE SET so_luong=excluded.so_luong;
   END LOOP;
   -- Addresses are managed by owner-scoped address RPCs, never replaced by state sync.
   DELETE FROM public.san_pham_yeu_thich WHERE ma_tai_khoan=p_nguoi_dung;
   FOR obj IN SELECT value FROM jsonb_array_elements(coalesce(p_du_lieu->'favorites','[]'::jsonb)) LOOP
      INSERT INTO public.san_pham_yeu_thich(ma_tai_khoan,ma_san_pham) VALUES(p_nguoi_dung,(obj->>'productId')::uuid)
      ON CONFLICT(ma_tai_khoan,ma_san_pham) DO NOTHING;
   END LOOP;
   UPDATE public.gio_hang SET phien_ban=phien_ban+1 WHERE ma_tai_khoan=p_nguoi_dung RETURNING phien_ban INTO revision;
   RETURN jsonb_build_object('revision',revision);
 ELSIF p_hanh_dong='saveCategory' THEN
   IF NOT ad THEN RAISE EXCEPTION 'Không có quyền quản trị'; END IF;
   id:=coalesce(nullif(p_du_lieu->>'id','')::uuid,gen_random_uuid());
   INSERT INTO public.danh_muc(ma_danh_muc,ten_danh_muc,mo_ta,trang_thai)
    VALUES(id,left(p_du_lieu->>'name',150),p_du_lieu->>'description',coalesce((p_du_lieu->>'active')::boolean,true))
    ON CONFLICT(ma_danh_muc) DO UPDATE SET ten_danh_muc=excluded.ten_danh_muc,mo_ta=excluded.mo_ta,trang_thai=excluded.trang_thai;
   RETURN jsonb_build_object('id',id);
 ELSIF p_hanh_dong='saveProduct' THEN
   IF NOT ad THEN RAISE EXCEPTION 'Không có quyền quản trị'; END IF;
   id:=coalesce(nullif(p_du_lieu->>'id','')::uuid,gen_random_uuid());cat:=(p_du_lieu->>'categoryId')::uuid;
   IF NOT EXISTS(SELECT 1 FROM public.danh_muc WHERE ma_danh_muc=cat AND trang_thai) THEN RAISE EXCEPTION 'Danh mục không hoạt động'; END IF;
   amount:=round(coalesce(nullif(p_du_lieu->>'price','')::numeric,
      nullif(p_du_lieu->>'regularPrice','')::numeric,0));
   inventory:=coalesce(nullif(p_du_lieu->>'stock','')::integer,
      (SELECT coalesce(sum(so_luong_ton),0)::integer FROM public.bien_the_san_pham WHERE ma_san_pham=id),0);
   IF amount<0 OR inventory<0 THEN RAISE EXCEPTION 'Giá hoặc tồn kho không hợp lệ'; END IF;
   INSERT INTO public.san_pham(ma_san_pham,ma_danh_muc,ten_san_pham,mo_ta,gia_ban,gia_niem_yet,nguong_canh_bao_ton,trang_thai)
    VALUES(id,cat,left(p_du_lieu->>'name',255),p_du_lieu->>'description',amount,round(coalesce(nullif(p_du_lieu->>'listPrice','')::numeric,nullif(p_du_lieu->>'regularPrice','')::numeric,amount)),coalesce((p_du_lieu->>'lowStockThreshold')::integer,5),coalesce((p_du_lieu->>'active')::boolean,true))
    ON CONFLICT(ma_san_pham) DO UPDATE SET ma_danh_muc=excluded.ma_danh_muc,ten_san_pham=excluded.ten_san_pham,mo_ta=excluded.mo_ta,gia_ban=excluded.gia_ban,gia_niem_yet=excluded.gia_niem_yet,nguong_canh_bao_ton=excluded.nguong_canh_bao_ton,trang_thai=excluded.trang_thai;
   sizes:=string_to_array(coalesce(nullif(p_du_lieu->>'sizes',''),'S,M,L,XL'),',');
   colors:=string_to_array(coalesce(nullif(p_du_lieu->>'colors',''),'Đen,Trắng,Xanh ngọc,Be'),',');
   -- Inventory changes use the selected size/color variant and are recorded atomically.
   IF NOT (p_du_lieu ? 'stockAddition') THEN
     FOREACH sz IN ARRAY sizes LOOP FOREACH col IN ARRAY colors LOOP
       INSERT INTO public.bien_the_san_pham(ma_san_pham,ma_hang_hoa,kich_co,mau_sac,so_luong_ton)
         VALUES(id,'SKU-'||replace(id::text,'-','')||'-'||md5(sz||':'||col),btrim(sz),btrim(col),0)
         ON CONFLICT(ma_san_pham,kich_co,mau_sac) DO NOTHING;
     END LOOP; END LOOP;
   END IF;
   img:=coalesce(p_du_lieu->>'imageUrl','');
   SELECT coalesce(sum(so_luong_ton),0)::integer INTO oldstock FROM public.bien_the_san_pham WHERE ma_san_pham=id;
   IF p_du_lieu ? 'stockAddition' THEN
      delta:=(p_du_lieu->>'stockAddition')::integer;
      IF delta<=0 THEN RAISE EXCEPTION 'Số lượng nhập kho phải lớn hơn 0'; END IF;
   ELSE
      delta:=inventory-oldstock;
   END IF;
   IF delta<>0 THEN
      IF delta>0 AND coalesce(p_du_lieu->>'stockSize','')<>'' AND coalesce(p_du_lieu->>'stockColor','')<>'' THEN
        SELECT ma_bien_the,so_luong_ton INTO variant,oldstock FROM public.bien_the_san_pham
          WHERE ma_san_pham=id AND kich_co=btrim(p_du_lieu->>'stockSize')
            AND mau_sac=btrim(p_du_lieu->>'stockColor') FOR UPDATE;
        IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy biến thể size/màu để nhập kho'; END IF;
      ELSE
        SELECT ma_bien_the,so_luong_ton INTO variant,oldstock FROM public.bien_the_san_pham
          WHERE ma_san_pham=id ORDER BY ngay_tao,ma_bien_the LIMIT 1 FOR UPDATE;
      END IF;
      IF variant IS NULL THEN RAISE EXCEPTION 'Sản phẩm chưa có biến thể để cập nhật kho'; END IF;
      IF oldstock+delta<0 THEN RAISE EXCEPTION 'Không thể giảm tồn tổng: biến thể đầu tiên không đủ hàng; cần chỉnh kho theo size/màu'; END IF;
      UPDATE public.bien_the_san_pham SET so_luong_ton=so_luong_ton+delta WHERE ma_bien_the=variant;
      INSERT INTO public.lich_su_kho(ma_bien_the,loai_bien_dong,so_luong_thay_doi,so_luong_truoc,so_luong_sau,ly_do,ma_nguoi_thuc_hien)
       VALUES(variant,CASE WHEN delta>0 THEN 'NHAP' ELSE 'DIEU_CHINH' END,delta,oldstock,oldstock+delta,
         CASE WHEN delta>0 THEN 'Admin nhập kho' ELSE 'Admin điều chỉnh tổng tồn' END,p_nguoi_dung);
   END IF;
   IF img<>'' THEN
      IF img NOT LIKE 'https://%' THEN RAISE EXCEPTION 'Ảnh phải dùng HTTPS'; END IF;
      UPDATE public.hinh_anh_san_pham SET la_anh_chinh=false
       WHERE ma_san_pham=id AND la_anh_chinh IS TRUE;
      UPDATE public.hinh_anh_san_pham SET la_anh_chinh=true
       WHERE ma_san_pham=id AND duong_dan_anh=img;
      IF NOT FOUND THEN
        INSERT INTO public.hinh_anh_san_pham(ma_san_pham,duong_dan_anh,la_anh_chinh)
         VALUES(id,img,true);
      END IF;
   END IF;
   IF p_du_lieu ? 'stockAddition' THEN
     SELECT * INTO vr FROM public.bien_the_san_pham WHERE ma_bien_the=variant;
     SELECT coalesce(sum(so_luong_ton),0)::integer INTO inventory
       FROM public.bien_the_san_pham WHERE ma_san_pham=id;
     RETURN jsonb_build_object(
       'id',id,
       'stockAddition',delta,
       'variantStock',jsonb_build_object('size',vr.kich_co,'color',vr.mau_sac,'stock',vr.so_luong_ton),
       'stock',inventory
     );
   END IF;
   RETURN jsonb_build_object('id',id);
 ELSIF p_hanh_dong='saveVoucher' THEN
   IF NOT ad THEN RAISE EXCEPTION 'Không có quyền quản trị'; END IF;
   code:=upper(btrim(p_du_lieu->>'code'));
   IF coalesce(code,'')='' THEN RAISE EXCEPTION 'Mã giảm giá trống'; END IF;
   created:=to_timestamp((p_du_lieu->>'startAt')::numeric/1000);
   ended:=to_timestamp((p_du_lieu->>'endAt')::numeric/1000);
   INSERT INTO public.ma_giam_gia(ma_ap_dung,ten_chuong_trinh,loai_giam,gia_tri_giam,gia_tri_don_toi_thieu,so_lan_su_dung_toi_da,ngay_bat_dau,ngay_ket_thuc,trang_thai)
    VALUES(code,left(p_du_lieu->>'name',200),CASE WHEN (p_du_lieu->>'percent')::boolean THEN 'PHAN_TRAM' ELSE 'SO_TIEN' END,
      CASE WHEN (p_du_lieu->>'percent')::boolean THEN (p_du_lieu->>'value')::numeric*100 ELSE (p_du_lieu->>'value')::numeric END,
      (p_du_lieu->>'minimum')::numeric,(p_du_lieu->>'limit')::integer,created,ended,coalesce((p_du_lieu->>'active')::boolean,true));
   RETURN jsonb_build_object('id',code);
 ELSIF p_hanh_dong='placeOrder' THEN
   -- Entire order and stock debit are atomic, with row locks. Never trust client totals.
   IF p_du_lieu->>'paymentMethod' NOT IN ('COD','VNPAY') THEN RAISE EXCEPTION 'Phương thức thanh toán không hợp lệ'; END IF;
   code:=coalesce(nullif(p_du_lieu->>'requestId',''),gen_random_uuid()::text);
   IF code !~ '^[a-zA-Z0-9-]{8,80}$' THEN RAISE EXCEPTION 'Mã yêu cầu không hợp lệ'; END IF;
   IF jsonb_array_length(coalesce(p_du_lieu->'items','[]'::jsonb))<1 THEN RAISE EXCEPTION 'Giỏ hàng trống'; END IF;
   IF jsonb_array_length(p_du_lieu->'items')>50 THEN RAISE EXCEPTION 'Giỏ hàng quá lớn'; END IF;
   IF EXISTS (SELECT 1 FROM jsonb_array_elements(p_du_lieu->'items') z GROUP BY z->>'productId',z->>'size',z->>'color' HAVING count(*)>1)
      THEN RAISE EXCEPTION 'Giỏ hàng có biến thể trùng lặp'; END IF;
   SELECT * INTO od FROM public.don_hang WHERE so_don_hang='BT-'||left(code,24) AND ma_tai_khoan=p_nguoi_dung;
   IF FOUND THEN RETURN jsonb_build_object('orderId',od.ma_don_hang,'total',od.tong_tien); END IF;
   recipient:=btrim(coalesce(p_du_lieu->>'recipient',''));phone:=btrim(coalesce(p_du_lieu->>'phone',''));addr:=btrim(coalesce(p_du_lieu->>'address',''));
   IF length(recipient)<2 OR length(phone)<9 OR length(addr)<5 THEN RAISE EXCEPTION 'Thiếu thông tin giao hàng'; END IF;
   shipping:=CASE p_du_lieu->>'shippingCode' WHEN 'express' THEN 30000 ELSE 15000 END;
   subtotal:=0;
   -- Lock variants in a deterministic order to reduce deadlocks.
   FOR obj IN SELECT value FROM jsonb_array_elements(p_du_lieu->'items') ORDER BY value->>'productId',value->>'size',value->>'color' LOOP
      product:=(obj->>'productId')::uuid;sz:=obj->>'size';col:=obj->>'color';quantity:=(obj->>'quantity')::integer;
      IF quantity<1 OR quantity>99 THEN RAISE EXCEPTION 'Số lượng không hợp lệ'; END IF;
      SELECT * INTO vr FROM public.bien_the_san_pham WHERE ma_san_pham=product AND kich_co=sz AND mau_sac=col AND trang_thai=true FOR UPDATE;
      IF NOT FOUND OR vr.so_luong_ton<quantity THEN RAISE EXCEPTION 'Hết hàng hoặc thiếu hàng: % / %',sz,col; END IF;
      SELECT * INTO p FROM public.san_pham WHERE ma_san_pham=product AND trang_thai=true;
      IF NOT FOUND THEN RAISE EXCEPTION 'Sản phẩm ngừng bán'; END IF;
      subtotal:=subtotal+quantity*coalesce(vr.gia_ban_rieng,p.gia_ban);
   END LOOP;
   discount:=0;
   k:=code; code:=btrim(coalesce(p_du_lieu->>'voucher',''));
   IF code<>'' THEN
      SELECT * INTO v FROM public.ma_giam_gia WHERE ma_ap_dung=upper(code) FOR UPDATE;
      IF NOT FOUND OR NOT v.trang_thai OR now()<v.ngay_bat_dau OR now()>v.ngay_ket_thuc OR subtotal<v.gia_tri_don_toi_thieu OR (v.so_lan_su_dung_toi_da IS NOT NULL AND v.so_lan_da_su_dung>=v.so_lan_su_dung_toi_da) THEN RAISE EXCEPTION 'Mã giảm giá không hợp lệ'; END IF;
      IF v.so_lan_moi_khach IS NOT NULL AND (SELECT count(*) FROM public.su_dung_ma_giam_gia WHERE ma_giam_gia=v.ma_giam_gia AND ma_tai_khoan=p_nguoi_dung AND trang_thai='DA_DUNG')>=v.so_lan_moi_khach THEN RAISE EXCEPTION 'Đã hết lượt sử dụng voucher'; END IF;
      discount:=least(subtotal,CASE WHEN v.loai_giam='PHAN_TRAM' THEN round(subtotal*v.gia_tri_giam/100) ELSE v.gia_tri_giam END);
      IF v.so_tien_giam_toi_da IS NOT NULL THEN discount:=least(discount,v.so_tien_giam_toi_da); END IF;
   END IF;
   grand:=greatest(0,subtotal+shipping-discount);
   INSERT INTO public.don_hang(so_don_hang,ma_tai_khoan,ten_nguoi_nhan,so_dien_thoai_nhan,dia_chi_nhan,phuong_thuc_van_chuyen,phuong_thuc_thanh_toan,ma_giam_gia,tam_tinh,phi_van_chuyen,so_tien_giam,tong_tien)
      VALUES('BT-'||left(k,24),p_nguoi_dung,recipient,phone,addr,CASE WHEN p_du_lieu->>'shippingCode'='express' THEN 'NHANH' ELSE 'TIEU_CHUAN' END,p_du_lieu->>'paymentMethod',v.ma_giam_gia,subtotal,shipping,discount,grand) RETURNING ma_don_hang INTO order_id;
   FOR obj IN SELECT value FROM jsonb_array_elements(p_du_lieu->'items') LOOP
      product:=(obj->>'productId')::uuid;sz:=obj->>'size';col:=obj->>'color';quantity:=(obj->>'quantity')::integer;
      SELECT * INTO vr FROM public.bien_the_san_pham WHERE ma_san_pham=product AND kich_co=sz AND mau_sac=col FOR UPDATE;
      SELECT * INTO p FROM public.san_pham WHERE ma_san_pham=product;
      amount:=coalesce(vr.gia_ban_rieng,p.gia_ban);
      INSERT INTO public.chi_tiet_don_hang(ma_don_hang,ma_san_pham,ma_bien_the,ten_san_pham,kich_co,mau_sac,don_gia,so_luong,thanh_tien)
        VALUES(order_id,product,vr.ma_bien_the,p.ten_san_pham,sz,col,amount,quantity,amount*quantity) RETURNING ma_chi_tiet_don INTO line_id;
      oldstock:=vr.so_luong_ton;
      UPDATE public.bien_the_san_pham SET so_luong_ton=so_luong_ton-quantity WHERE ma_bien_the=vr.ma_bien_the;
      INSERT INTO public.lich_su_kho(ma_bien_the,ma_don_hang,loai_bien_dong,so_luong_thay_doi,so_luong_truoc,so_luong_sau,ly_do,ma_nguoi_thuc_hien)
       VALUES(vr.ma_bien_the,order_id,'XUAT',-quantity,oldstock,oldstock-quantity,'Đặt hàng ' || coalesce(p_du_lieu->>'paymentMethod', 'COD'),p_nguoi_dung);
   END LOOP;
   IF v.ma_giam_gia IS NOT NULL THEN
      UPDATE public.ma_giam_gia SET so_lan_da_su_dung=so_lan_da_su_dung+1 WHERE ma_giam_gia=v.ma_giam_gia;
      INSERT INTO public.su_dung_ma_giam_gia(ma_giam_gia,ma_tai_khoan,ma_don_hang,so_tien_da_giam,trang_thai)
       VALUES(v.ma_giam_gia,p_nguoi_dung,order_id,discount,'DA_DUNG');
   END IF;
   INSERT INTO public.thanh_toan(ma_don_hang,phuong_thuc,so_tien) VALUES(order_id,p_du_lieu->>'paymentMethod',grand);
   INSERT INTO public.lich_su_trang_thai_don_hang(ma_don_hang,ma_nguoi_thuc_hien,trang_thai_moi) VALUES(order_id,p_nguoi_dung,'CHO_XAC_NHAN');
   INSERT INTO public.hoa_don(so_hoa_don,ma_don_hang,ten_nguoi_mua,so_dien_thoai,dia_chi,tam_tinh,phi_van_chuyen,so_tien_giam,tong_tien,trang_thai)
     VALUES('HD-'||replace(order_id::text,'-',''),order_id,recipient,phone,addr,subtotal,shipping,discount,grand,'TAM_TINH') RETURNING ma_hoa_don INTO id;
   INSERT INTO public.chi_tiet_hoa_don(ma_hoa_don,ma_chi_tiet_don,ten_san_pham,kich_co,mau_sac,so_luong,don_gia,thanh_tien)
     SELECT id,ct.ma_chi_tiet_don,ct.ten_san_pham,ct.kich_co,ct.mau_sac,ct.so_luong,ct.don_gia,ct.thanh_tien FROM public.chi_tiet_don_hang ct WHERE ct.ma_don_hang=order_id;
   INSERT INTO public.thong_bao(ma_tai_khoan,tieu_de,noi_dung,loai_thong_bao,ma_don_hang)
    VALUES(p_nguoi_dung,'Đã nhận đơn hàng','Đơn hàng đã được ghi nhận','DON_HANG',order_id);
   RETURN jsonb_build_object('orderId',order_id,'total',grand);
 ELSIF p_hanh_dong='updateOrderStatus' THEN
   order_id:=(p_du_lieu->>'orderId')::uuid;newst:=p_du_lieu->>'status';
   newst:=CASE newst WHEN 'Chờ xác nhận' THEN 'CHO_XAC_NHAN' WHEN 'Đang xử lý' THEN 'DANG_XU_LY' WHEN 'Đang giao' THEN 'DANG_GIAO' WHEN 'Đã giao' THEN 'DA_GIAO' WHEN 'Đã hủy' THEN 'DA_HUY' ELSE 'KHONG_HOP_LE' END;
   SELECT * INTO od FROM public.don_hang WHERE ma_don_hang=order_id FOR UPDATE;
   IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy đơn'; END IF;
   IF NOT ad AND od.ma_tai_khoan<>p_nguoi_dung THEN RAISE EXCEPTION 'Không có quyền'; END IF;
   IF od.phuong_thuc_thanh_toan='VNPAY' AND od.trang_thai_thanh_toan<>'DA_THANH_TOAN' AND newst IN ('DANG_XU_LY','DANG_GIAO','DA_GIAO') THEN
     RAISE EXCEPTION 'Đơn hàng VNPay chưa thanh toán thành công, không thể xử lý hoặc giao hàng';
   END IF;
   IF NOT ((ad AND ((od.trang_thai_don='CHO_XAC_NHAN' AND newst IN ('DANG_XU_LY','DA_HUY')) OR (od.trang_thai_don='DANG_XU_LY' AND newst IN ('DANG_GIAO','DA_HUY')) OR (od.trang_thai_don='DANG_GIAO' AND newst='DA_GIAO'))) OR
     (NOT ad AND od.trang_thai_don='CHO_XAC_NHAN' AND newst='DA_HUY' AND od.trang_thai_thanh_toan<>'DA_THANH_TOAN')) THEN RAISE EXCEPTION 'Chuyển trạng thái không được phép'; END IF;
   UPDATE public.don_hang SET trang_thai_don=newst,ngay_xac_nhan=CASE WHEN newst='DANG_XU_LY' THEN now() ELSE ngay_xac_nhan END,
    ngay_giao=CASE WHEN newst='DANG_GIAO' THEN now() ELSE ngay_giao END,
    ngay_hoan_thanh=CASE WHEN newst='DA_GIAO' THEN now() ELSE ngay_hoan_thanh END,
    ngay_huy=CASE WHEN newst='DA_HUY' THEN now() ELSE ngay_huy END,
    ma_nguoi_huy=CASE WHEN newst='DA_HUY' THEN p_nguoi_dung ELSE ma_nguoi_huy END
    WHERE ma_don_hang=order_id;
   IF newst='DA_HUY' AND od.trang_thai_thanh_toan='DA_THANH_TOAN' THEN RAISE EXCEPTION 'Đơn đã thanh toán cần hoàn tiền trước khi hủy'; END IF;
   IF newst='DA_HUY' THEN
      FOR obj IN SELECT to_jsonb(ct) FROM public.chi_tiet_don_hang ct WHERE ct.ma_don_hang=order_id ORDER BY ct.ma_bien_the LOOP
       variant:=(obj->>'ma_bien_the')::uuid;quantity:=(obj->>'so_luong')::integer;
       SELECT so_luong_ton INTO oldstock FROM public.bien_the_san_pham WHERE ma_bien_the=variant FOR UPDATE;
       UPDATE public.bien_the_san_pham SET so_luong_ton=so_luong_ton+quantity WHERE ma_bien_the=variant;
       INSERT INTO public.lich_su_kho(ma_bien_the,ma_don_hang,loai_bien_dong,so_luong_thay_doi,so_luong_truoc,so_luong_sau,ly_do,ma_nguoi_thuc_hien)
        VALUES(variant,order_id,'HOAN',quantity,oldstock,oldstock+quantity,'Hủy đơn',p_nguoi_dung);
      END LOOP;
      UPDATE public.su_dung_ma_giam_gia SET trang_thai='DA_HOAN',ngay_hoan_luot=now() WHERE ma_don_hang=order_id AND trang_thai='DA_DUNG';
      IF FOUND THEN UPDATE public.ma_giam_gia SET so_lan_da_su_dung=greatest(0,so_lan_da_su_dung-1) WHERE ma_giam_gia=od.ma_giam_gia; END IF;
   END IF;
   IF newst='DA_GIAO' AND od.phuong_thuc_thanh_toan='COD' THEN
      UPDATE public.don_hang SET trang_thai_thanh_toan='DA_THANH_TOAN' WHERE ma_don_hang=order_id;
      UPDATE public.thanh_toan SET trang_thai='THANH_CONG',ngay_thanh_toan=now() WHERE ma_don_hang=order_id;
   END IF;
   INSERT INTO public.lich_su_trang_thai_don_hang(ma_don_hang,ma_nguoi_thuc_hien,trang_thai_cu,trang_thai_moi)
    VALUES(order_id,p_nguoi_dung,od.trang_thai_don,newst);
   INSERT INTO public.thong_bao(ma_tai_khoan,tieu_de,noi_dung,loai_thong_bao,ma_don_hang)
    VALUES(od.ma_tai_khoan,'Cập nhật đơn hàng','Trạng thái mới: '||newst,'DON_HANG',order_id);
   RETURN jsonb_build_object('ok',true);
 ELSIF p_hanh_dong='sendSupport' THEN
   IF length(btrim(coalesce(p_du_lieu->>'text',''))) NOT BETWEEN 1 AND 2000 THEN
     RAISE EXCEPTION 'Nội dung tin nhắn từ 1 đến 2000 ký tự';
   END IF;
   ticket:=nullif(p_du_lieu->>'ticketId','')::uuid;
   IF ticket IS NULL THEN
     INSERT INTO public.yeu_cau_ho_tro(ma_tai_khoan,tieu_de) VALUES(p_nguoi_dung,'Yêu cầu hỗ trợ') RETURNING ma_yeu_cau INTO ticket;
   ELSE
     IF NOT EXISTS(SELECT 1 FROM public.yeu_cau_ho_tro WHERE ma_yeu_cau=ticket AND trang_thai<>'DA_DONG' AND (ma_tai_khoan=p_nguoi_dung OR ad)) THEN RAISE EXCEPTION 'Không thể gửi tin nhắn'; END IF;
   END IF;
   INSERT INTO public.tin_nhan_ho_tro(ma_yeu_cau,ma_nguoi_gui,noi_dung) VALUES(ticket,p_nguoi_dung,btrim(p_du_lieu->>'text'));
   RETURN jsonb_build_object('ticketId',ticket);
 ELSIF p_hanh_dong='closeSupport' THEN
   IF NOT ad THEN RAISE EXCEPTION 'Không có quyền'; END IF;
   ticket:=(p_du_lieu->>'ticketId')::uuid;
   UPDATE public.yeu_cau_ho_tro SET trang_thai='DA_DONG',ngay_dong=now()
    WHERE ma_yeu_cau=ticket AND trang_thai<>'DA_DONG';
   IF NOT FOUND AND NOT EXISTS(SELECT 1 FROM public.yeu_cau_ho_tro WHERE ma_yeu_cau=ticket AND trang_thai='DA_DONG') THEN
     RAISE EXCEPTION 'Không tìm thấy yêu cầu hỗ trợ';
   END IF;
   RETURN jsonb_build_object('ok',true,'status','DA_DONG');
 ELSIF p_hanh_dong='markMessagesRead' THEN
   ticket:=(p_du_lieu->>'ticketId')::uuid;
   IF NOT EXISTS(SELECT 1 FROM public.yeu_cau_ho_tro WHERE ma_yeu_cau=ticket AND (ma_tai_khoan=p_nguoi_dung OR ad)) THEN RAISE EXCEPTION 'Không có quyền'; END IF;
   UPDATE public.tin_nhan_ho_tro SET da_doc=true,ngay_doc=now() WHERE ma_yeu_cau=ticket AND ma_nguoi_gui<>p_nguoi_dung AND da_doc=false;
   RETURN jsonb_build_object('ok',true);
 ELSIF p_hanh_dong='saveReview' THEN
   line_id:=(p_du_lieu->>'detailId')::uuid;
   SELECT ct.ma_san_pham INTO product FROM public.chi_tiet_don_hang ct JOIN public.don_hang d ON d.ma_don_hang=ct.ma_don_hang
     WHERE ct.ma_chi_tiet_don=line_id AND ct.ma_don_hang=(p_du_lieu->>'orderId')::uuid AND d.ma_tai_khoan=p_nguoi_dung AND d.trang_thai_don='DA_GIAO';
   IF NOT FOUND THEN RAISE EXCEPTION 'Chỉ đánh giá sản phẩm đã nhận'; END IF;
   INSERT INTO public.danh_gia_san_pham(ma_tai_khoan,ma_san_pham,ma_chi_tiet_don,so_sao,noi_dung)
    VALUES(p_nguoi_dung,product,line_id,(p_du_lieu->>'stars')::smallint,left(coalesce(p_du_lieu->>'text',''),2000))
    ON CONFLICT(ma_chi_tiet_don) DO UPDATE SET so_sao=excluded.so_sao,noi_dung=excluded.noi_dung,ngay_cap_nhat=now();
   RETURN jsonb_build_object('ok',true);
 ELSIF p_hanh_dong='moderateReview' THEN
   IF NOT ad THEN RAISE EXCEPTION 'Không có quyền'; END IF;
   UPDATE public.danh_gia_san_pham SET trang_thai_hien_thi=(p_du_lieu->>'visible')::boolean WHERE ma_danh_gia=(p_du_lieu->>'id')::uuid;
   RETURN jsonb_build_object('ok',true);
 ELSIF p_hanh_dong='markNotification' THEN
   UPDATE public.thong_bao SET da_doc=true,ngay_doc=now() WHERE ma_thong_bao=(p_du_lieu->>'id')::uuid AND ma_tai_khoan=p_nguoi_dung;
   RETURN jsonb_build_object('ok',true);
 ELSIF p_hanh_dong='sendNotification' THEN
   IF NOT ad THEN RAISE EXCEPTION 'Không có quyền'; END IF;
   target:=nullif(p_du_lieu->>'userId','')::uuid;
   IF target IS NULL THEN
     INSERT INTO public.thong_bao(ma_thong_bao,ma_tai_khoan,ma_nguoi_gui,tieu_de,noi_dung,loai_thong_bao)
      SELECT md5(coalesce(p_du_lieu->>'requestId',gen_random_uuid()::text)||ma_tai_khoan::text)::uuid,ma_tai_khoan,p_nguoi_dung,left(p_du_lieu->>'title',255),p_du_lieu->>'body','HE_THONG'
      FROM public.tai_khoan WHERE trang_thai=true ON CONFLICT(ma_thong_bao) DO NOTHING;
     GET DIAGNOSTICS count_rows=ROW_COUNT;
   ELSE
     INSERT INTO public.thong_bao(ma_thong_bao,ma_tai_khoan,ma_nguoi_gui,tieu_de,noi_dung,loai_thong_bao)
      VALUES(md5(coalesce(p_du_lieu->>'requestId',gen_random_uuid()::text)||target::text)::uuid,target,p_nguoi_dung,left(p_du_lieu->>'title',255),p_du_lieu->>'body','HE_THONG') ON CONFLICT(ma_thong_bao) DO NOTHING;count_rows:=1;
   END IF;
   RETURN jsonb_build_object('count',count_rows);
 ELSIF p_hanh_dong='revenueReport' THEN
   IF NOT ad THEN RAISE EXCEPTION 'Không có quyền'; END IF;
   created:=to_timestamp((p_du_lieu->>'start')::numeric/1000);ended:=to_timestamp((p_du_lieu->>'end')::numeric/1000);
   SELECT count(*),coalesce(sum(CASE WHEN trang_thai_don='DA_GIAO' AND trang_thai_thanh_toan='DA_THANH_TOAN' THEN tong_tien ELSE 0 END),0),
     count(*) FILTER(WHERE trang_thai_don='DA_GIAO'),count(*) FILTER(WHERE trang_thai_thanh_toan='DA_THANH_TOAN'),
     count(*) FILTER(WHERE trang_thai_thanh_toan IN ('THAT_BAI','DA_HOAN_TIEN')),count(*) FILTER(WHERE trang_thai_thanh_toan IN ('CHUA_THANH_TOAN','CHO_THANH_TOAN'))
    INTO count_rows,amount,inventory,oldstock,quantity,lim FROM public.don_hang WHERE ngay_dat>=created AND ngay_dat<ended;
   SELECT coalesce(jsonb_object_agg(day::text,revenue),'{}'::jsonb) INTO outjson FROM (
      SELECT (ngay_dat AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS day,sum(tong_tien) AS revenue
      FROM public.don_hang WHERE ngay_dat>=created AND ngay_dat<ended AND trang_thai_don='DA_GIAO' AND trang_thai_thanh_toan='DA_THANH_TOAN' GROUP BY 1) t;
   RETURN jsonb_build_object('start',(p_du_lieu->>'start')::bigint,'end',(p_du_lieu->>'end')::bigint,'totalRevenue',amount,'orders',count_rows,'delivered',inventory,'successful',oldstock,'failed',quantity,'pending',lim,'days',outjson);
 ELSE
   RAISE EXCEPTION 'Chức năng chưa hỗ trợ: %',p_hanh_dong;
 END IF;
END;
$BODY$;
REVOKE EXECUTE ON FUNCTION public.xu_ly_cua_hang(uuid,text,jsonb) FROM PUBLIC,anon,authenticated;
GRANT EXECUTE ON FUNCTION public.xu_ly_cua_hang(uuid,text,jsonb) TO service_role;
