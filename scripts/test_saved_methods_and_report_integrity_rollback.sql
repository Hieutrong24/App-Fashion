BEGIN;

DO $fixture$
DECLARE
  v_user uuid := gen_random_uuid();
  v_other uuid := gen_random_uuid();
  v_admin uuid := gen_random_uuid();
  v_category uuid := gen_random_uuid();
  v_product uuid := gen_random_uuid();
  v_token text := left(gen_random_uuid()::text, 18);
  v_product_data jsonb;
  v_order_time timestamptz := '2093-03-01 00:00:00+07';
  v_next_day timestamptz := '2093-03-02 00:00:00+07';
  v_report jsonb;
BEGIN
  INSERT INTO auth.users(id, email, raw_user_meta_data)
  SELECT id, id::text || '@integrity-test.invalid', '{"ho_ten":"Kiểm thử"}'::jsonb
  FROM unnest(ARRAY[v_user, v_other, v_admin]) AS ids(id);
  UPDATE public.tai_khoan SET ma_vai_tro = 2 WHERE ma_tai_khoan = v_admin;
  PERFORM public.xu_ly_cua_hang(v_user, 'ensureProfile', '{}');
  PERFORM public.xu_ly_cua_hang(v_admin, 'saveCategory',
    jsonb_build_object('id', v_category, 'name', 'Kiểm thử ' || v_category, 'active', true));
  v_product_data := jsonb_build_object('id', v_product, 'categoryId', v_category, 'name', 'Tồn kho ban đầu',
    'regularPrice', 100000, 'sizes', 'S,M', 'colors', 'Đen,Trắng', 'active', true);
  PERFORM public.xu_ly_cua_hang(v_admin, 'saveProduct', v_product_data || '{"stock":5}');
  PERFORM public.xu_ly_cua_hang(v_admin, 'saveProduct', v_product_data || '{"stock":5}');
  IF (SELECT sum(so_luong_ton) FROM public.bien_the_san_pham WHERE ma_san_pham = v_product) IS DISTINCT FROM 5::bigint
    OR (SELECT count(*) FROM public.lich_su_kho h JOIN public.bien_the_san_pham v USING(ma_bien_the)
        WHERE v.ma_san_pham = v_product AND h.loai_bien_dong = 'NHAP' AND h.so_luong_truoc = 0
        AND h.so_luong_thay_doi = 5 AND h.so_luong_sau = 5 AND h.ma_nguoi_thuc_hien = v_admin
        AND h.ngay_tao IS NOT NULL) <> 1 THEN
    RAISE EXCEPTION 'Initial stock history must be recorded once';
  END IF;
  PERFORM public.xu_ly_cua_hang(v_admin, 'saveProduct',
    v_product_data || '{"stockAddition":3,"stockSize":"M","stockColor":"Trắng"}');
  PERFORM public.xu_ly_cua_hang(v_admin, 'saveProduct', v_product_data || '{"name":"Sửa tên"}');
  IF (SELECT sum(so_luong_ton) FROM public.bien_the_san_pham WHERE ma_san_pham = v_product) IS DISTINCT FROM 8::bigint
    OR (SELECT count(*) FROM public.lich_su_kho h JOIN public.bien_the_san_pham v USING(ma_bien_the)
        WHERE v.ma_san_pham = v_product AND h.loai_bien_dong = 'NHAP') <> 2 THEN
    RAISE EXCEPTION 'Product edit overwrote a receipt, or the receipt was recorded twice';
  END IF;

  INSERT INTO public.don_hang(so_don_hang, ma_tai_khoan, ten_nguoi_nhan, so_dien_thoai_nhan,
    dia_chi_nhan, phuong_thuc_thanh_toan, tam_tinh, tong_tien, ngay_dat,
    trang_thai_don, trang_thai_thanh_toan)
  VALUES ('TEST-REAL-' || v_token, v_user, 'Khách thử', '0900000000', 'Địa chỉ thử', 'COD',
          100000, 100000, v_order_time, 'DA_GIAO', 'DA_THANH_TOAN'),
    ('DEMO-DT-' || v_token, v_user, 'Khách thử', '0900000000', 'Địa chỉ thử', 'COD',
          300000, 300000, v_order_time, 'DA_GIAO', 'DA_THANH_TOAN'),
    ('TEST-END-' || v_token, v_user, 'Khách thử', '0900000000', 'Địa chỉ thử', 'COD',
          400000, 400000, v_next_day, 'DA_GIAO', 'DA_THANH_TOAN');
  v_report := public.xu_ly_cua_hang(v_admin, 'revenueReport', jsonb_build_object(
    'start', (extract(epoch FROM v_order_time) * 1000)::bigint,
    'end', (extract(epoch FROM v_next_day) * 1000)::bigint));
  IF (v_report->>'orders')::int IS DISTINCT FROM 1 OR (v_report->>'totalRevenue')::numeric IS DISTINCT FROM 100000
    OR (v_report#>>'{days,2093-03-01}')::numeric IS DISTINCT FROM 100000
    OR (v_report->>'delivered')::int IS DISTINCT FROM 1 OR (v_report->>'successful')::int IS DISTINCT FROM 1 THEN
    RAISE EXCEPTION 'Report counts demo orders or uses incorrect time bounds: %', v_report;
  END IF;
  PERFORM public.them_vao_gio_hang(v_user,
    jsonb_build_object('productId', v_product, 'size', 'S', 'color', 'Đen', 'quantity', 1));
  PERFORM public.cap_nhat_yeu_thich(v_user, v_product, true);
  PERFORM set_config('banthoitrang_test.user', v_user::text, true);
  PERFORM set_config('banthoitrang_test.other', v_other::text, true);
  PERFORM set_config('banthoitrang_test.product', v_product::text, true);
END;
$fixture$;

SET LOCAL ROLE service_role;
DO $methods$
DECLARE
  v_user uuid := current_setting('banthoitrang_test.user')::uuid;
  v_other uuid := current_setting('banthoitrang_test.other')::uuid;
  v_product uuid := current_setting('banthoitrang_test.product')::uuid;
  v_first uuid := gen_random_uuid();
  v_second uuid := gen_random_uuid();
  v_list jsonb;
  v_revision bigint;
BEGIN
  IF has_function_privilege('anon', 'public.quan_ly_phuong_thuc_thanh_toan_da_luu(uuid,jsonb)', 'EXECUTE')
    OR has_function_privilege('authenticated', 'public.quan_ly_phuong_thuc_thanh_toan_da_luu(uuid,jsonb)', 'EXECUTE') THEN
    RAISE EXCEPTION 'Direct access to the saved-method RPC is enabled';
  END IF;
  SELECT phien_ban INTO STRICT v_revision FROM public.gio_hang WHERE ma_tai_khoan = v_user;
  PERFORM public.quan_ly_phuong_thuc_thanh_toan_da_luu(v_user,
    jsonb_build_object('operation', 'add', 'id', v_first, 'name', 'Visa', 'lastFour', '0123'));
  v_list := public.quan_ly_phuong_thuc_thanh_toan_da_luu(v_user,
    jsonb_build_object('operation', 'add', 'id', v_first, 'name', 'Visa', 'lastFour', '0123'));
  IF jsonb_array_length(v_list->'methods') IS DISTINCT FROM 1
    OR v_list#>>'{methods,0,lastFour}' IS DISTINCT FROM '0123'
    OR (v_list#>>'{methods,0,default}')::boolean IS DISTINCT FROM true THEN
    RAISE EXCEPTION 'First method was not saved as default or retry created duplicates';
  END IF;
  BEGIN
    PERFORM public.quan_ly_phuong_thuc_thanh_toan_da_luu(v_user,
      jsonb_build_object('operation', 'add', 'id', gen_random_uuid(), 'name', 'Thẻ', 'lastFour', '12345'));
    RAISE EXCEPTION 'Long card number was accepted' USING ERRCODE = '22000';
  EXCEPTION WHEN raise_exception THEN
    IF SQLERRM NOT LIKE 'Nhập tên phương thức%' THEN RAISE; END IF;
  END;
  PERFORM public.quan_ly_phuong_thuc_thanh_toan_da_luu(v_user,
    jsonb_build_object('operation', 'add', 'id', v_second, 'name', 'Ví VNPay'));
  v_list := public.quan_ly_phuong_thuc_thanh_toan_da_luu(v_user,
    jsonb_build_object('operation', 'setDefault', 'id', v_second));
  IF v_list#>>'{methods,0,id}' IS DISTINCT FROM v_second::text
    OR (v_list#>>'{methods,0,default}')::boolean IS DISTINCT FROM true
    OR (v_list#>>'{methods,1,default}')::boolean IS DISTINCT FROM false THEN
    RAISE EXCEPTION 'Switching default failed';
  END IF;
  v_list := public.quan_ly_phuong_thuc_thanh_toan_da_luu(v_other,
    jsonb_build_object('operation', 'delete', 'id', v_second));
  IF v_list->'methods' IS DISTINCT FROM '[]'::jsonb THEN
    RAISE EXCEPTION 'Another customer saw the saved method';
  END IF;
  v_list := public.quan_ly_phuong_thuc_thanh_toan_da_luu(v_user, '{"operation":"list"}');
  IF jsonb_array_length(v_list->'methods') IS DISTINCT FROM 2 THEN
    RAISE EXCEPTION 'Another customer could delete the saved method';
  END IF;
  v_list := public.quan_ly_phuong_thuc_thanh_toan_da_luu(v_user,
    jsonb_build_object('operation', 'delete', 'id', v_second));
  IF v_list#>>'{methods,0,id}' IS DISTINCT FROM v_first::text
    OR (v_list#>>'{methods,0,default}')::boolean IS DISTINCT FROM true THEN
    RAISE EXCEPTION 'Deleting the default did not promote the remaining method';
  END IF;
  IF (SELECT phien_ban FROM public.gio_hang WHERE ma_tai_khoan = v_user) IS DISTINCT FROM v_revision
    OR NOT EXISTS (SELECT 1 FROM public.san_pham_yeu_thich WHERE ma_tai_khoan = v_user AND ma_san_pham = v_product) THEN
    RAISE EXCEPTION 'Saved methods changed the cart or favorites';
  END IF;
END;
$methods$;

ROLLBACK;
