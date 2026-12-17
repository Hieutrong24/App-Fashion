-- Requires the relational baseline and checkout, address, and cart-promotion migrations.
-- Creates synthetic rows inside one transaction and rolls all changes back.
BEGIN;
DO $test$
DECLARE
  v_user uuid := gen_random_uuid();
  v_category uuid := gen_random_uuid();
  v_product uuid := gen_random_uuid();
  v_gift_product uuid := gen_random_uuid();
  v_order_offer uuid := gen_random_uuid();
  v_shipping_offer uuid := gen_random_uuid();
  v_gift_offer uuid := gen_random_uuid();
  v_quote jsonb;
  v_order jsonb;
  v_address jsonb;
  v_address_id uuid;
  v_request_id text := gen_random_uuid()::text;
  v_total numeric;
  v_gift_stock integer;
  v_order_count integer;
BEGIN
  INSERT INTO auth.users(id, email, raw_user_meta_data)
  VALUES (v_user, v_user::text || '@cart-promotion-test.invalid', '{"ho_ten":"Kiểm thử ưu đãi"}');
  UPDATE public.tai_khoan SET ma_vai_tro = 2 WHERE ma_tai_khoan = v_user;

  PERFORM public.xu_ly_cua_hang(v_user, 'saveCategory',
    jsonb_build_object('id', v_category, 'name', 'Danh mục kiểm thử', 'active', true));
  PERFORM public.xu_ly_cua_hang(v_user, 'saveProduct',
    jsonb_build_object('id', v_product, 'name', 'Sản phẩm kiểm thử', 'categoryId', v_category,
      'price', 100000, 'listPrice', 100000, 'regularPrice', 100000,
      'stock', 20, 'sizes', 'S', 'colors', 'Đen', 'active', true));
  PERFORM public.xu_ly_cua_hang(v_user, 'saveProduct',
    jsonb_build_object('id', v_gift_product, 'name', 'Quà kiểm thử', 'categoryId', v_category,
      'price', 50000, 'listPrice', 50000, 'regularPrice', 50000,
      'stock', 1, 'sizes', 'S', 'colors', 'Đỏ', 'active', true));

  INSERT INTO public.chuong_trinh_uu_dai_gio_hang(
    ma_uu_dai, ten_chuong_trinh, loai_uu_dai, cau_hinh, ngay_bat_dau, ngay_ket_thuc, trang_thai
  )
  VALUES (
    v_order_offer, 'Giảm theo ngưỡng kiểm thử', 'ORDER_DISCOUNT',
    '{"minimumSubtotal":150000,"type":"AMOUNT","value":50000}',
    now() - interval '1 day', now() + interval '1 day', true
  );

  v_quote := public.xem_truoc_uu_dai_gio_hang(v_user,
    jsonb_build_object('items', jsonb_build_array(jsonb_build_object(
      'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
    ))));
  IF (v_quote->>'subtotal')::numeric <> 100000
    OR (v_quote->>'discount')::numeric <> 0
    OR (v_quote->'suggestion'->>'amountNeeded')::numeric <> 50000
    OR jsonb_array_length(v_quote->'lines') <> 1 THEN
    RAISE EXCEPTION 'Ngưỡng chưa đạt hoặc chỉ báo giá sản phẩm được chọn không đúng: %', v_quote;
  END IF;

  v_quote := public.tinh_bao_gia_don_hang(v_user,
    jsonb_build_object(
      'items', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 2
      )),
      'voucher', 'MA_KHONG_TON_TAI'
    ), false);
  IF (v_quote->>'discount')::numeric <> 50000
    OR v_quote->>'voucherError' = ''
    OR v_quote->'offer'->>'type' <> 'ORDER_DISCOUNT' THEN
    RAISE EXCEPTION 'Voucher không hợp lệ không giữ ưu đãi tự động: %', v_quote;
  END IF;

  PERFORM public.xu_ly_cua_hang(v_user, 'saveVoucher',
    jsonb_build_object(
      'code', 'CARTTEST10',
      'name', 'Voucher 10 phần trăm kiểm thử',
      'percent', true,
      'value', 0.1,
      'minimum', 0,
      'limit', 5,
      'startAt', (extract(epoch FROM now() - interval '1 day') * 1000)::bigint,
      'endAt', (extract(epoch FROM now() + interval '1 day') * 1000)::bigint,
      'active', true
    ));
  v_quote := public.tinh_bao_gia_don_hang(v_user,
    jsonb_build_object(
      'items', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 2
      )),
      'voucher', 'CARTTEST10'
    ), false);
  IF (v_quote->'offer'->>'type') <> 'VOUCHER'
    OR (v_quote->'voucher'->>'code') <> 'CARTTEST10'
    OR (v_quote->>'discount')::numeric <> 20000 THEN
    RAISE EXCEPTION 'Voucher hợp lệ không thay thế ưu đãi tự động đúng: %', v_quote;
  END IF;

  UPDATE public.tai_khoan SET ma_vai_tro = 1 WHERE ma_tai_khoan = v_user;
  v_address := public.quan_ly_dia_chi_giao_hang(v_user, 'saveAddress',
    jsonb_build_object(
      'name', 'Khách kiểm thử',
      'phone', '0901234567',
      'address', 'Địa chỉ kiểm thử',
      'type', 'Nhà riêng',
      'default', true
    ));
  v_address_id := (v_address->>'id')::uuid;

  UPDATE public.chuong_trinh_uu_dai_gio_hang SET trang_thai = false WHERE ma_uu_dai = v_order_offer;
  INSERT INTO public.chuong_trinh_uu_dai_gio_hang(
    ma_uu_dai, ten_chuong_trinh, loai_uu_dai, cau_hinh, ngay_bat_dau, ngay_ket_thuc, trang_thai
  )
  VALUES (
    v_shipping_offer, 'Miễn phí vận chuyển kiểm thử', 'FREE_SHIPPING',
    '{"minimumSubtotal":100000}',
    now() - interval '1 day', now() + interval '1 day', true
  );
  v_quote := public.tinh_bao_gia_don_hang(v_user,
    jsonb_build_object(
      'items', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
      )),
      'shippingCode', 'standard'
    ), false);
  IF (v_quote->>'shipping')::numeric <> 0
    OR (v_quote->>'shippingDiscount')::numeric <> 15000
    OR (v_quote->>'total')::numeric <> 100000 THEN
    RAISE EXCEPTION 'Ưu đãi miễn phí vận chuyển không tính đúng phí đã biết: %', v_quote;
  END IF;
  v_request_id := gen_random_uuid()::text;
  v_order := public.dat_hang_voi_uu_dai_gio_hang(v_user,
    jsonb_build_object(
      'requestId', v_request_id,
      'expectedTotal', (v_quote->>'total')::numeric,
      'addressId', v_address_id,
      'recipient', 'Khách kiểm thử',
      'phone', '0901234567',
      'address', 'Địa chỉ kiểm thử',
      'shippingCode', 'standard',
      'paymentMethod', 'COD',
      'items', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
      ))
    ));
  IF (v_order->>'orderId') IS NULL
     OR (v_order->>'shippingDiscount')::numeric IS DISTINCT FROM 15000 THEN
    RAISE EXCEPTION 'Đơn COD miễn phí ship không lưu đúng giảm phí ship: %', v_order;
  END IF;
  IF NOT EXISTS(
    SELECT 1
    FROM public.don_hang d
    JOIN public.hoa_don h ON h.ma_don_hang=d.ma_don_hang
    WHERE d.ma_don_hang=(v_order->>'orderId')::uuid
      AND d.phi_van_chuyen=0
      AND d.so_tien_giam=0
      AND d.so_tien_giam_ship=15000
      AND d.tong_tien=100000
      AND h.phi_van_chuyen=0
      AND h.so_tien_giam=0
      AND h.tong_tien=100000
  ) THEN
    RAISE EXCEPTION 'Đơn và hóa đơn miễn phí ship không đối soát được';
  END IF;

  UPDATE public.chuong_trinh_uu_dai_gio_hang
  SET trang_thai = false WHERE ma_uu_dai = v_shipping_offer;
  INSERT INTO public.chuong_trinh_uu_dai_gio_hang(
    ma_uu_dai, ten_chuong_trinh, loai_uu_dai, cau_hinh, ngay_bat_dau, ngay_ket_thuc, trang_thai
  )
  VALUES (
    v_gift_offer, 'Mua một tặng một kiểm thử', 'BUY_X_GET_Y',
    jsonb_build_object(
      'buyItems', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
      )),
      'giftItems', jsonb_build_array(jsonb_build_object(
        'productId', v_gift_product, 'size', 'S', 'color', 'Đỏ', 'quantity', 1
      ))
    ),
    now() - interval '1 day', now() + interval '1 day', true
  );
  v_quote := public.tinh_bao_gia_don_hang(v_user,
    jsonb_build_object('items', jsonb_build_array(jsonb_build_object(
      'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
    ))), false);
  IF jsonb_array_length(v_quote->'gifts') <> 1
    OR (v_quote->'offer'->>'discount')::numeric <> 50000 THEN
    RAISE EXCEPTION 'Quà tặng đủ tồn không được tính đúng: %', v_quote;
  END IF;

  UPDATE public.bien_the_san_pham SET so_luong_ton = 0
  WHERE ma_san_pham = v_gift_product AND kich_co = 'S' AND mau_sac = 'Đỏ';
  v_quote := public.tinh_bao_gia_don_hang(v_user,
    jsonb_build_object('items', jsonb_build_array(jsonb_build_object(
      'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
    ))), false);
  IF jsonb_array_length(v_quote->'gifts') <> 0
    OR (v_quote->>'discount')::numeric <> 0 THEN
    RAISE EXCEPTION 'Ưu đãi quà tặng được áp dụng khi quà đã hết tồn: %', v_quote;
  END IF;

  UPDATE public.bien_the_san_pham SET so_luong_ton = 1
  WHERE ma_san_pham = v_gift_product AND kich_co = 'S' AND mau_sac = 'Đỏ';
  UPDATE public.chuong_trinh_uu_dai_gio_hang
  SET trang_thai = false WHERE ma_uu_dai = v_gift_offer;
  UPDATE public.chuong_trinh_uu_dai_gio_hang
  SET trang_thai = true,
      cau_hinh = '{"minimumSubtotal":0,"type":"AMOUNT","value":50000}',
      ngay_ket_thuc = now() + interval '1 day'
  WHERE ma_uu_dai = v_order_offer;
  v_request_id := gen_random_uuid()::text;
  v_quote := public.tinh_bao_gia_don_hang(v_user,
    jsonb_build_object(
      'items', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
      )),
      'shippingCode', 'standard'
    ), false);
  v_total := (v_quote->>'total')::numeric;
  UPDATE public.chuong_trinh_uu_dai_gio_hang
  SET ngay_ket_thuc = now() - interval '1 second'
  WHERE ma_uu_dai = v_order_offer;
  v_order := public.dat_hang_voi_uu_dai_gio_hang(v_user,
    jsonb_build_object(
      'requestId', v_request_id,
      'expectedTotal', v_total,
      'addressId', v_address_id,
      'recipient', 'Khách kiểm thử',
      'phone', '0901234567',
      'address', 'Địa chỉ kiểm thử',
      'shippingCode', 'standard',
      'paymentMethod', 'COD',
      'items', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
      ))
    ));
  IF coalesce((v_order->>'requiresConfirmation')::boolean, false) IS NOT TRUE THEN
    RAISE EXCEPTION 'Ưu đãi hết hạn trước khi đặt hàng nhưng chưa yêu cầu xác nhận: %', v_order;
  END IF;
  IF (v_order->>'total')::numeric = v_total THEN
    RAISE EXCEPTION 'Báo giá không đổi sau khi ưu đãi hết hạn: %', v_order;
  END IF;
  SELECT count(*) INTO v_order_count FROM public.don_hang
  WHERE so_don_hang = 'BT-' || left(v_request_id, 24);
  IF v_order_count <> 0 THEN RAISE EXCEPTION 'Đã tạo đơn trước khi khách xác nhận'; END IF;

  v_order := public.dat_hang_voi_uu_dai_gio_hang(v_user,
    jsonb_build_object(
      'requestId', v_request_id,
      'expectedTotal', (v_order->>'total')::numeric,
      'addressId', v_address_id,
      'recipient', 'Khách kiểm thử',
      'phone', '0901234567',
      'address', 'Địa chỉ kiểm thử',
      'shippingCode', 'standard',
      'paymentMethod', 'COD',
      'items', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
      ))
    ));
  IF coalesce((v_order->>'requiresConfirmation')::boolean, false)
    OR v_order->>'orderId' IS NULL THEN
    RAISE EXCEPTION 'Đặt lại sau khi xác nhận giá hết hạn không thành công: %', v_order;
  END IF;

  UPDATE public.chuong_trinh_uu_dai_gio_hang
  SET trang_thai = false,
      ngay_ket_thuc = now() + interval '1 day'
  WHERE ma_uu_dai = v_order_offer;
  UPDATE public.chuong_trinh_uu_dai_gio_hang
  SET trang_thai = true WHERE ma_uu_dai = v_gift_offer;
  v_request_id := gen_random_uuid()::text;
  v_total := (public.tinh_bao_gia_don_hang(v_user,
    jsonb_build_object(
      'items', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
      )),
      'shippingCode', 'standard'
    ), false)->>'total')::numeric;
  v_order := public.dat_hang_voi_uu_dai_gio_hang(v_user,
    jsonb_build_object(
      'requestId', v_request_id,
      'expectedTotal', v_total,
      'addressId', v_address_id,
      'recipient', 'Khách kiểm thử',
      'phone', '0901234567',
      'address', 'Địa chỉ kiểm thử',
      'shippingCode', 'standard',
      'paymentMethod', 'COD',
      'items', jsonb_build_array(jsonb_build_object(
        'productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1
      ))
    ));
  SELECT so_luong_ton INTO v_gift_stock FROM public.bien_the_san_pham
  WHERE ma_san_pham = v_gift_product AND kich_co = 'S' AND mau_sac = 'Đỏ';
  IF v_gift_stock <> 0 THEN RAISE EXCEPTION 'Đặt hàng không trừ tồn kho quà tặng'; END IF;
END;
$test$;
ROLLBACK;
