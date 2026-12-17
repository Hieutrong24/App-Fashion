BEGIN;

CREATE OR REPLACE FUNCTION public.quan_ly_dia_chi_giao_hang(
  p_nguoi_dung uuid,
  p_hanh_dong text,
  p_du_lieu jsonb DEFAULT '{}'::jsonb
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $function$
DECLARE
  v_id uuid;
  v_default_id uuid;
  v_address public.dia_chi_giao_hang%ROWTYPE;
BEGIN
  PERFORM 1
  FROM public.tai_khoan
  WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
  FOR UPDATE;
  IF NOT FOUND THEN RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa'; END IF;

  IF p_hanh_dong = 'saveAddress' THEN
    IF length(btrim(coalesce(p_du_lieu->>'name', ''))) < 2
       OR length(btrim(coalesce(p_du_lieu->>'phone', ''))) < 9
       OR length(btrim(coalesce(p_du_lieu->>'address', ''))) < 5
       OR (btrim(coalesce(p_du_lieu->>'phone', '')) !~ '^[+]?[0-9]{9,15}$') THEN
      RAISE EXCEPTION 'Thông tin địa chỉ không hợp lệ';
    END IF;
    v_id := nullif(p_du_lieu->>'id', '')::uuid;
    IF v_id IS NULL THEN
      INSERT INTO public.dia_chi_giao_hang(
        ma_tai_khoan, ten_nguoi_nhan, so_dien_thoai, dia_chi_chi_tiet, loai_dia_chi, mac_dinh
      )
      VALUES(
        p_nguoi_dung, left(btrim(p_du_lieu->>'name'), 150), left(btrim(p_du_lieu->>'phone'), 20),
        btrim(p_du_lieu->>'address'), left(coalesce(nullif(btrim(p_du_lieu->>'type'), ''), 'Nhà riêng'), 30), false
      )
      RETURNING ma_dia_chi INTO v_id;
    ELSE
      SELECT * INTO v_address
      FROM public.dia_chi_giao_hang
      WHERE ma_dia_chi = v_id AND ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
      FOR UPDATE;
      IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy địa chỉ đang hoạt động'; END IF;
      UPDATE public.dia_chi_giao_hang
      SET ten_nguoi_nhan = left(btrim(p_du_lieu->>'name'), 150),
          so_dien_thoai = left(btrim(p_du_lieu->>'phone'), 20),
          dia_chi_chi_tiet = btrim(p_du_lieu->>'address'),
          loai_dia_chi = left(coalesce(nullif(btrim(p_du_lieu->>'type'), ''), 'Nhà riêng'), 30)
      WHERE ma_dia_chi = v_id AND ma_tai_khoan = p_nguoi_dung;
    END IF;
    IF coalesce((p_du_lieu->>'default')::boolean, false) THEN
      v_default_id := v_id;
    END IF;
  ELSIF p_hanh_dong = 'setDefaultAddress' THEN
    v_id := nullif(p_du_lieu->>'id', '')::uuid;
    PERFORM 1
    FROM public.dia_chi_giao_hang
    WHERE ma_dia_chi = v_id AND ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
    FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy địa chỉ đang hoạt động'; END IF;
    v_default_id := v_id;
  ELSIF p_hanh_dong = 'deleteAddress' THEN
    v_id := nullif(p_du_lieu->>'id', '')::uuid;
    SELECT * INTO v_address
    FROM public.dia_chi_giao_hang
    WHERE ma_dia_chi = v_id AND ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
    FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy địa chỉ đang hoạt động'; END IF;
    IF EXISTS (SELECT 1 FROM public.don_hang WHERE ma_dia_chi = v_id) THEN
      UPDATE public.dia_chi_giao_hang SET trang_thai = false, mac_dinh = false
      WHERE ma_dia_chi = v_id AND ma_tai_khoan = p_nguoi_dung;
    ELSE
      DELETE FROM public.dia_chi_giao_hang
      WHERE ma_dia_chi = v_id AND ma_tai_khoan = p_nguoi_dung;
    END IF;
    IF v_address.mac_dinh THEN v_default_id := NULL; END IF;
  ELSE
    RAISE EXCEPTION 'Thao tác địa chỉ không hợp lệ';
  END IF;

  IF p_hanh_dong <> 'setDefaultAddress' AND v_default_id IS NULL THEN
    SELECT ma_dia_chi INTO v_default_id
    FROM public.dia_chi_giao_hang
    WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE AND mac_dinh IS TRUE
    ORDER BY ngay_tao DESC, ma_dia_chi DESC
    LIMIT 1;
    IF v_default_id IS NULL THEN
      SELECT ma_dia_chi INTO v_default_id
      FROM public.dia_chi_giao_hang
      WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
      ORDER BY ngay_tao DESC, ma_dia_chi DESC
      LIMIT 1;
    END IF;
  END IF;
  UPDATE public.dia_chi_giao_hang
  SET mac_dinh = (ma_dia_chi = v_default_id)
  WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE;

  RETURN jsonb_build_object(
    'id', v_id,
    'ok', true,
    'addresses', coalesce((
      SELECT jsonb_agg(jsonb_build_object(
        'id', ma_dia_chi,
        'name', ten_nguoi_nhan,
        'phone', so_dien_thoai,
        'address', dia_chi_chi_tiet,
        'type', loai_dia_chi,
        'default', mac_dinh
      ) ORDER BY mac_dinh DESC, ngay_tao DESC, ma_dia_chi DESC)
      FROM public.dia_chi_giao_hang
      WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
    ), '[]'::jsonb)
  );
END;
$function$;

CREATE OR REPLACE FUNCTION public.dong_bo_gio_hang_va_yeu_thich(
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
  v_item jsonb;
  v_product uuid;
  v_variant uuid;
  v_size text;
  v_color text;
  v_quantity integer;
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM public.tai_khoan
    WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
  ) THEN RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa'; END IF;

  SELECT phien_ban INTO v_revision
  FROM public.gio_hang
  WHERE ma_tai_khoan = p_nguoi_dung
  FOR UPDATE;
  IF NOT FOUND THEN
    INSERT INTO public.gio_hang(ma_tai_khoan)
    VALUES (p_nguoi_dung)
    RETURNING phien_ban INTO v_revision;
  END IF;
  IF (p_du_lieu ? 'revision') AND (p_du_lieu->>'revision')::bigint <> v_revision THEN
    RAISE EXCEPTION 'Giỏ hàng đã thay đổi trên thiết bị khác. Hãy tải lại.';
  END IF;

  DELETE FROM public.chi_tiet_gio_hang
  WHERE ma_gio_hang = (SELECT ma_gio_hang FROM public.gio_hang WHERE ma_tai_khoan = p_nguoi_dung);
  FOR v_item IN SELECT value FROM jsonb_array_elements(coalesce(p_du_lieu->'cart', '[]'::jsonb))
  LOOP
    v_product := (v_item->>'productId')::uuid;
    v_size := v_item->>'size';
    v_color := v_item->>'color';
    v_quantity := (v_item->>'quantity')::integer;
    IF v_quantity < 1 OR v_quantity > 99 THEN RAISE EXCEPTION 'Số lượng giỏ hàng không hợp lệ'; END IF;
    SELECT ma_bien_the INTO v_variant
    FROM public.bien_the_san_pham
    WHERE ma_san_pham = v_product AND kich_co = v_size AND mau_sac = v_color AND trang_thai IS TRUE;
    IF v_variant IS NULL THEN RAISE EXCEPTION 'Kích cỡ hoặc màu sắc sản phẩm không tồn tại'; END IF;
    INSERT INTO public.chi_tiet_gio_hang(ma_gio_hang, ma_bien_the, so_luong)
    VALUES (
      (SELECT ma_gio_hang FROM public.gio_hang WHERE ma_tai_khoan = p_nguoi_dung),
      v_variant, v_quantity
    )
    ON CONFLICT (ma_gio_hang, ma_bien_the) DO UPDATE SET so_luong = excluded.so_luong;
  END LOOP;

  DELETE FROM public.san_pham_yeu_thich WHERE ma_tai_khoan = p_nguoi_dung;
  FOR v_item IN SELECT value FROM jsonb_array_elements(coalesce(p_du_lieu->'favorites', '[]'::jsonb))
  LOOP
    INSERT INTO public.san_pham_yeu_thich(ma_tai_khoan, ma_san_pham)
    VALUES (p_nguoi_dung, (v_item->>'productId')::uuid)
    ON CONFLICT (ma_tai_khoan, ma_san_pham) DO NOTHING;
  END LOOP;

  UPDATE public.gio_hang
  SET phien_ban = phien_ban + 1
  WHERE ma_tai_khoan = p_nguoi_dung
  RETURNING phien_ban INTO v_revision;
  RETURN jsonb_build_object('revision', v_revision);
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
  v_saved_address public.dia_chi_giao_hang%ROWTYPE;
  v_address_id uuid;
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

  v_address_id := nullif(p_du_lieu->>'addressId', '')::uuid;
  IF v_address_id IS NULL THEN RAISE EXCEPTION 'Vui lòng chọn địa chỉ giao hàng đã lưu'; END IF;
  SELECT * INTO v_saved_address
  FROM public.dia_chi_giao_hang
  WHERE ma_dia_chi = v_address_id AND ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
  FOR UPDATE;
  IF NOT FOUND THEN RAISE EXCEPTION 'Địa chỉ giao hàng không còn hoạt động. Vui lòng chọn lại'; END IF;
  v_recipient := btrim(v_saved_address.ten_nguoi_nhan);
  v_phone := btrim(v_saved_address.so_dien_thoai);
  v_address := btrim(v_saved_address.dia_chi_chi_tiet);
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
    so_don_hang, ma_tai_khoan, ma_dia_chi, ten_nguoi_nhan, so_dien_thoai_nhan, dia_chi_nhan,
    phuong_thuc_van_chuyen, phuong_thuc_thanh_toan, ma_giam_gia, ma_uu_dai_gio_hang,
    tam_tinh, phi_van_chuyen, so_tien_giam, tong_tien
  )
  VALUES(
    'BT-' || left(v_request_id, 24), p_nguoi_dung, v_address_id, v_recipient, v_phone, v_address,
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
    UPDATE public.bien_the_san_pham SET so_luong_ton = so_luong_ton - v_quantity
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
    UPDATE public.bien_the_san_pham SET so_luong_ton = so_luong_ton - v_quantity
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
    UPDATE public.ma_giam_gia SET so_lan_da_su_dung = so_lan_da_su_dung + 1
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

  RETURN v_quote || jsonb_build_object('orderId', v_order_id, 'requiresConfirmation', false);
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.quan_ly_dia_chi_giao_hang(uuid, text, jsonb) FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION public.dong_bo_gio_hang_va_yeu_thich(uuid, jsonb) FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION public.dat_hang_voi_uu_dai_gio_hang(uuid, jsonb) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.quan_ly_dia_chi_giao_hang(uuid, text, jsonb) TO service_role;
GRANT EXECUTE ON FUNCTION public.dong_bo_gio_hang_va_yeu_thich(uuid, jsonb) TO service_role;
GRANT EXECUTE ON FUNCTION public.dat_hang_voi_uu_dai_gio_hang(uuid, jsonb) TO service_role;

COMMIT;
