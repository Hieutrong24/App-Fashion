BEGIN;

ALTER TABLE public.don_hang
  ADD COLUMN IF NOT EXISTS so_tien_giam_ship numeric(15,0) NOT NULL DEFAULT 0;

DO $migration$
DECLARE
  function_definition text;
  patched_definition text;
  old_columns text := $old$ tam_tinh, phi_van_chuyen, so_tien_giam, tong_tien$old$;
  new_columns text := $new$ tam_tinh, phi_van_chuyen, so_tien_giam, so_tien_giam_ship, tong_tien$new$;
  old_values text := $old$v_payment, v_voucher_id, v_offer_id, v_subtotal, v_shipping, v_discount + v_shipping_discount, v_total$old$;
  new_values text := $new$v_payment, v_voucher_id, v_offer_id, v_subtotal, v_shipping, v_discount, v_shipping_discount, v_total$new$;
  old_retry text := $old$'discount', v_order.so_tien_giam,
      'total', v_order.tong_tien,$old$;
  new_retry text := $new$'discount', v_order.so_tien_giam,
      'shippingDiscount', v_order.so_tien_giam_ship,
      'total', v_order.tong_tien,$new$;
  view_definition text;
  patched_view_definition text;
BEGIN
  SELECT pg_get_functiondef(
    'public.dat_hang_voi_uu_dai_gio_hang(uuid,jsonb)'::regprocedure
  ) INTO function_definition;
  IF function_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy RPC dat_hang_voi_uu_dai_gio_hang(uuid,jsonb)';
  END IF;
  IF position(new_columns IN function_definition) = 0 THEN
    IF position(old_columns IN function_definition) = 0 THEN
      RAISE EXCEPTION 'Không nhận diện được danh sách cột lưu đơn hàng';
    END IF;
    function_definition := replace(function_definition, old_columns, new_columns);
  END IF;
  IF position(new_values IN function_definition) = 0 THEN
    IF position(old_values IN function_definition) = 0 THEN
      RAISE EXCEPTION 'Không nhận diện được cách lưu discount trong RPC đặt hàng';
    END IF;
    function_definition := replace(function_definition, old_values, new_values);
  END IF;
  IF position('v_order.so_tien_giam_ship' IN function_definition) = 0 THEN
    IF position(old_retry IN function_definition) = 0 THEN
      RAISE EXCEPTION 'Không nhận diện được nhánh retry của RPC đặt hàng';
    END IF;
    function_definition := replace(function_definition, old_retry, new_retry);
  END IF;
  EXECUTE function_definition;

  SELECT pg_get_viewdef('public.api_don_hang'::regclass, true)
    INTO view_definition;
  IF view_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy view public.api_don_hang';
  END IF;
  IF position('shippingDiscount' IN view_definition) = 0 THEN
    patched_view_definition := regexp_replace(
      view_definition,
      '(''discount''(::text)?[[:space:]]*,[[:space:]]*)([A-Za-z_][A-Za-z0-9_]*\.)?so_tien_giam',
      E'\\1\\3so_tien_giam, ''shippingDiscount'', \\3so_tien_giam_ship',
      'i'
    );
    IF patched_view_definition = view_definition THEN
      RAISE EXCEPTION 'Không tìm thấy discount trong api_don_hang để thêm shippingDiscount';
    END IF;
    EXECUTE 'CREATE OR REPLACE VIEW public.api_don_hang AS ' || patched_view_definition;
  END IF;
END;
$migration$;

CREATE OR REPLACE FUNCTION public.quan_ly_ma_giam_gia(
  p_nguoi_dung uuid,
  p_du_lieu jsonb DEFAULT '{}'::jsonb
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $function$
DECLARE
  v_code text := upper(btrim(coalesce(p_du_lieu->>'code', '')));
  v_operation text := coalesce(p_du_lieu->>'operation', '');
  v_start timestamptz;
  v_end timestamptz;
  v_value numeric;
  v_minimum numeric;
  v_limit integer;
  v_percent boolean;
  v_active boolean;
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM public.tai_khoan
    WHERE ma_tai_khoan = p_nguoi_dung AND ma_vai_tro = 2 AND trang_thai IS TRUE
  ) THEN
    RAISE EXCEPTION 'Không có quyền quản trị';
  END IF;
  IF v_operation NOT IN ('create', 'update') THEN
    RAISE EXCEPTION 'Thao tác voucher không hợp lệ';
  END IF;
  IF length(v_code) NOT BETWEEN 1 AND 50 THEN
    RAISE EXCEPTION 'Mã giảm giá không hợp lệ';
  END IF;
  IF length(btrim(coalesce(p_du_lieu->>'name', ''))) NOT BETWEEN 1 AND 200 THEN
    RAISE EXCEPTION 'Tên ưu đãi không hợp lệ';
  END IF;

  v_percent := coalesce((p_du_lieu->>'percent')::boolean, false);
  v_value := (p_du_lieu->>'value')::numeric;
  v_minimum := (p_du_lieu->>'minimum')::numeric;
  v_limit := (p_du_lieu->>'limit')::integer;
  v_start := to_timestamp((p_du_lieu->>'startAt')::numeric / 1000);
  v_end := to_timestamp((p_du_lieu->>'endAt')::numeric / 1000);
  v_active := coalesce((p_du_lieu->>'active')::boolean, true);
  IF v_value IS NULL OR v_value <= 0 OR (v_percent AND v_value > 1)
      OR v_minimum IS NULL OR v_minimum < 0
      OR v_limit IS NULL OR v_limit <= 0
      OR v_start IS NULL OR v_end IS NULL OR v_end <= v_start THEN
    RAISE EXCEPTION 'Thông tin voucher không hợp lệ';
  END IF;

  IF v_operation = 'create' THEN
    BEGIN
      INSERT INTO public.ma_giam_gia(
        ma_ap_dung, ten_chuong_trinh, loai_giam, gia_tri_giam,
        gia_tri_don_toi_thieu, so_lan_su_dung_toi_da, ngay_bat_dau,
        ngay_ket_thuc, trang_thai
      )
      VALUES(
        v_code, left(btrim(p_du_lieu->>'name'), 200),
        CASE WHEN v_percent THEN 'PHAN_TRAM' ELSE 'SO_TIEN' END,
        CASE WHEN v_percent THEN v_value * 100 ELSE v_value END,
        v_minimum, v_limit, v_start, v_end, v_active
      );
    EXCEPTION WHEN unique_violation THEN
      RAISE EXCEPTION 'Mã giảm giá đã tồn tại. Vui lòng chọn mã khác';
    END;
  ELSE
    UPDATE public.ma_giam_gia
    SET ten_chuong_trinh = left(btrim(p_du_lieu->>'name'), 200),
        loai_giam = CASE WHEN v_percent THEN 'PHAN_TRAM' ELSE 'SO_TIEN' END,
        gia_tri_giam = CASE WHEN v_percent THEN v_value * 100 ELSE v_value END,
        gia_tri_don_toi_thieu = v_minimum,
        so_lan_su_dung_toi_da = v_limit,
        ngay_bat_dau = v_start,
        ngay_ket_thuc = v_end,
        trang_thai = v_active
    WHERE ma_ap_dung = v_code;
    IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy mã giảm giá cần cập nhật'; END IF;
  END IF;
  RETURN jsonb_build_object('id', v_code);
END;
$function$;

CREATE OR REPLACE FUNCTION public.gia_ban_bien_the(
  p_san_pham uuid,
  p_kich_co text,
  p_mau_sac text
)
RETURNS jsonb
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = ''
AS $function$
DECLARE
  result jsonb;
BEGIN
  SELECT jsonb_build_object(
      'price', coalesce(v.gia_ban_rieng, p.gia_ban),
      'originalPrice', p.gia_niem_yet,
      'stock', v.so_luong_ton
    )
    INTO result
    FROM public.bien_the_san_pham AS v
    JOIN public.san_pham AS p ON p.ma_san_pham = v.ma_san_pham
    WHERE v.ma_san_pham = p_san_pham
      AND v.kich_co = p_kich_co
      AND v.mau_sac = p_mau_sac
      AND v.trang_thai IS TRUE
      AND p.trang_thai IS TRUE;
  IF result IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy biến thể đang bán';
  END IF;
  RETURN result;
END;
$function$;

CREATE OR REPLACE FUNCTION public.them_vao_gio_hang(
  p_nguoi_dung uuid,
  p_du_lieu jsonb DEFAULT '{}'::jsonb
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $function$
DECLARE
  v_revision bigint;
  v_cart uuid;
  v_product uuid := nullif(p_du_lieu->>'productId', '')::uuid;
  v_size text := btrim(coalesce(p_du_lieu->>'size', ''));
  v_color text := btrim(coalesce(p_du_lieu->>'color', ''));
  v_quantity integer := (p_du_lieu->>'quantity')::integer;
  v_variant public.bien_the_san_pham%ROWTYPE;
  v_current_quantity integer := 0;
  v_new_quantity integer;
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM public.tai_khoan
    WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
  ) THEN RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa'; END IF;
  IF v_product IS NULL OR v_size = '' OR v_color = ''
      OR v_quantity IS NULL OR v_quantity NOT BETWEEN 1 AND 99 THEN
    RAISE EXCEPTION 'Sản phẩm, size, màu hoặc số lượng không hợp lệ';
  END IF;

  SELECT ma_gio_hang, phien_ban INTO v_cart, v_revision
  FROM public.gio_hang WHERE ma_tai_khoan = p_nguoi_dung FOR UPDATE;
  IF NOT FOUND THEN
    INSERT INTO public.gio_hang(ma_tai_khoan)
    VALUES (p_nguoi_dung)
    RETURNING ma_gio_hang, phien_ban INTO v_cart, v_revision;
  END IF;
  IF (p_du_lieu ? 'revision')
      AND (p_du_lieu->>'revision')::bigint <> v_revision THEN
    RAISE EXCEPTION 'Giỏ hàng đã thay đổi trên thiết bị khác. Hãy tải lại.';
  END IF;

  SELECT variant.* INTO v_variant
  FROM public.bien_the_san_pham AS variant
  JOIN public.san_pham AS product ON product.ma_san_pham = variant.ma_san_pham
  WHERE variant.ma_san_pham = v_product
    AND variant.kich_co = v_size AND variant.mau_sac = v_color
    AND variant.trang_thai IS TRUE AND product.trang_thai IS TRUE
  FOR UPDATE OF variant;
  IF NOT FOUND THEN RAISE EXCEPTION 'Kích cỡ hoặc màu sắc sản phẩm không tồn tại'; END IF;

  SELECT coalesce(so_luong, 0) INTO v_current_quantity
  FROM public.chi_tiet_gio_hang
  WHERE ma_gio_hang = v_cart AND ma_bien_the = v_variant.ma_bien_the
  FOR UPDATE;
  IF NOT FOUND THEN v_current_quantity := 0; END IF;
  v_new_quantity := v_current_quantity + v_quantity;
  IF v_new_quantity > 99 THEN RAISE EXCEPTION 'Số lượng giỏ hàng không hợp lệ'; END IF;
  IF v_new_quantity > v_variant.so_luong_ton THEN
    RAISE EXCEPTION 'Không đủ tồn kho cho size/màu đã chọn. Trong kho còn % sản phẩm',
      v_variant.so_luong_ton;
  END IF;
  INSERT INTO public.chi_tiet_gio_hang(ma_gio_hang, ma_bien_the, so_luong)
  VALUES (v_cart, v_variant.ma_bien_the, v_new_quantity)
  ON CONFLICT (ma_gio_hang, ma_bien_the)
  DO UPDATE SET so_luong = excluded.so_luong;

  UPDATE public.gio_hang SET phien_ban = phien_ban + 1
  WHERE ma_gio_hang = v_cart RETURNING phien_ban INTO v_revision;
  RETURN jsonb_build_object('revision', v_revision, 'quantity', v_new_quantity);
END;
$function$;

DO $migration$
DECLARE
  function_definition text;
  patched_definition text;
BEGIN
  SELECT pg_get_functiondef(
    'public.xu_ly_cua_hang(uuid,text,jsonb)'::regprocedure
  ) INTO function_definition;
  IF function_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy RPC xu_ly_cua_hang(uuid,text,jsonb)';
  END IF;
  patched_definition := function_definition;
  patched_definition := regexp_replace(
    patched_definition,
    'ON CONFLICT[[:space:]]*\(ma_ap_dung\)[[:space:]]+DO UPDATE SET[^;]*;',
    ';',
    'i'
  );
  IF patched_definition ~* 'ON CONFLICT[[:space:]]*\(ma_ap_dung\)[[:space:]]+DO UPDATE SET' THEN
    RAISE EXCEPTION 'Không thể loại bỏ upsert ghi đè voucher khỏi saveVoucher';
  END IF;
  IF patched_definition <> function_definition THEN
    EXECUTE patched_definition;
  END IF;

  SELECT pg_get_functiondef(
    'public.dong_bo_gio_hang_va_yeu_thich(uuid,jsonb)'::regprocedure
  ) INTO function_definition;
  IF function_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy RPC dong_bo_gio_hang_va_yeu_thich(uuid,jsonb)';
  END IF;
  patched_definition := function_definition;
  IF position('v_stock integer' IN patched_definition) = 0 THEN
    patched_definition := replace(patched_definition, 'v_variant uuid;', 'v_variant uuid;' || E'\n  v_stock integer;');
  END IF;
  IF position('INTO v_variant, v_stock' IN patched_definition) = 0 THEN
    patched_definition := replace(
      patched_definition,
      'SELECT ma_bien_the INTO v_variant',
      'SELECT ma_bien_the, so_luong_ton INTO v_variant, v_stock'
    );
  END IF;
  IF position('v_stock < v_quantity' IN patched_definition) = 0 THEN
    patched_definition := replace(
      patched_definition,
      'IF v_variant IS NULL THEN RAISE EXCEPTION ''Kích cỡ hoặc màu sắc sản phẩm không tồn tại''; END IF;',
      'IF v_variant IS NULL THEN RAISE EXCEPTION ''Kích cỡ hoặc màu sắc sản phẩm không tồn tại''; END IF;' || E'\n    IF v_stock < v_quantity THEN RAISE EXCEPTION ''Không đủ tồn kho cho size/màu đã chọn. Trong kho còn % sản phẩm'', v_stock; END IF;'
    );
  END IF;
  IF position('INTO v_variant, v_stock' IN patched_definition) = 0
      OR position('v_stock < v_quantity' IN patched_definition) = 0 THEN
    RAISE EXCEPTION 'Không thể cập nhật kiểm tra tồn kho trong RPC đồng bộ giỏ';
  END IF;
  EXECUTE patched_definition;
END;
$migration$;

REVOKE EXECUTE ON FUNCTION public.quan_ly_ma_giam_gia(uuid,jsonb)
  FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION public.them_vao_gio_hang(uuid,jsonb)
  FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION public.gia_ban_bien_the(uuid,text,text)
  FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.quan_ly_ma_giam_gia(uuid,jsonb) TO service_role;
GRANT EXECUTE ON FUNCTION public.them_vao_gio_hang(uuid,jsonb) TO service_role;
GRANT EXECUTE ON FUNCTION public.gia_ban_bien_the(uuid,text,text) TO anon, authenticated;

NOTIFY pgrst, 'reload schema';
COMMIT;
