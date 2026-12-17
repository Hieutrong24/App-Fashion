BEGIN;

DO $migration$
DECLARE
  definition text;
  previous_update constant text :=
    'UPDATE public.dia_chi_giao_hang[[:space:]]+SET mac_dinh = [(]ma_dia_chi = v_default_id[)][[:space:]]+WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE;';
  replacement constant text := $body$
  -- Clear the old default before activating the new one. The account lock
  -- above serializes address mutations, and both updates commit together.
  UPDATE public.dia_chi_giao_hang
  SET mac_dinh = false
  WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE AND mac_dinh IS TRUE
    AND ma_dia_chi IS DISTINCT FROM v_default_id;

  IF v_default_id IS NOT NULL THEN
    UPDATE public.dia_chi_giao_hang
    SET mac_dinh = true
    WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE
      AND ma_dia_chi = v_default_id AND mac_dinh IS NOT TRUE;
  END IF;
$body$;
BEGIN
  SELECT pg_get_functiondef('public.quan_ly_dia_chi_giao_hang(uuid,text,jsonb)'::regprocedure)
  INTO definition;

  IF definition ~ previous_update THEN
    EXECUTE regexp_replace(definition, previous_update, replacement);
  ELSIF position('AND ma_dia_chi IS DISTINCT FROM v_default_id' IN definition) = 0
     OR position('AND ma_dia_chi = v_default_id AND mac_dinh IS NOT TRUE' IN definition) = 0 THEN
    RAISE EXCEPTION 'Không nhận diện được thao tác cập nhật địa chỉ mặc định';
  END IF;
END;
$migration$;

COMMIT;
