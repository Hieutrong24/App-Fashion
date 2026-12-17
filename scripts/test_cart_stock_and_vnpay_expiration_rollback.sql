BEGIN;

DO $test$
DECLARE
  v_uid uuid := gen_random_uuid();
  v_category uuid := gen_random_uuid();
  v_product uuid := gen_random_uuid();
  v_address uuid;
  v_order uuid;
  v_revision bigint;
  v_ref text := gen_random_uuid()::text;
  v_code text := 'TEST-' || upper(substr(gen_random_uuid()::text, 1, 8));
  v_small jsonb;
  v_medium jsonb;
  v_payload jsonb;
  v_quote jsonb;
  v_result jsonb;
BEGIN
  INSERT INTO auth.users(id, email, raw_user_meta_data)
  VALUES (v_uid, v_uid::text || '@stock-test.invalid', '{"ho_ten":"Kiểm thử"}');
  UPDATE public.tai_khoan SET ma_vai_tro = 2 WHERE ma_tai_khoan = v_uid;
  PERFORM public.xu_ly_cua_hang(v_uid, 'ensureProfile', '{}');
  PERFORM public.xu_ly_cua_hang(v_uid, 'saveCategory',
    jsonb_build_object('id', v_category, 'name', 'Kiểm thử ' || v_category, 'active', true));
  PERFORM public.xu_ly_cua_hang(v_uid, 'saveProduct', jsonb_build_object(
    'id', v_product, 'categoryId', v_category, 'name', 'Sản phẩm kiểm thử', 'price', 100000,
    'regularPrice', 100000, 'sizes', 'S,M', 'colors', 'Đen', 'active', true
  ));
  UPDATE public.bien_the_san_pham SET so_luong_ton = 3 WHERE ma_san_pham = v_product;

  v_small := jsonb_build_object('productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 2);
  v_medium := v_small || '{"size":"M"}';
  PERFORM public.them_vao_gio_hang(v_uid, v_small);
  PERFORM public.them_vao_gio_hang(v_uid, v_medium);
  UPDATE public.bien_the_san_pham SET so_luong_ton = 0 WHERE ma_san_pham = v_product;
  SELECT phien_ban INTO STRICT v_revision FROM public.gio_hang WHERE ma_tai_khoan = v_uid;

  v_quote := public.xem_bao_gia_va_ton_kho(v_uid, jsonb_build_object('items', jsonb_build_array(v_small, v_medium)));
  IF jsonb_array_length(v_quote->'stockIssues') IS DISTINCT FROM 2
     OR (v_quote->'stockIssues'->0->>'available')::int IS DISTINCT FROM 0
     OR v_quote ? 'total' THEN
    RAISE EXCEPTION 'Báo giá không chỉ rõ hai dòng thiếu tồn: %', v_quote;
  END IF;
  PERFORM public.cap_nhat_yeu_thich(v_uid, v_product, true);
  IF NOT EXISTS (SELECT 1 FROM public.san_pham_yeu_thich WHERE ma_tai_khoan = v_uid AND ma_san_pham = v_product) THEN
    RAISE EXCEPTION 'Giỏ thiếu tồn đã chặn lưu yêu thích';
  END IF;
  v_result := public.cap_nhat_so_luong_gio(v_uid, v_small || jsonb_build_object('quantity', 1, 'revision', v_revision));
  v_revision := (v_result->>'revision')::bigint;
  BEGIN
    PERFORM public.cap_nhat_so_luong_gio(v_uid, v_small || jsonb_build_object('revision', v_revision-1));
    RAISE EXCEPTION 'Đã chấp nhận phiên bản giỏ cũ';
  EXCEPTION WHEN SQLSTATE 'P4090' THEN NULL;
  END;
  BEGIN
    PERFORM public.cap_nhat_so_luong_gio(v_uid, v_small || jsonb_build_object('revision', v_revision));
    RAISE EXCEPTION 'Đã tăng số lượng vượt tồn';
  EXCEPTION WHEN raise_exception THEN
    IF SQLERRM NOT LIKE '%Không đủ tồn kho%' THEN RAISE; END IF;
  END;
  v_result := public.cap_nhat_so_luong_gio(v_uid, v_medium || jsonb_build_object('quantity', 0, 'revision', v_revision));
  v_revision := (v_result->>'revision')::bigint;
  IF (SELECT array_agg(v.kich_co || ':' || c.so_luong)
      FROM public.chi_tiet_gio_hang c JOIN public.gio_hang h USING (ma_gio_hang)
      JOIN public.bien_the_san_pham v USING (ma_bien_the) WHERE h.ma_tai_khoan = v_uid)
      IS DISTINCT FROM ARRAY['S:1'] THEN
    RAISE EXCEPTION 'Giảm hoặc xóa dòng thiếu tồn thất bại';
  END IF;
  v_result := public.dong_bo_gio_hang_va_yeu_thich(v_uid, jsonb_build_object(
    'cart', jsonb_build_array(v_small || '{"quantity":1}'), 'revision', v_revision,
    'favorites', jsonb_build_array(jsonb_build_object('productId', v_product))
  ));
  v_revision := (v_result->>'revision')::bigint;

  UPDATE public.bien_the_san_pham SET so_luong_ton = 3 WHERE ma_san_pham = v_product AND kich_co = 'S';
  v_address := (public.quan_ly_dia_chi_giao_hang(v_uid, 'saveAddress',
    '{"name":"Khách kiểm thử","phone":"0901234567","address":"12 Đường Kiểm Thử"}')->>'id')::uuid;
  PERFORM public.quan_ly_ma_giam_gia(v_uid, jsonb_build_object(
    'operation', 'create', 'code', v_code, 'name', 'Giảm giá kiểm thử', 'percent', false, 'value', 1000,
    'minimum', 0, 'limit', 2, 'startAt', extract(epoch FROM now() - interval '1 hour') * 1000,
    'endAt', extract(epoch FROM now() + interval '1 hour') * 1000
  ));
  v_payload := jsonb_build_object('requestId', gen_random_uuid(), 'paymentMethod', 'VNPAY',
    'shippingCode', 'standard', 'addressId', v_address, 'cartRevision', v_revision,
    'voucher', v_code, 'items', jsonb_build_array(v_small || '{"quantity":1}'));
  v_quote := public.xem_bao_gia_va_ton_kho(v_uid, v_payload);
  v_result := public.dat_hang_va_cap_nhat_gio(v_uid, v_payload || jsonb_build_object('expectedTotal', v_quote->'total'));
  v_order := (v_result->>'orderId')::uuid;
  IF v_order IS NULL THEN RAISE EXCEPTION 'Không tạo được đơn VNPay kiểm thử: %', v_result; END IF;
  v_result := public.tao_yeu_cau_vnpay_co_han(v_uid, v_order, v_ref);
  IF (v_result->>'orderExpiresAt')::timestamptz IS NULL OR rieng_tu.huy_don_vnpay_qua_han(v_order) THEN
    RAISE EXCEPTION 'Đơn VNPay mới tạo thiếu thời hạn hoặc bị hủy sớm';
  END IF;
  UPDATE public.don_hang SET ngay_dat = now() - interval '31 minutes' WHERE ma_don_hang = v_order;
  BEGIN
    PERFORM public.tao_yeu_cau_vnpay_co_han(v_uid, v_order, gen_random_uuid()::text);
    RAISE EXCEPTION 'Đã cho thanh toán đơn quá hạn';
  EXCEPTION WHEN raise_exception THEN
    IF SQLERRM NOT LIKE '%hết thời hạn%' THEN RAISE; END IF;
  END;
  IF NOT rieng_tu.huy_don_vnpay_qua_han(v_order) OR rieng_tu.huy_don_vnpay_qua_han(v_order) THEN
    RAISE EXCEPTION 'Hủy đơn quá hạn không thực hiện đúng một lần';
  END IF;
  IF (SELECT so_luong_ton FROM public.bien_the_san_pham WHERE ma_san_pham = v_product AND kich_co = 'S') IS DISTINCT FROM 3
     OR (SELECT so_lan_da_su_dung FROM public.ma_giam_gia WHERE ma_ap_dung = v_code) IS DISTINCT FROM 0
     OR NOT EXISTS (SELECT 1 FROM public.don_hang WHERE ma_don_hang = v_order AND trang_thai_don = 'DA_HUY') THEN
    RAISE EXCEPTION 'Hủy đơn quá hạn chưa hoàn tồn kho hoặc lượt voucher';
  END IF;
  v_result := public.xac_nhan_vnpay(v_ref, (v_quote->>'total')::numeric * 100,
    true, gen_random_uuid()::text, '00');
  IF v_result->>'RspCode' IS DISTINCT FROM '00' OR NOT EXISTS (
    SELECT 1 FROM rieng_tu.doi_soat_vnpay WHERE ma_don_hang = v_order AND ly_do = 'DA_HUY'
  ) THEN RAISE EXCEPTION 'Giao dịch đến sau khi hết hạn không được ghi vào đối soát: %', v_result; END IF;
END;
$test$;

ROLLBACK;
