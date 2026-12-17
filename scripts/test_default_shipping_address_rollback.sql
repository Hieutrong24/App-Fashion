BEGIN;

-- Scan the newly inserted target before the existing default to reproduce the
-- ordering that causes the single-UPDATE implementation to fail.
SET LOCAL enable_indexscan = off;
SET LOCAL enable_bitmapscan = off;

DO $test$
DECLARE
  owner_id uuid := gen_random_uuid();
  other_owner_id uuid := gen_random_uuid();
  target_id uuid;
  old_default_id uuid;
  other_default_id uuid;
  address_data jsonb := '{"name":"Người nhận kiểm thử","phone":"0901234567","address":"1 Đường Kiểm Thử","type":"Nhà riêng"}';
  response jsonb;
BEGIN
  INSERT INTO auth.users(id, email, raw_user_meta_data)
  VALUES (owner_id, owner_id::text || '@address-test.invalid', '{"ho_ten":"Kiểm thử"}'),
         (other_owner_id, other_owner_id::text || '@address-test.invalid', '{"ho_ten":"Kiểm thử"}');

  INSERT INTO public.dia_chi_giao_hang(
    ma_tai_khoan, ten_nguoi_nhan, so_dien_thoai, dia_chi_chi_tiet, loai_dia_chi, mac_dinh
  ) VALUES (owner_id, 'Người nhận A', '0901234567', '1 Đường Kiểm Thử', 'Nhà riêng', false)
  RETURNING ma_dia_chi INTO target_id;
  INSERT INTO public.dia_chi_giao_hang(
    ma_tai_khoan, ten_nguoi_nhan, so_dien_thoai, dia_chi_chi_tiet, loai_dia_chi, mac_dinh
  ) VALUES (owner_id, 'Người nhận B', '0901234567', '2 Đường Kiểm Thử', 'Nhà riêng', true)
  RETURNING ma_dia_chi INTO old_default_id;
  response := public.quan_ly_dia_chi_giao_hang(other_owner_id, 'saveAddress', address_data);
  other_default_id := (response->>'id')::uuid;

  response := public.quan_ly_dia_chi_giao_hang(owner_id, 'setDefaultAddress',
    jsonb_build_object('id', target_id));
  IF (response->'addresses'->0->>'id')::uuid IS DISTINCT FROM target_id
     OR (response->'addresses'->0->>'default')::boolean IS DISTINCT FROM true
     OR (SELECT count(*) FROM public.dia_chi_giao_hang
         WHERE ma_tai_khoan = owner_id AND trang_thai IS TRUE AND mac_dinh IS TRUE) <> 1
     OR (SELECT mac_dinh FROM public.dia_chi_giao_hang WHERE ma_dia_chi = other_default_id) IS DISTINCT FROM true THEN
    RAISE EXCEPTION 'Changing the default address did not preserve one default per account';
  END IF;

  -- Repeating the same choice and saving another address as the default.
  PERFORM public.quan_ly_dia_chi_giao_hang(owner_id, 'setDefaultAddress', jsonb_build_object('id', target_id));
  response := public.quan_ly_dia_chi_giao_hang(owner_id, 'saveAddress',
    address_data || jsonb_build_object('id', old_default_id, 'default', true));
  IF (response->'addresses'->0->>'id')::uuid IS DISTINCT FROM old_default_id THEN
    RAISE EXCEPTION 'Saving an existing address did not set the requested default';
  END IF;

  response := public.quan_ly_dia_chi_giao_hang(owner_id, 'deleteAddress', jsonb_build_object('id', old_default_id));
  IF jsonb_array_length(response->'addresses') <> 1
     OR (response->'addresses'->0->>'id')::uuid IS DISTINCT FROM target_id
     OR (response->'addresses'->0->>'default')::boolean IS DISTINCT FROM true THEN
    RAISE EXCEPTION 'Deleting the default address did not promote the remaining address';
  END IF;
END;
$test$;

ROLLBACK;
