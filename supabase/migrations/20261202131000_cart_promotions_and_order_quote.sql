BEGIN;

CREATE TABLE IF NOT EXISTS public.chuong_trinh_uu_dai_gio_hang (
  ma_uu_dai uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  ten_chuong_trinh text NOT NULL CHECK (length(btrim(ten_chuong_trinh)) BETWEEN 1 AND 200),
  loai_uu_dai text NOT NULL CHECK (loai_uu_dai IN ('COMBO', 'BUY_X_GET_Y', 'ORDER_DISCOUNT', 'FREE_SHIPPING')),
  cau_hinh jsonb NOT NULL CHECK (jsonb_typeof(cau_hinh) = 'object'),
  ngay_bat_dau timestamptz NOT NULL,
  ngay_ket_thuc timestamptz NOT NULL,
  trang_thai boolean NOT NULL DEFAULT false,
  ngay_tao timestamptz NOT NULL DEFAULT now(),
  CHECK (ngay_ket_thuc > ngay_bat_dau),
  CHECK (
    (loai_uu_dai = 'COMBO'
      AND jsonb_typeof(cau_hinh->'items') = 'array'
      AND jsonb_typeof(cau_hinh->'bundlePrice') = 'number')
    OR (loai_uu_dai = 'BUY_X_GET_Y'
      AND jsonb_typeof(cau_hinh->'buyItems') = 'array'
      AND jsonb_typeof(cau_hinh->'giftItems') = 'array')
    OR (loai_uu_dai = 'ORDER_DISCOUNT'
      AND jsonb_typeof(cau_hinh->'minimumSubtotal') = 'number'
      AND cau_hinh->>'type' IN ('AMOUNT', 'PERCENT')
      AND jsonb_typeof(cau_hinh->'value') = 'number')
    OR (loai_uu_dai = 'FREE_SHIPPING'
      AND jsonb_typeof(cau_hinh->'minimumSubtotal') = 'number')
  )
);

CREATE INDEX IF NOT EXISTS ix_chuong_trinh_uu_dai_gio_hang_active_dates
  ON public.chuong_trinh_uu_dai_gio_hang (ngay_bat_dau, ngay_ket_thuc)
  WHERE trang_thai IS TRUE;

ALTER TABLE public.chuong_trinh_uu_dai_gio_hang ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE public.chuong_trinh_uu_dai_gio_hang FROM PUBLIC, anon, authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.chuong_trinh_uu_dai_gio_hang TO service_role;

ALTER TABLE public.don_hang
  ADD COLUMN IF NOT EXISTS ma_uu_dai_gio_hang uuid
  REFERENCES public.chuong_trinh_uu_dai_gio_hang(ma_uu_dai);

ALTER TABLE public.chi_tiet_don_hang
  ADD COLUMN IF NOT EXISTS la_qua_tang boolean NOT NULL DEFAULT false;

ALTER TABLE public.chi_tiet_hoa_don
  ADD COLUMN IF NOT EXISTS la_qua_tang boolean NOT NULL DEFAULT false;

CREATE OR REPLACE FUNCTION public.tinh_bao_gia_don_hang(
  p_nguoi_dung uuid,
  p_du_lieu jsonb,
  p_khoa_bien_the boolean DEFAULT false
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $function$
DECLARE
  v_items jsonb := coalesce(p_du_lieu->'items', '[]'::jsonb);
  v_lines jsonb := '[]'::jsonb;
  v_gifts jsonb := '[]'::jsonb;
  v_offer jsonb := 'null'::jsonb;
  v_voucher_json jsonb := 'null'::jsonb;
  v_suggestion jsonb := 'null'::jsonb;
  v_suggestion_shortfall numeric := NULL;
  v_subtotal numeric(15,0) := 0;
  v_shipping numeric(15,0) := NULL;
  v_shipping_base numeric(15,0) := NULL;
  v_shipping_discount numeric(15,0) := 0;
  v_discount numeric(15,0) := 0;
  v_total numeric(15,0) := 0;
  v_shipping_known boolean := false;
  v_shipping_code text := nullif(p_du_lieu->>'shippingCode', '');
  v_obj jsonb;
  v_need record;
  v_campaign record;
  v_line jsonb;
  v_price_json jsonb;
  v_product uuid;
  v_variant uuid;
  v_size text;
  v_color text;
  v_quantity integer;
  v_stock integer;
  v_name text;
  v_price numeric(15,0);
  v_original_price numeric(15,0);
  v_combo_units integer;
  v_line_quantity integer;
  v_required_quantity integer;
  v_bundle_value numeric(15,0);
  v_bundle_price numeric(15,0);
  v_candidate_discount numeric(15,0);
  v_best_discount numeric(15,0) := 0;
  v_has_best_offer boolean := false;
  v_candidate_eligible boolean;
  v_candidate_gifts jsonb;
  v_gift_variant uuid;
  v_gift_stock integer;
  v_gift_quantity integer;
  v_selected_gift_quantity integer;
  v_gift_name text;
  v_gift_price numeric(15,0);
  v_gift_savings numeric(15,0);
  v_minimum numeric(15,0);
  v_value numeric(15,0);
  v_maximum numeric(15,0);
  v_code text := upper(btrim(coalesce(p_du_lieu->>'voucher', '')));
  v_voucher_error text := '';
  v_voucher public.ma_giam_gia%ROWTYPE;
  v_voucher_valid boolean := false;
  v_account public.tai_khoan%ROWTYPE;
BEGIN
  SELECT * INTO v_account
  FROM public.tai_khoan
  WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE;
  IF NOT FOUND THEN RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa'; END IF;

  IF jsonb_typeof(v_items) <> 'array' OR jsonb_array_length(v_items) < 1 OR jsonb_array_length(v_items) > 50 THEN
    RAISE EXCEPTION 'Danh sách sản phẩm thanh toán không hợp lệ';
  END IF;
  IF EXISTS (
    SELECT 1
    FROM jsonb_array_elements(v_items) AS item(value)
    GROUP BY value->>'productId', value->>'size', value->>'color'
    HAVING count(*) > 1
  ) THEN
    RAISE EXCEPTION 'Giỏ hàng có biến thể size/màu bị trùng';
  END IF;

  IF v_shipping_code IS NOT NULL THEN
    IF v_shipping_code NOT IN ('standard', 'express') THEN
      RAISE EXCEPTION 'Phương thức giao hàng không hợp lệ';
    END IF;
    v_shipping_known := true;
    v_shipping := CASE v_shipping_code WHEN 'express' THEN 30000 ELSE 15000 END;
    v_shipping_base := v_shipping;
  END IF;

  IF p_khoa_bien_the THEN
    PERFORM pg_advisory_xact_lock(1918982817, 1);
    PERFORM ma_uu_dai
    FROM public.chuong_trinh_uu_dai_gio_hang
    WHERE trang_thai IS TRUE AND now() BETWEEN ngay_bat_dau AND ngay_ket_thuc
    FOR SHARE;
  END IF;

  FOR v_obj IN
    SELECT value
    FROM jsonb_array_elements(v_items)
    ORDER BY value->>'productId', value->>'size', value->>'color'
  LOOP
    v_product := nullif(v_obj->>'productId', '')::uuid;
    v_size := btrim(coalesce(v_obj->>'size', ''));
    v_color := btrim(coalesce(v_obj->>'color', ''));
    v_quantity := (v_obj->>'quantity')::integer;
    IF v_product IS NULL OR v_size = '' OR v_color = '' OR v_quantity NOT BETWEEN 1 AND 99 THEN
      RAISE EXCEPTION 'Sản phẩm, size, màu hoặc số lượng không hợp lệ';
    END IF;

    IF p_khoa_bien_the THEN
      PERFORM ma_san_pham
      FROM public.san_pham
      WHERE ma_san_pham = v_product AND trang_thai IS TRUE
      FOR SHARE;
      SELECT v.ma_bien_the, v.so_luong_ton, p.ten_san_pham
        INTO v_variant, v_stock, v_name
      FROM public.bien_the_san_pham AS v
      JOIN public.san_pham AS p ON p.ma_san_pham = v.ma_san_pham
      WHERE v.ma_san_pham = v_product AND v.kich_co = v_size
        AND v.mau_sac = v_color AND v.trang_thai IS TRUE AND p.trang_thai IS TRUE
      FOR UPDATE OF v;
    ELSE
      SELECT v.ma_bien_the, v.so_luong_ton, p.ten_san_pham
        INTO v_variant, v_stock, v_name
      FROM public.bien_the_san_pham AS v
      JOIN public.san_pham AS p ON p.ma_san_pham = v.ma_san_pham
      WHERE v.ma_san_pham = v_product AND v.kich_co = v_size
        AND v.mau_sac = v_color AND v.trang_thai IS TRUE AND p.trang_thai IS TRUE;
    END IF;
    IF NOT FOUND OR v_variant IS NULL THEN
      RAISE EXCEPTION 'Không tìm thấy biến thể đang bán: % / %', v_size, v_color;
    END IF;
    IF p_khoa_bien_the AND v_stock < v_quantity THEN
      RAISE EXCEPTION 'Hết hàng hoặc thiếu hàng: % / %', v_size, v_color;
    END IF;

    v_price_json := public.gia_ban_bien_the(v_product, v_size, v_color);
    v_price := round(coalesce((v_price_json->>'price')::numeric, 0));
    v_original_price := round(coalesce((v_price_json->>'originalPrice')::numeric, v_price));
    IF v_price <= 0 THEN RAISE EXCEPTION 'Giá bán biến thể không hợp lệ'; END IF;
    v_subtotal := v_subtotal + v_price * v_quantity;
    v_lines := v_lines || jsonb_build_array(jsonb_build_object(
      'variantId', v_variant,
      'productId', v_product,
      'name', v_name,
      'size', v_size,
      'color', v_color,
      'quantity', v_quantity,
      'price', v_price,
      'originalPrice', v_original_price,
      'lineTotal', v_price * v_quantity,
      'stockAvailable', v_stock >= v_quantity
    ));
  END LOOP;

  FOR v_campaign IN
    SELECT *
    FROM public.chuong_trinh_uu_dai_gio_hang
    WHERE trang_thai IS TRUE AND now() >= ngay_bat_dau AND now() < ngay_ket_thuc
    ORDER BY ma_uu_dai
  LOOP
    v_candidate_eligible := true;
    v_candidate_discount := 0;
    v_candidate_gifts := '[]'::jsonb;
    v_combo_units := NULL;
    v_bundle_value := 0;

    IF v_campaign.loai_uu_dai = 'COMBO' THEN
      FOR v_need IN
        SELECT value->>'productId' AS product_id,
               value->>'size' AS size,
               value->>'color' AS color,
               sum((value->>'quantity')::integer)::integer AS quantity
        FROM jsonb_array_elements(v_campaign.cau_hinh->'items') AS required(value)
        GROUP BY value->>'productId', value->>'size', value->>'color'
      LOOP
        v_required_quantity := v_need.quantity;
        IF v_required_quantity < 1 THEN RAISE EXCEPTION 'Cấu hình combo không hợp lệ: %', v_campaign.ten_chuong_trinh; END IF;
        SELECT value INTO v_line
        FROM jsonb_array_elements(v_lines) AS line(value)
        WHERE value->>'productId' = v_need.product_id
          AND value->>'size' = v_need.size
          AND value->>'color' = v_need.color
        LIMIT 1;
        IF v_line IS NULL THEN
          v_candidate_eligible := false;
          EXIT;
        END IF;
        v_line_quantity := (v_line->>'quantity')::integer;
        v_combo_units := least(coalesce(v_combo_units, 2147483647),
          floor(v_line_quantity::numeric / v_required_quantity)::integer);
        v_bundle_value := v_bundle_value + (v_line->>'price')::numeric * v_required_quantity;
      END LOOP;
      IF v_candidate_eligible AND coalesce(v_combo_units, 0) > 0 THEN
        v_bundle_price := round((v_campaign.cau_hinh->>'bundlePrice')::numeric);
        IF v_bundle_price < 0 THEN RAISE EXCEPTION 'Giá combo không hợp lệ: %', v_campaign.ten_chuong_trinh; END IF;
        v_candidate_discount := greatest(0, (v_bundle_value - v_bundle_price) * v_combo_units);
        v_candidate_eligible := v_candidate_discount > 0;
      ELSE
        v_candidate_eligible := false;
      END IF;

    ELSIF v_campaign.loai_uu_dai = 'BUY_X_GET_Y' THEN
      FOR v_need IN
        SELECT value->>'productId' AS product_id,
               value->>'size' AS size,
               value->>'color' AS color,
               sum((value->>'quantity')::integer)::integer AS quantity
        FROM jsonb_array_elements(v_campaign.cau_hinh->'buyItems') AS required(value)
        GROUP BY value->>'productId', value->>'size', value->>'color'
      LOOP
        v_required_quantity := v_need.quantity;
        IF v_required_quantity < 1 THEN RAISE EXCEPTION 'Cấu hình mua/tặng không hợp lệ: %', v_campaign.ten_chuong_trinh; END IF;
        SELECT value INTO v_line
        FROM jsonb_array_elements(v_lines) AS line(value)
        WHERE value->>'productId' = v_need.product_id
          AND value->>'size' = v_need.size
          AND value->>'color' = v_need.color
        LIMIT 1;
        IF v_line IS NULL THEN
          v_candidate_eligible := false;
          EXIT;
        END IF;
        v_combo_units := least(coalesce(v_combo_units, 2147483647),
          floor(((v_line->>'quantity')::numeric) / v_required_quantity)::integer);
      END LOOP;

      IF v_candidate_eligible AND coalesce(v_combo_units, 0) > 0 THEN
        v_gift_savings := 0;
        FOR v_need IN
          SELECT value->>'productId' AS product_id,
                 value->>'size' AS size,
                 value->>'color' AS color,
                 sum((value->>'quantity')::integer)::integer AS quantity
          FROM jsonb_array_elements(v_campaign.cau_hinh->'giftItems') AS gift(value)
          GROUP BY value->>'productId', value->>'size', value->>'color'
        LOOP
          v_product := nullif(v_need.product_id, '')::uuid;
          v_size := coalesce(v_need.size, '');
          v_color := coalesce(v_need.color, '');
          v_gift_quantity := v_need.quantity * v_combo_units;
          IF v_gift_quantity < 1 THEN RAISE EXCEPTION 'Số quà tặng không hợp lệ: %', v_campaign.ten_chuong_trinh; END IF;

          IF p_khoa_bien_the THEN
            PERFORM ma_san_pham FROM public.san_pham
            WHERE ma_san_pham = v_product AND trang_thai IS TRUE
            FOR SHARE;
            SELECT v.ma_bien_the, v.so_luong_ton, p.ten_san_pham
              INTO v_gift_variant, v_gift_stock, v_gift_name
            FROM public.bien_the_san_pham AS v
            JOIN public.san_pham AS p ON p.ma_san_pham = v.ma_san_pham
            WHERE v.ma_san_pham = v_product AND v.kich_co = v_size
              AND v.mau_sac = v_color AND v.trang_thai IS TRUE AND p.trang_thai IS TRUE
            FOR UPDATE OF v;
          ELSE
            SELECT v.ma_bien_the, v.so_luong_ton, p.ten_san_pham
              INTO v_gift_variant, v_gift_stock, v_gift_name
            FROM public.bien_the_san_pham AS v
            JOIN public.san_pham AS p ON p.ma_san_pham = v.ma_san_pham
            WHERE v.ma_san_pham = v_product AND v.kich_co = v_size
              AND v.mau_sac = v_color AND v.trang_thai IS TRUE AND p.trang_thai IS TRUE;
          END IF;
          IF NOT FOUND OR v_gift_variant IS NULL THEN
            v_candidate_eligible := false;
            EXIT;
          END IF;
          SELECT coalesce(sum((value->>'quantity')::integer), 0)::integer
            INTO v_selected_gift_quantity
          FROM jsonb_array_elements(v_lines) AS selected(value)
          WHERE value->>'productId' = v_product::text
            AND value->>'size' = v_size AND value->>'color' = v_color;
          IF v_gift_stock < v_selected_gift_quantity + v_gift_quantity THEN
            v_candidate_eligible := false;
            EXIT;
          END IF;
          v_price_json := public.gia_ban_bien_the(v_product, v_size, v_color);
          v_gift_price := round(coalesce((v_price_json->>'price')::numeric, 0));
          v_gift_savings := v_gift_savings + v_gift_price * v_gift_quantity;
          v_candidate_gifts := v_candidate_gifts || jsonb_build_array(jsonb_build_object(
            'variantId', v_gift_variant,
            'productId', v_product,
            'name', v_gift_name,
            'size', v_size,
            'color', v_color,
            'quantity', v_gift_quantity,
            'price', v_gift_price
          ));
        END LOOP;
        v_candidate_discount := v_gift_savings;
        v_candidate_eligible := v_candidate_eligible AND jsonb_array_length(v_candidate_gifts) > 0;
      ELSE
        v_candidate_eligible := false;
      END IF;

    ELSIF v_campaign.loai_uu_dai = 'ORDER_DISCOUNT' THEN
      v_minimum := (v_campaign.cau_hinh->>'minimumSubtotal')::numeric;
      v_value := (v_campaign.cau_hinh->>'value')::numeric;
      v_maximum := nullif(v_campaign.cau_hinh->>'maximumDiscount', '')::numeric;
      IF v_minimum < 0 OR v_value <= 0 THEN RAISE EXCEPTION 'Cấu hình giảm theo đơn không hợp lệ: %', v_campaign.ten_chuong_trinh; END IF;
      IF v_subtotal >= v_minimum THEN
        v_candidate_discount := CASE v_campaign.cau_hinh->>'type'
          WHEN 'PERCENT' THEN round(v_subtotal * v_value / 100)
          ELSE round(v_value)
        END;
        IF v_maximum IS NOT NULL THEN v_candidate_discount := least(v_candidate_discount, v_maximum); END IF;
        v_candidate_discount := least(greatest(v_candidate_discount, 0), v_subtotal);
        v_candidate_eligible := v_candidate_discount > 0;
      ELSE
        v_candidate_eligible := false;
        v_value := CASE v_campaign.cau_hinh->>'type'
          WHEN 'PERCENT' THEN round(v_minimum * v_value / 100)
          ELSE round(v_value)
        END;
        IF v_maximum IS NOT NULL THEN v_value := least(v_value, v_maximum); END IF;
        v_value := least(greatest(v_value, 0), v_minimum);
        IF v_value > 0 AND (v_suggestion = 'null'::jsonb OR v_minimum - v_subtotal < v_suggestion_shortfall) THEN
          v_suggestion_shortfall := v_minimum - v_subtotal;
          v_suggestion := jsonb_build_object(
            'name', v_campaign.ten_chuong_trinh,
            'amountNeeded', v_suggestion_shortfall,
            'discount', v_value
          );
        END IF;
      END IF;

    ELSIF v_campaign.loai_uu_dai = 'FREE_SHIPPING' THEN
      v_minimum := (v_campaign.cau_hinh->>'minimumSubtotal')::numeric;
      IF v_minimum < 0 THEN RAISE EXCEPTION 'Ngưỡng miễn phí vận chuyển không hợp lệ: %', v_campaign.ten_chuong_trinh; END IF;
      v_candidate_eligible := v_shipping_known AND v_subtotal >= v_minimum;
      IF v_candidate_eligible THEN v_candidate_discount := v_shipping; END IF;
    END IF;

    IF v_candidate_eligible AND (
      NOT v_has_best_offer OR v_candidate_discount > v_best_discount
      OR (v_candidate_discount = v_best_discount AND v_campaign.ma_uu_dai::text < (v_offer->>'id'))
    ) THEN
      v_has_best_offer := true;
      v_best_discount := v_candidate_discount;
      v_offer := jsonb_build_object(
        'id', v_campaign.ma_uu_dai,
        'name', v_campaign.ten_chuong_trinh,
        'type', v_campaign.loai_uu_dai,
        'discount', v_candidate_discount
      );
      v_gifts := v_candidate_gifts;
    END IF;
  END LOOP;

  IF v_code <> '' THEN
    IF p_khoa_bien_the THEN
      SELECT * INTO v_voucher FROM public.ma_giam_gia
      WHERE ma_ap_dung = v_code FOR UPDATE;
    ELSE
      SELECT * INTO v_voucher FROM public.ma_giam_gia
      WHERE ma_ap_dung = v_code;
    END IF;
    IF NOT FOUND THEN
      v_voucher_error := 'Mã giảm giá không tồn tại.';
    ELSIF NOT v_voucher.trang_thai OR now() < v_voucher.ngay_bat_dau OR now() >= v_voucher.ngay_ket_thuc THEN
      v_voucher_error := 'Mã giảm giá đã hết hạn hoặc không còn áp dụng.';
    ELSIF v_subtotal < v_voucher.gia_tri_don_toi_thieu THEN
      v_voucher_error := 'Đơn hàng chưa đạt mức tối thiểu của mã giảm giá.';
    ELSIF v_voucher.so_lan_su_dung_toi_da IS NOT NULL
      AND v_voucher.so_lan_da_su_dung >= v_voucher.so_lan_su_dung_toi_da THEN
      v_voucher_error := 'Mã giảm giá đã hết lượt sử dụng.';
    ELSIF v_voucher.so_lan_moi_khach IS NOT NULL
      AND (SELECT count(*) FROM public.su_dung_ma_giam_gia
        WHERE ma_giam_gia = v_voucher.ma_giam_gia
          AND ma_tai_khoan = p_nguoi_dung AND trang_thai = 'DA_DUNG') >= v_voucher.so_lan_moi_khach THEN
      v_voucher_error := 'Bạn đã dùng hết lượt áp dụng mã giảm giá này.';
    ELSE
      v_voucher_valid := true;
    END IF;
  END IF;

  IF v_voucher_valid THEN
    v_shipping := v_shipping_base;
    v_discount := least(v_subtotal, CASE
      WHEN v_voucher.loai_giam = 'PHAN_TRAM' THEN round(v_subtotal * v_voucher.gia_tri_giam / 100)
      ELSE round(v_voucher.gia_tri_giam)
    END);
    IF v_voucher.so_tien_giam_toi_da IS NOT NULL THEN
      v_discount := least(v_discount, v_voucher.so_tien_giam_toi_da);
    END IF;
    v_offer := jsonb_build_object(
      'id', v_voucher.ma_giam_gia,
      'name', v_voucher.ten_chuong_trinh,
      'type', 'VOUCHER',
      'discount', v_discount
    );
    v_voucher_json := jsonb_build_object(
      'id', v_voucher.ma_giam_gia,
      'code', v_voucher.ma_ap_dung,
      'name', v_voucher.ten_chuong_trinh,
      'discount', v_discount
    );
    v_gifts := '[]'::jsonb;
  ELSE
    IF v_has_best_offer AND v_offer->>'type' = 'FREE_SHIPPING' THEN
      v_shipping := 0;
      v_shipping_discount := coalesce(v_shipping_base, 0);
      v_discount := 0;
    ELSE
      v_shipping := v_shipping_base;
      v_discount := v_best_discount;
    END IF;
    IF v_has_best_offer THEN v_suggestion := 'null'::jsonb; END IF;
  END IF;

  v_total := greatest(0, v_subtotal + coalesce(v_shipping, 0) - v_discount);
  RETURN jsonb_build_object(
    'subtotal', v_subtotal,
    'shipping', v_shipping,
    'shippingKnown', v_shipping_known,
    'shippingDiscount', v_shipping_discount,
    'discount', v_discount,
    'total', v_total,
    'offer', v_offer,
    'voucher', v_voucher_json,
    'voucherError', v_voucher_error,
    'lines', v_lines,
    'gifts', v_gifts,
    'suggestion', v_suggestion
  );
END;
$function$;

CREATE OR REPLACE FUNCTION public.xem_truoc_uu_dai_gio_hang(
  p_nguoi_dung uuid,
  p_du_lieu jsonb DEFAULT '{}'::jsonb
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $function$
BEGIN
  RETURN public.tinh_bao_gia_don_hang(p_nguoi_dung, p_du_lieu, false);
END;
$function$;

CREATE OR REPLACE FUNCTION public.dat_hang_voi_uu_dai_gio_hang(
  p_nguoi_dung uuid,
  p_du_lieu jsonb DEFAULT '{}'::jsonb
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $function$
DECLARE
  v_request_id text := coalesce(nullif(p_du_lieu->>'requestId', ''), gen_random_uuid()::text);
  v_expected_total numeric(15,0);
  v_quote jsonb;
  v_items jsonb;
  v_gifts jsonb;
  v_item jsonb;
  v_user public.tai_khoan%ROWTYPE;
  v_order public.don_hang%ROWTYPE;
  v_variant public.bien_the_san_pham%ROWTYPE;
  v_product public.san_pham%ROWTYPE;
  v_order_id uuid;
  v_invoice_id uuid;
  v_voucher_code text;
  v_voucher_id uuid;
  v_offer_id uuid;
  v_subtotal numeric(15,0);
  v_shipping numeric(15,0);
  v_discount numeric(15,0);
  v_shipping_discount numeric(15,0);
  v_total numeric(15,0);
  v_amount numeric(15,0);
  v_quantity integer;
  v_recipient text;
  v_phone text;
  v_address text;
  v_payment text := p_du_lieu->>'paymentMethod';
  v_shipping_code text := p_du_lieu->>'shippingCode';
BEGIN
  SELECT * INTO v_user FROM public.tai_khoan
  WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE;
  IF NOT FOUND THEN RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa'; END IF;
  IF v_payment NOT IN ('COD', 'VNPAY') THEN RAISE EXCEPTION 'Phương thức thanh toán không hợp lệ'; END IF;
  IF v_shipping_code NOT IN ('standard', 'express') THEN RAISE EXCEPTION 'Phương thức giao hàng không hợp lệ'; END IF;
  IF v_request_id !~ '^[a-zA-Z0-9-]{8,80}$' THEN RAISE EXCEPTION 'Mã yêu cầu không hợp lệ'; END IF;

  SELECT * INTO v_order
  FROM public.don_hang
  WHERE so_don_hang = 'BT-' || left(v_request_id, 24)
    AND ma_tai_khoan = p_nguoi_dung;
  IF FOUND THEN
    RETURN jsonb_build_object(
      'orderId', v_order.ma_don_hang,
      'subtotal', v_order.tam_tinh,
      'shipping', v_order.phi_van_chuyen,
      'discount', v_order.so_tien_giam,
      'total', v_order.tong_tien,
      'shippingKnown', true,
      'requiresConfirmation', false
    );
  END IF;

  v_recipient := btrim(coalesce(p_du_lieu->>'recipient', ''));
  v_phone := btrim(coalesce(p_du_lieu->>'phone', ''));
  v_address := btrim(coalesce(p_du_lieu->>'address', ''));
  IF length(v_recipient) < 2 OR length(v_phone) < 9 OR length(v_address) < 5 THEN
    RAISE EXCEPTION 'Thiếu thông tin giao hàng';
  END IF;

  v_quote := public.tinh_bao_gia_don_hang(p_nguoi_dung, p_du_lieu, true);
  v_expected_total := nullif(p_du_lieu->>'expectedTotal', '')::numeric;
  v_total := (v_quote->>'total')::numeric;
  IF v_expected_total IS NULL OR v_expected_total <> v_total THEN
    RETURN v_quote || jsonb_build_object(
      'requiresConfirmation', true,
      'previousTotal', v_expected_total
    );
  END IF;

  v_items := v_quote->'lines';
  v_gifts := v_quote->'gifts';
  v_subtotal := (v_quote->>'subtotal')::numeric;
  v_shipping := (v_quote->>'shipping')::numeric;
  v_discount := (v_quote->>'discount')::numeric;
  v_shipping_discount := coalesce((v_quote->>'shippingDiscount')::numeric, 0);
  v_voucher_code := nullif(v_quote->'voucher'->>'code', '');
  v_voucher_id := nullif(v_quote->'voucher'->>'id', '')::uuid;
  IF v_quote->'offer'->>'type' <> 'VOUCHER' THEN
    v_offer_id := nullif(v_quote->'offer'->>'id', '')::uuid;
  END IF;

  INSERT INTO public.don_hang(
    so_don_hang, ma_tai_khoan, ten_nguoi_nhan, so_dien_thoai_nhan, dia_chi_nhan,
    phuong_thuc_van_chuyen, phuong_thuc_thanh_toan, ma_giam_gia, ma_uu_dai_gio_hang,
    tam_tinh, phi_van_chuyen, so_tien_giam, tong_tien
  )
  VALUES(
    'BT-' || left(v_request_id, 24), p_nguoi_dung, v_recipient, v_phone, v_address,
    CASE v_shipping_code WHEN 'express' THEN 'NHANH' ELSE 'TIEU_CHUAN' END,
    v_payment, v_voucher_id, v_offer_id, v_subtotal, v_shipping, v_discount + v_shipping_discount, v_total
  )
  RETURNING ma_don_hang INTO v_order_id;

  FOR v_item IN SELECT value FROM jsonb_array_elements(v_items)
  LOOP
    v_quantity := (v_item->>'quantity')::integer;
    SELECT * INTO v_variant FROM public.bien_the_san_pham
    WHERE ma_bien_the = (v_item->>'variantId')::uuid FOR UPDATE;
    IF NOT FOUND OR v_variant.so_luong_ton < v_quantity THEN
      RAISE EXCEPTION 'Hết hàng hoặc thiếu hàng: % / %', v_item->>'size', v_item->>'color';
    END IF;
    SELECT * INTO v_product FROM public.san_pham
    WHERE ma_san_pham = (v_item->>'productId')::uuid AND trang_thai IS TRUE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Sản phẩm ngừng bán'; END IF;

    v_amount := (v_item->>'price')::numeric;
    INSERT INTO public.chi_tiet_don_hang(
      ma_don_hang, ma_san_pham, ma_bien_the, ten_san_pham, kich_co, mau_sac,
      don_gia, so_luong, thanh_tien, la_qua_tang
    )
    VALUES(
      v_order_id, v_product.ma_san_pham, v_variant.ma_bien_the, v_product.ten_san_pham,
      v_variant.kich_co, v_variant.mau_sac, v_amount, v_quantity, v_amount * v_quantity, false
    );

    UPDATE public.bien_the_san_pham
    SET so_luong_ton = so_luong_ton - v_quantity
    WHERE ma_bien_the = v_variant.ma_bien_the;
    INSERT INTO public.lich_su_kho(
      ma_bien_the, ma_don_hang, loai_bien_dong, so_luong_thay_doi,
      so_luong_truoc, so_luong_sau, ly_do, ma_nguoi_thuc_hien
    )
    VALUES(
      v_variant.ma_bien_the, v_order_id, 'XUAT', -v_quantity,
      v_variant.so_luong_ton, v_variant.so_luong_ton - v_quantity,
      'Đặt hàng ' || v_payment, p_nguoi_dung
    );
  END LOOP;

  FOR v_item IN SELECT value FROM jsonb_array_elements(v_gifts)
  LOOP
    v_quantity := (v_item->>'quantity')::integer;
    SELECT * INTO v_variant FROM public.bien_the_san_pham
    WHERE ma_bien_the = (v_item->>'variantId')::uuid FOR UPDATE;
    IF NOT FOUND OR v_variant.so_luong_ton < v_quantity THEN
      RAISE EXCEPTION 'Quà tặng vừa hết hàng; vui lòng xem lại tổng tiền';
    END IF;
    SELECT * INTO v_product FROM public.san_pham
    WHERE ma_san_pham = (v_item->>'productId')::uuid AND trang_thai IS TRUE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Sản phẩm quà tặng ngừng bán'; END IF;

    INSERT INTO public.chi_tiet_don_hang(
      ma_don_hang, ma_san_pham, ma_bien_the, ten_san_pham, kich_co, mau_sac,
      don_gia, so_luong, thanh_tien, la_qua_tang
    )
    VALUES(
      v_order_id, v_product.ma_san_pham, v_variant.ma_bien_the, v_product.ten_san_pham,
      v_variant.kich_co, v_variant.mau_sac, 0, v_quantity, 0, true
    );
    UPDATE public.bien_the_san_pham
    SET so_luong_ton = so_luong_ton - v_quantity
    WHERE ma_bien_the = v_variant.ma_bien_the;
    INSERT INTO public.lich_su_kho(
      ma_bien_the, ma_don_hang, loai_bien_dong, so_luong_thay_doi,
      so_luong_truoc, so_luong_sau, ly_do, ma_nguoi_thuc_hien
    )
    VALUES(
      v_variant.ma_bien_the, v_order_id, 'XUAT', -v_quantity,
      v_variant.so_luong_ton, v_variant.so_luong_ton - v_quantity,
      'Quà tặng ưu đãi', p_nguoi_dung
    );
  END LOOP;

  IF v_voucher_code IS NOT NULL THEN
    UPDATE public.ma_giam_gia
    SET so_lan_da_su_dung = so_lan_da_su_dung + 1
    WHERE ma_ap_dung = v_voucher_code;
    INSERT INTO public.su_dung_ma_giam_gia(
      ma_giam_gia, ma_tai_khoan, ma_don_hang, so_tien_da_giam, trang_thai
    )
    SELECT ma_giam_gia, p_nguoi_dung, v_order_id, v_discount, 'DA_DUNG'
    FROM public.ma_giam_gia WHERE ma_ap_dung = v_voucher_code;
  END IF;

  INSERT INTO public.thanh_toan(ma_don_hang, phuong_thuc, so_tien)
  VALUES(v_order_id, v_payment, v_total);
  INSERT INTO public.lich_su_trang_thai_don_hang(
    ma_don_hang, ma_nguoi_thuc_hien, trang_thai_moi
  )
  VALUES(v_order_id, p_nguoi_dung, 'CHO_XAC_NHAN');
  INSERT INTO public.hoa_don(
    so_hoa_don, ma_don_hang, ten_nguoi_mua, so_dien_thoai, dia_chi,
    tam_tinh, phi_van_chuyen, so_tien_giam, tong_tien, trang_thai
  )
  VALUES(
    'HD-' || replace(v_order_id::text, '-', ''), v_order_id, v_recipient, v_phone, v_address,
    v_subtotal, v_shipping, v_discount, v_total, 'TAM_TINH'
  )
  RETURNING ma_hoa_don INTO v_invoice_id;
  INSERT INTO public.chi_tiet_hoa_don(
    ma_hoa_don, ma_chi_tiet_don, ten_san_pham, kich_co, mau_sac,
    so_luong, don_gia, thanh_tien, la_qua_tang
  )
  SELECT v_invoice_id, ct.ma_chi_tiet_don, ct.ten_san_pham, ct.kich_co, ct.mau_sac,
         ct.so_luong, ct.don_gia, ct.thanh_tien, ct.la_qua_tang
  FROM public.chi_tiet_don_hang AS ct
  WHERE ct.ma_don_hang = v_order_id;

  INSERT INTO public.thong_bao(ma_tai_khoan, tieu_de, noi_dung, loai_thong_bao, ma_don_hang)
  VALUES(p_nguoi_dung, 'Đã nhận đơn hàng', 'Đơn hàng đã được ghi nhận', 'DON_HANG', v_order_id);

  RETURN v_quote || jsonb_build_object(
    'orderId', v_order_id,
    'requiresConfirmation', false
  );
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.tinh_bao_gia_don_hang(uuid, jsonb, boolean)
  FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION public.xem_truoc_uu_dai_gio_hang(uuid, jsonb)
  FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION public.dat_hang_voi_uu_dai_gio_hang(uuid, jsonb)
  FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.tinh_bao_gia_don_hang(uuid, jsonb, boolean) TO service_role;
GRANT EXECUTE ON FUNCTION public.xem_truoc_uu_dai_gio_hang(uuid, jsonb) TO service_role;
GRANT EXECUTE ON FUNCTION public.dat_hang_voi_uu_dai_gio_hang(uuid, jsonb) TO service_role;

COMMIT;
