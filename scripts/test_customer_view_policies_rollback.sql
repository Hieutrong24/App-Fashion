BEGIN;

DO $fixture$
DECLARE
  v_owner uuid := gen_random_uuid();
  v_other uuid := gen_random_uuid();
  v_admin uuid := gen_random_uuid();
  v_order uuid := gen_random_uuid();
  v_other_order uuid := gen_random_uuid();
BEGIN
  INSERT INTO auth.users(id, email, raw_user_meta_data)
  SELECT id, id::text || '@view-test.invalid', '{"ho_ten":"Kiểm thử quyền xem"}'::jsonb
  FROM unnest(ARRAY[v_owner, v_other, v_admin]) AS ids(id);
  UPDATE public.tai_khoan SET ma_vai_tro = 2 WHERE ma_tai_khoan = v_admin;
  INSERT INTO public.don_hang(ma_don_hang, so_don_hang, ma_tai_khoan, ten_nguoi_nhan,
    so_dien_thoai_nhan, dia_chi_nhan, phuong_thuc_thanh_toan, tam_tinh, tong_tien)
  VALUES (v_order, 'TEST-' || left(v_order::text, 24), v_owner, 'Khách thử', '0900000000', 'Địa chỉ thử', 'COD', 100000, 100000),
    (v_other_order, 'TEST-' || left(v_other_order::text, 24), v_other, 'Khách thử', '0900000000', 'Địa chỉ thử', 'COD', 100000, 100000);
  PERFORM set_config('banthoitrang_test.owner', v_owner::text, true);
  PERFORM set_config('banthoitrang_test.other', v_other::text, true);
  PERFORM set_config('banthoitrang_test.admin', v_admin::text, true);
  PERFORM set_config('banthoitrang_test.order', v_order::text, true);
  PERFORM set_config('banthoitrang_test.other_order', v_other_order::text, true);
  IF has_table_privilege('anon', 'public.api_tai_khoan', 'SELECT')
    OR has_table_privilege('anon', 'public.api_don_hang', 'SELECT') THEN
    RAISE EXCEPTION 'Anonymous access to customer views is enabled';
  END IF;
END;
$fixture$;

SET LOCAL ROLE authenticated;
SELECT set_config('request.jwt.claim.sub', current_setting('banthoitrang_test.owner'), true) IS NOT NULL;

DO $customer$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM public.api_tai_khoan WHERE id = current_setting('banthoitrang_test.owner'))
    OR EXISTS (SELECT 1 FROM public.api_tai_khoan WHERE id = current_setting('banthoitrang_test.other'))
    OR NOT EXISTS (SELECT 1 FROM public.api_don_hang WHERE id = current_setting('banthoitrang_test.order'))
    OR EXISTS (SELECT 1 FROM public.api_don_hang WHERE id = current_setting('banthoitrang_test.other_order')) THEN
    RAISE EXCEPTION 'Customer views do not honor ownership';
  END IF;
END;
$customer$;

SELECT set_config('request.jwt.claim.sub', current_setting('banthoitrang_test.admin'), true) IS NOT NULL;

DO $admin$
BEGIN
  IF (SELECT count(*) FROM public.api_tai_khoan
      WHERE id IN (current_setting('banthoitrang_test.owner'), current_setting('banthoitrang_test.other'))) <> 2
    OR (SELECT count(*) FROM public.api_don_hang
      WHERE id IN (current_setting('banthoitrang_test.order'), current_setting('banthoitrang_test.other_order'))) <> 2 THEN
    RAISE EXCEPTION 'Admin access to accounts or orders was interrupted';
  END IF;
END;
$admin$;

ROLLBACK;
