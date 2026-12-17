BEGIN;

CREATE OR REPLACE FUNCTION public.xem_bao_gia_va_ton_kho(p_nguoi_dung uuid, p_du_lieu jsonb)
RETURNS jsonb LANGUAGE plpgsql SET search_path = '' AS $function$
DECLARE
  v_issues jsonb;
BEGIN
  IF NOT EXISTS (SELECT 1 FROM public.tai_khoan WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE) THEN
    RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa';
  END IF;
  IF jsonb_typeof(p_du_lieu->'items') IS DISTINCT FROM 'array' THEN
    RAISE EXCEPTION 'Danh sách sản phẩm thanh toán không hợp lệ';
  END IF;

  SELECT jsonb_agg(jsonb_build_object(
    'productId', item->>'productId', 'name', coalesce(p.ten_san_pham, 'Sản phẩm'),
    'size', item->>'size', 'color', item->>'color', 'quantity', item->'quantity',
    'available', coalesce(v.so_luong_ton, 0)
  ) ORDER BY ordinal) INTO v_issues
  FROM jsonb_array_elements(p_du_lieu->'items') WITH ORDINALITY AS requested(item, ordinal)
  LEFT JOIN public.san_pham AS p ON p.ma_san_pham = (item->>'productId')::uuid
  LEFT JOIN public.bien_the_san_pham AS v ON v.ma_san_pham = p.ma_san_pham
    AND v.kich_co = btrim(item->>'size') AND v.mau_sac = btrim(item->>'color')
    AND v.trang_thai IS TRUE AND p.trang_thai IS TRUE
  WHERE (item->>'quantity')::integer > coalesce(v.so_luong_ton, 0);

  IF v_issues IS NOT NULL THEN RETURN jsonb_build_object('stockIssues', v_issues); END IF;
  RETURN public.xem_truoc_uu_dai_gio_hang(p_nguoi_dung, p_du_lieu);
END;
$function$;

CREATE OR REPLACE FUNCTION public.cap_nhat_so_luong_gio(p_nguoi_dung uuid, p_du_lieu jsonb)
RETURNS jsonb LANGUAGE plpgsql SET search_path = '' AS $function$
DECLARE
  v_cart public.gio_hang%ROWTYPE;
  v_line public.chi_tiet_gio_hang%ROWTYPE;
  v_quantity integer := (p_du_lieu->>'quantity')::integer;
  v_stock integer;
BEGIN
  IF NOT EXISTS (SELECT 1 FROM public.tai_khoan WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE) THEN
    RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa';
  END IF;
  IF v_quantity IS NULL OR v_quantity NOT BETWEEN 0 AND 99 THEN
    RAISE EXCEPTION 'Số lượng giỏ hàng không hợp lệ';
  END IF;

  SELECT * INTO v_cart FROM public.gio_hang WHERE ma_tai_khoan = p_nguoi_dung FOR UPDATE;
  IF NOT FOUND OR v_cart.phien_ban IS DISTINCT FROM (p_du_lieu->>'revision')::bigint THEN
    RAISE EXCEPTION USING ERRCODE = 'P4090', MESSAGE = 'Giỏ hàng đã thay đổi trên thiết bị khác. Hãy tải lại giỏ hàng.';
  END IF;
  SELECT c.* INTO v_line
  FROM public.chi_tiet_gio_hang AS c
  JOIN public.bien_the_san_pham AS v USING (ma_bien_the)
  WHERE c.ma_gio_hang = v_cart.ma_gio_hang
    AND v.ma_san_pham = (p_du_lieu->>'productId')::uuid
    AND v.kich_co = btrim(p_du_lieu->>'size') AND v.mau_sac = btrim(p_du_lieu->>'color');
  IF NOT FOUND THEN
    RAISE EXCEPTION USING ERRCODE = 'P4090', MESSAGE = 'Giỏ hàng đã thay đổi trên thiết bị khác. Hãy tải lại giỏ hàng.';
  END IF;
  IF v_quantity > v_line.so_luong THEN
    SELECT v.so_luong_ton INTO v_stock
    FROM public.bien_the_san_pham AS v JOIN public.san_pham AS p USING (ma_san_pham)
    WHERE v.ma_bien_the = v_line.ma_bien_the AND v.trang_thai IS TRUE AND p.trang_thai IS TRUE
    FOR UPDATE OF v;
    IF v_quantity > coalesce(v_stock, 0) THEN
      RAISE EXCEPTION 'Không đủ tồn kho cho size/màu đã chọn. Trong kho còn % sản phẩm', coalesce(v_stock, 0);
    END IF;
  END IF;
  IF v_quantity = v_line.so_luong THEN
    RETURN jsonb_build_object('revision', v_cart.phien_ban);
  ELSIF v_quantity = 0 THEN
    DELETE FROM public.chi_tiet_gio_hang WHERE ma_chi_tiet_gio_hang = v_line.ma_chi_tiet_gio_hang;
  ELSE
    UPDATE public.chi_tiet_gio_hang SET so_luong = v_quantity WHERE ma_chi_tiet_gio_hang = v_line.ma_chi_tiet_gio_hang;
  END IF;
  UPDATE public.gio_hang SET phien_ban = phien_ban + 1
  WHERE ma_gio_hang = v_cart.ma_gio_hang RETURNING phien_ban INTO v_cart.phien_ban;
  RETURN jsonb_build_object('revision', v_cart.phien_ban);
END;
$function$;

CREATE OR REPLACE FUNCTION public.cap_nhat_yeu_thich(p_nguoi_dung uuid, p_san_pham uuid, p_yeu_thich boolean)
RETURNS void LANGUAGE plpgsql SET search_path = '' AS $function$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM public.tai_khoan WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE) THEN
    RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa';
  END IF;
  IF p_yeu_thich IS TRUE THEN
    IF NOT EXISTS (SELECT 1 FROM public.san_pham WHERE ma_san_pham = p_san_pham AND trang_thai IS TRUE) THEN
      RAISE EXCEPTION 'Sản phẩm không còn bán';
    END IF;
    INSERT INTO public.san_pham_yeu_thich(ma_tai_khoan, ma_san_pham) VALUES (p_nguoi_dung, p_san_pham)
    ON CONFLICT (ma_tai_khoan, ma_san_pham) DO NOTHING;
  ELSE
    DELETE FROM public.san_pham_yeu_thich WHERE ma_tai_khoan = p_nguoi_dung AND ma_san_pham = p_san_pham;
  END IF;
END;
$function$;

-- Keep snapshot sync working for older Android builds. Compare each requested
-- quantity with its stored value before mutating the cart.
CREATE OR REPLACE FUNCTION public.dong_bo_gio_hang_va_yeu_thich(
  p_nguoi_dung uuid, p_du_lieu jsonb DEFAULT '{}'::jsonb
)
RETURNS jsonb LANGUAGE plpgsql SECURITY DEFINER SET search_path = '' AS $function$
DECLARE
  v_cart public.gio_hang%ROWTYPE;
  v_item jsonb;
  v_variant uuid;
  v_quantity integer;
  v_previous integer;
  v_available integer;
  v_variants uuid[] := '{}';
BEGIN
  IF NOT EXISTS (SELECT 1 FROM public.tai_khoan WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE) THEN
    RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa';
  END IF;
  INSERT INTO public.gio_hang(ma_tai_khoan) VALUES (p_nguoi_dung) ON CONFLICT (ma_tai_khoan) DO NOTHING;
  SELECT * INTO STRICT v_cart FROM public.gio_hang WHERE ma_tai_khoan = p_nguoi_dung FOR UPDATE;
  IF (p_du_lieu ? 'revision') AND v_cart.phien_ban IS DISTINCT FROM (p_du_lieu->>'revision')::bigint THEN
    RAISE EXCEPTION 'Giỏ hàng đã thay đổi trên thiết bị khác. Hãy tải lại.';
  END IF;

  FOR v_item IN SELECT value FROM jsonb_array_elements(coalesce(p_du_lieu->'cart', '[]'::jsonb)) LOOP
    v_quantity := (v_item->>'quantity')::integer;
    IF v_quantity IS NULL OR v_quantity NOT BETWEEN 1 AND 99 THEN RAISE EXCEPTION 'Số lượng giỏ hàng không hợp lệ'; END IF;
    SELECT v.ma_bien_the, coalesce(c.so_luong, 0),
      CASE WHEN v.trang_thai IS TRUE AND p.trang_thai IS TRUE THEN v.so_luong_ton ELSE 0 END
    INTO v_variant, v_previous, v_available
    FROM public.bien_the_san_pham v JOIN public.san_pham p USING (ma_san_pham)
    LEFT JOIN public.chi_tiet_gio_hang c ON c.ma_bien_the = v.ma_bien_the AND c.ma_gio_hang = v_cart.ma_gio_hang
    WHERE v.ma_san_pham = (v_item->>'productId')::uuid
      AND v.kich_co = btrim(v_item->>'size') AND v.mau_sac = btrim(v_item->>'color')
    FOR UPDATE OF v;
    IF NOT FOUND THEN RAISE EXCEPTION 'Kích cỡ hoặc màu sắc sản phẩm không tồn tại'; END IF;
    IF v_variant = ANY(v_variants) THEN RAISE EXCEPTION 'Giỏ hàng có biến thể bị trùng'; END IF;
    IF v_quantity > v_previous AND v_quantity > v_available THEN
      RAISE EXCEPTION 'Không đủ tồn kho cho size/màu đã chọn. Trong kho còn % sản phẩm', v_available;
    END IF;
    v_variants := array_append(v_variants, v_variant);
    IF v_quantity <> v_previous THEN
      INSERT INTO public.chi_tiet_gio_hang(ma_gio_hang, ma_bien_the, so_luong)
      VALUES (v_cart.ma_gio_hang, v_variant, v_quantity)
      ON CONFLICT (ma_gio_hang, ma_bien_the) DO UPDATE SET so_luong = excluded.so_luong;
    END IF;
  END LOOP;
  DELETE FROM public.chi_tiet_gio_hang
  WHERE ma_gio_hang = v_cart.ma_gio_hang AND ma_bien_the <> ALL(v_variants);

  DELETE FROM public.san_pham_yeu_thich WHERE ma_tai_khoan = p_nguoi_dung;
  INSERT INTO public.san_pham_yeu_thich(ma_tai_khoan, ma_san_pham)
  SELECT p_nguoi_dung, (item->>'productId')::uuid
  FROM jsonb_array_elements(coalesce(p_du_lieu->'favorites', '[]'::jsonb)) AS favorites(item)
  ON CONFLICT (ma_tai_khoan, ma_san_pham) DO NOTHING;

  UPDATE public.gio_hang SET phien_ban = phien_ban + 1
  WHERE ma_gio_hang = v_cart.ma_gio_hang RETURNING phien_ban INTO v_cart.phien_ban;
  RETURN jsonb_build_object('revision', v_cart.phien_ban);
END;
$function$;

CREATE OR REPLACE FUNCTION public.tao_yeu_cau_vnpay_co_han(
  p_nguoi_dung uuid, p_don_hang uuid, p_ma_yeu_cau text
)
RETURNS jsonb LANGUAGE plpgsql SET search_path = '' AS $function$
DECLARE
  v_expires timestamptz;
  v_attempt jsonb;
BEGIN
  SELECT ngay_dat + interval '30 minutes' INTO v_expires
  FROM public.don_hang WHERE ma_don_hang = p_don_hang AND ma_tai_khoan = p_nguoi_dung
    AND phuong_thuc_thanh_toan = 'VNPAY' FOR UPDATE;
  IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy đơn hàng VNPay'; END IF;
  IF v_expires <= clock_timestamp() THEN RAISE EXCEPTION 'Đơn hàng đã hết thời hạn thanh toán VNPay'; END IF;
  v_attempt := public.tao_yeu_cau_vnpay(p_nguoi_dung, p_don_hang, p_ma_yeu_cau);
  RETURN v_attempt || jsonb_build_object('orderExpiresAt', v_expires);
END;
$function$;

CREATE INDEX IF NOT EXISTS don_hang_vnpay_cho_thanh_toan_idx ON public.don_hang (ngay_dat)
WHERE phuong_thuc_thanh_toan = 'VNPAY' AND trang_thai_don = 'CHO_XAC_NHAN'
  AND trang_thai_thanh_toan IN ('CHUA_THANH_TOAN', 'CHO_THANH_TOAN', 'THAT_BAI');

CREATE OR REPLACE FUNCTION rieng_tu.huy_don_vnpay_qua_han(p_don_hang uuid)
RETURNS boolean LANGUAGE plpgsql SET search_path = '' AS $function$
DECLARE
  v_order public.don_hang%ROWTYPE;
  v_item record;
  v_stock integer;
BEGIN
  -- IPN and manual cancellation use the same order lock.
  SELECT * INTO v_order FROM public.don_hang WHERE ma_don_hang = p_don_hang
    AND phuong_thuc_thanh_toan = 'VNPAY' AND trang_thai_don = 'CHO_XAC_NHAN'
    AND trang_thai_thanh_toan IN ('CHUA_THANH_TOAN', 'CHO_THANH_TOAN', 'THAT_BAI')
    AND ngay_dat <= now() - interval '30 minutes' FOR UPDATE SKIP LOCKED;
  IF NOT FOUND OR EXISTS (SELECT 1 FROM public.thanh_toan WHERE ma_don_hang = p_don_hang AND trang_thai = 'THANH_CONG') THEN
    RETURN false;
  END IF;

  UPDATE public.don_hang SET trang_thai_don = 'DA_HUY', trang_thai_thanh_toan = 'THAT_BAI', ngay_huy = now()
  WHERE ma_don_hang = p_don_hang;
  UPDATE public.thanh_toan SET trang_thai = 'THAT_BAI'
  WHERE ma_don_hang = p_don_hang AND trang_thai = 'CHO_THANH_TOAN';
  UPDATE public.giao_dich_thanh_toan g SET trang_thai = 'THAT_BAI'
  FROM public.thanh_toan t WHERE t.ma_thanh_toan = g.ma_thanh_toan AND t.ma_don_hang = p_don_hang
    AND g.trang_thai = 'CHO_THANH_TOAN';

  FOR v_item IN SELECT ma_bien_the, sum(so_luong)::integer AS quantity FROM public.chi_tiet_don_hang
    WHERE ma_don_hang = p_don_hang GROUP BY ma_bien_the ORDER BY ma_bien_the LOOP
    UPDATE public.bien_the_san_pham SET so_luong_ton = so_luong_ton + v_item.quantity
    WHERE ma_bien_the = v_item.ma_bien_the RETURNING so_luong_ton INTO STRICT v_stock;
    INSERT INTO public.lich_su_kho(ma_bien_the, ma_don_hang, loai_bien_dong, so_luong_thay_doi,
      so_luong_truoc, so_luong_sau, ly_do)
    VALUES (v_item.ma_bien_the, p_don_hang, 'HOAN', v_item.quantity, v_stock-v_item.quantity, v_stock, 'Đơn VNPay hết hạn');
  END LOOP;
  UPDATE public.su_dung_ma_giam_gia SET trang_thai = 'DA_HOAN', ngay_hoan_luot = now()
  WHERE ma_don_hang = p_don_hang AND trang_thai = 'DA_DUNG';
  IF FOUND THEN
    UPDATE public.ma_giam_gia SET so_lan_da_su_dung = greatest(0, so_lan_da_su_dung - 1)
    WHERE ma_giam_gia = v_order.ma_giam_gia;
  END IF;
  INSERT INTO public.lich_su_trang_thai_don_hang(ma_don_hang, trang_thai_cu, trang_thai_moi)
  VALUES (p_don_hang, 'CHO_XAC_NHAN', 'DA_HUY');
  INSERT INTO public.thong_bao(ma_tai_khoan, tieu_de, noi_dung, loai_thong_bao, ma_don_hang)
  VALUES (v_order.ma_tai_khoan, 'Đơn VNPay đã hết hạn', 'Đơn được tự động hủy vì hết thời hạn thanh toán.', 'DON_HANG', p_don_hang);
  RETURN true;
END;
$function$;

CREATE OR REPLACE FUNCTION rieng_tu.huy_cac_don_vnpay_qua_han()
RETURNS integer LANGUAGE plpgsql SET search_path = '' AS $function$
DECLARE
  v_id uuid;
  v_count integer := 0;
BEGIN
  FOR v_id IN SELECT ma_don_hang FROM public.don_hang
    WHERE phuong_thuc_thanh_toan = 'VNPAY' AND trang_thai_don = 'CHO_XAC_NHAN'
      AND trang_thai_thanh_toan IN ('CHUA_THANH_TOAN', 'CHO_THANH_TOAN', 'THAT_BAI')
      AND ngay_dat <= now() - interval '30 minutes'
    ORDER BY ngay_dat, ma_don_hang LIMIT 50 LOOP
    BEGIN
      IF rieng_tu.huy_don_vnpay_qua_han(v_id) THEN v_count := v_count + 1; END IF;
    EXCEPTION WHEN OTHERS THEN
      RAISE WARNING 'Không thể hủy đơn VNPay quá hạn %: %', v_id, SQLERRM;
    END;
  END LOOP;
  RETURN v_count;
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.xem_bao_gia_va_ton_kho(uuid,jsonb),
  public.cap_nhat_so_luong_gio(uuid,jsonb), public.cap_nhat_yeu_thich(uuid,uuid,boolean),
  public.tao_yeu_cau_vnpay_co_han(uuid,uuid,text),
  public.dong_bo_gio_hang_va_yeu_thich(uuid,jsonb) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.xem_bao_gia_va_ton_kho(uuid,jsonb),
  public.cap_nhat_so_luong_gio(uuid,jsonb), public.cap_nhat_yeu_thich(uuid,uuid,boolean),
  public.tao_yeu_cau_vnpay_co_han(uuid,uuid,text),
  public.dong_bo_gio_hang_va_yeu_thich(uuid,jsonb) TO service_role;
REVOKE EXECUTE ON FUNCTION rieng_tu.huy_don_vnpay_qua_han(uuid),
  rieng_tu.huy_cac_don_vnpay_qua_han() FROM PUBLIC, anon, authenticated;

CREATE EXTENSION IF NOT EXISTS pg_cron;
SELECT cron.schedule('banthoitrang-expire-unpaid-vnpay', '* * * * *',
  'SELECT rieng_tu.huy_cac_don_vnpay_qua_han()');

NOTIFY pgrst, 'reload schema';
COMMIT;
