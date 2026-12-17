BEGIN;

DO $migration$
DECLARE
  function_definition text;
  old_stock_adjustment text := $old$
   -- Existing variant inventory is never overwritten by product edit. For new product stock goes to first variant only.
   FOREACH sz IN ARRAY sizes LOOP FOREACH col IN ARRAY colors LOOP
     INSERT INTO public.bien_the_san_pham(ma_san_pham,ma_hang_hoa,kich_co,mau_sac,so_luong_ton)
       VALUES(id,'SKU-'||replace(id::text,'-','')||'-'||md5(sz||':'||col),btrim(sz),btrim(col),
          CASE WHEN NOT EXISTS(SELECT 1 FROM public.bien_the_san_pham WHERE ma_san_pham=id) THEN inventory ELSE 0 END)
       ON CONFLICT(ma_san_pham,kich_co,mau_sac) DO NOTHING;
   END LOOP; END LOOP;
   img:=coalesce(p_du_lieu->>'imageUrl','');
   -- Admin screen supplies total stock; adjust the first existing variant atomically.
   SELECT coalesce(sum(so_luong_ton),0)::integer INTO oldstock FROM public.bien_the_san_pham WHERE ma_san_pham=id;
   delta:=inventory-oldstock;
   IF delta<>0 THEN
      SELECT ma_bien_the,so_luong_ton INTO variant,oldstock FROM public.bien_the_san_pham
        WHERE ma_san_pham=id ORDER BY ngay_tao,ma_bien_the LIMIT 1 FOR UPDATE;
      IF oldstock+delta<0 THEN RAISE EXCEPTION 'Không thể giảm tồn tổng: biến thể đầu tiên không đủ hàng; cần chỉnh kho theo size/màu'; END IF;
      UPDATE public.bien_the_san_pham SET so_luong_ton=so_luong_ton+delta WHERE ma_bien_the=variant;
      INSERT INTO public.lich_su_kho(ma_bien_the,loai_bien_dong,so_luong_thay_doi,so_luong_truoc,so_luong_sau,ly_do,ma_nguoi_thuc_hien)
       VALUES(variant,'DIEU_CHINH',delta,oldstock,oldstock+delta,'Admin điều chỉnh tổng tồn',p_nguoi_dung);
   END IF;
$old$;
  new_stock_adjustment text := $new$
   -- Create variants empty, then apply inventory changes to the chosen variant in this transaction.
   FOREACH sz IN ARRAY sizes LOOP FOREACH col IN ARRAY colors LOOP
     INSERT INTO public.bien_the_san_pham(ma_san_pham,ma_hang_hoa,kich_co,mau_sac,so_luong_ton)
       VALUES(id,'SKU-'||replace(id::text,'-','')||'-'||md5(sz||':'||col),btrim(sz),btrim(col),0)
       ON CONFLICT(ma_san_pham,kich_co,mau_sac) DO NOTHING;
   END LOOP; END LOOP;
   img:=coalesce(p_du_lieu->>'imageUrl','');
   SELECT coalesce(sum(so_luong_ton),0)::integer INTO oldstock
     FROM public.bien_the_san_pham WHERE ma_san_pham=id;
   IF p_du_lieu ? 'stockAddition' THEN
      delta:=(p_du_lieu->>'stockAddition')::integer;
      IF delta<=0 THEN RAISE EXCEPTION 'Số lượng nhập kho phải lớn hơn 0'; END IF;
   ELSE
      delta:=inventory-oldstock;
   END IF;
   IF delta<>0 THEN
      IF delta>0 AND coalesce(p_du_lieu->>'stockSize','')<>'' AND coalesce(p_du_lieu->>'stockColor','')<>'' THEN
        SELECT ma_bien_the,so_luong_ton INTO variant,oldstock
          FROM public.bien_the_san_pham
          WHERE ma_san_pham=id AND kich_co=btrim(p_du_lieu->>'stockSize')
            AND mau_sac=btrim(p_du_lieu->>'stockColor') FOR UPDATE;
        IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy biến thể size/màu để nhập kho'; END IF;
      ELSE
        SELECT ma_bien_the,so_luong_ton INTO variant,oldstock
          FROM public.bien_the_san_pham
          WHERE ma_san_pham=id ORDER BY ngay_tao,ma_bien_the LIMIT 1 FOR UPDATE;
      END IF;
      IF variant IS NULL THEN RAISE EXCEPTION 'Sản phẩm chưa có biến thể để cập nhật kho'; END IF;
      IF oldstock+delta<0 THEN RAISE EXCEPTION 'Không thể giảm tồn tổng: biến thể đầu tiên không đủ hàng; cần chỉnh kho theo size/màu'; END IF;
      UPDATE public.bien_the_san_pham SET so_luong_ton=so_luong_ton+delta
        WHERE ma_bien_the=variant;
      INSERT INTO public.lich_su_kho(ma_bien_the,loai_bien_dong,so_luong_thay_doi,
          so_luong_truoc,so_luong_sau,ly_do,ma_nguoi_thuc_hien)
       VALUES(variant,CASE WHEN delta>0 THEN 'NHAP' ELSE 'DIEU_CHINH' END,
          delta,oldstock,oldstock+delta,
          CASE WHEN delta>0 THEN 'Admin nhập kho' ELSE 'Admin điều chỉnh tổng tồn' END,
          p_nguoi_dung);
   END IF;
$new$;
BEGIN
  SELECT pg_get_functiondef('public.xu_ly_cua_hang(uuid,text,jsonb)'::regprocedure)
    INTO function_definition;
  IF function_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy RPC public.xu_ly_cua_hang(uuid,text,jsonb)';
  END IF;
  IF position(old_stock_adjustment IN function_definition) = 0 THEN
    RAISE EXCEPTION 'RPC saveProduct không khớp phiên bản dự kiến; dừng migration để tránh ghi đè thay đổi khác';
  END IF;
  function_definition := replace(function_definition, old_stock_adjustment, new_stock_adjustment);
  EXECUTE function_definition;
END;
$migration$;

UPDATE public.lich_su_kho
SET loai_bien_dong = 'NHAP'
WHERE loai_bien_dong = 'DIEU_CHINH'
  AND so_luong_thay_doi > 0
  AND ly_do = 'Admin điều chỉnh tổng tồn';

CREATE OR REPLACE FUNCTION public.bao_cao_bien_dong_kho(
  p_nguoi_dung uuid,
  p_bat_dau_ms bigint,
  p_ket_thuc_ms bigint
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $function$
DECLARE
  start_at timestamp with time zone;
  end_at timestamp with time zone;
  daily jsonb;
  has_inbound boolean;
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM public.tai_khoan
    WHERE ma_tai_khoan = p_nguoi_dung
      AND ma_vai_tro = 2
      AND trang_thai IS TRUE
  ) THEN
    RAISE EXCEPTION 'Không có quyền quản trị';
  END IF;
  IF p_bat_dau_ms IS NULL OR p_ket_thuc_ms IS NULL OR p_ket_thuc_ms <= p_bat_dau_ms THEN
    RAISE EXCEPTION 'Khoảng ngày báo cáo kho không hợp lệ';
  END IF;

  start_at := to_timestamp(p_bat_dau_ms::numeric / 1000);
  end_at := to_timestamp(p_ket_thuc_ms::numeric / 1000);

  SELECT coalesce(jsonb_object_agg(day::text,
      jsonb_build_object('NHAP', nhap, 'XUAT', xuat, 'HOAN', hoan)), '{}'::jsonb)
    INTO daily
    FROM (
      SELECT (ngay_tao AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS day,
        sum(CASE WHEN loai_bien_dong = 'NHAP' THEN abs(so_luong_thay_doi) ELSE 0 END)::bigint AS nhap,
        sum(CASE WHEN loai_bien_dong = 'XUAT' THEN abs(so_luong_thay_doi) ELSE 0 END)::bigint AS xuat,
        sum(CASE WHEN loai_bien_dong = 'HOAN' THEN abs(so_luong_thay_doi) ELSE 0 END)::bigint AS hoan
      FROM public.lich_su_kho
      WHERE ngay_tao >= start_at AND ngay_tao < end_at
        AND loai_bien_dong IN ('NHAP', 'XUAT', 'HOAN')
      GROUP BY 1
    ) movements;

  SELECT EXISTS (
    SELECT 1 FROM public.lich_su_kho
    WHERE ngay_tao >= start_at AND ngay_tao < end_at
      AND loai_bien_dong = 'NHAP'
  ) INTO has_inbound;

  RETURN jsonb_build_object('days', daily, 'hasInbound', has_inbound);
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.bao_cao_bien_dong_kho(uuid,bigint,bigint)
  FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.bao_cao_bien_dong_kho(uuid,bigint,bigint)
  TO service_role;

COMMIT;
