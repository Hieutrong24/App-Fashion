BEGIN;

CREATE TABLE rieng_tu.phuong_thuc_thanh_toan_da_luu (
  ma_tai_khoan uuid NOT NULL REFERENCES public.tai_khoan(ma_tai_khoan) ON DELETE CASCADE,
  ma_phuong_thuc uuid NOT NULL,
  ten text NOT NULL CHECK (char_length(ten) BETWEEN 1 AND 80
    AND regexp_replace(ten, '[^0-9]', '', 'g') !~ '^[0-9]{5,}$'),
  bon_so_cuoi text CHECK (bon_so_cuoi ~ '^[0-9]{4}$'),
  mac_dinh boolean NOT NULL DEFAULT false,
  ngay_tao timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (ma_tai_khoan, ma_phuong_thuc)
);
CREATE UNIQUE INDEX mot_phuong_thuc_mac_dinh
ON rieng_tu.phuong_thuc_thanh_toan_da_luu(ma_tai_khoan) WHERE mac_dinh;
ALTER TABLE rieng_tu.phuong_thuc_thanh_toan_da_luu ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON rieng_tu.phuong_thuc_thanh_toan_da_luu FROM PUBLIC, anon, authenticated;
GRANT USAGE ON SCHEMA rieng_tu TO service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON rieng_tu.phuong_thuc_thanh_toan_da_luu TO service_role;

CREATE FUNCTION public.quan_ly_phuong_thuc_thanh_toan_da_luu(p_nguoi_dung uuid, p_du_lieu jsonb)
RETURNS jsonb LANGUAGE plpgsql SET search_path = '' AS $function$
DECLARE
  v_action text := p_du_lieu->>'operation';
  v_id uuid;
  v_name text;
  v_last_four text;
  v_was_default boolean;
  v_result jsonb;
BEGIN
  IF v_action IS NULL OR v_action NOT IN ('list', 'add', 'delete', 'setDefault') THEN
    RAISE EXCEPTION 'Thao tác phương thức đã lưu không hợp lệ';
  END IF;
  IF v_action <> 'list' THEN
    v_id := nullif(p_du_lieu->>'id', '')::uuid;
    IF v_id IS NULL THEN RAISE EXCEPTION 'Thiếu mã phương thức đã lưu'; END IF;
    -- Serialize default changes and additions belonging to this account.
    PERFORM 1 FROM public.tai_khoan WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE FOR UPDATE;
  ELSE
    PERFORM 1 FROM public.tai_khoan WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE;
  END IF;
  IF NOT FOUND THEN RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa'; END IF;

  IF v_action = 'add' THEN
    v_name := btrim(p_du_lieu->>'name');
    v_last_four := nullif(btrim(p_du_lieu->>'lastFour'), '');
    IF v_name IS NULL OR char_length(v_name) NOT BETWEEN 1 AND 80
       OR regexp_replace(v_name, '[^0-9]', '', 'g') ~ '^[0-9]{5,}$'
       OR (v_last_four IS NOT NULL AND v_last_four !~ '^[0-9]{4}$') THEN
      RAISE EXCEPTION 'Nhập tên phương thức và tối đa bốn số cuối';
    END IF;
    INSERT INTO rieng_tu.phuong_thuc_thanh_toan_da_luu(ma_tai_khoan, ma_phuong_thuc, ten, bon_so_cuoi, mac_dinh)
    VALUES (p_nguoi_dung, v_id, v_name, v_last_four, NOT EXISTS (
      SELECT 1 FROM rieng_tu.phuong_thuc_thanh_toan_da_luu WHERE ma_tai_khoan = p_nguoi_dung
    )) ON CONFLICT (ma_tai_khoan, ma_phuong_thuc) DO NOTHING;
  ELSIF v_action = 'setDefault' THEN
    IF NOT EXISTS (SELECT 1 FROM rieng_tu.phuong_thuc_thanh_toan_da_luu
      WHERE ma_tai_khoan = p_nguoi_dung AND ma_phuong_thuc = v_id) THEN
      RAISE EXCEPTION 'Không tìm thấy phương thức đã lưu';
    END IF;
    UPDATE rieng_tu.phuong_thuc_thanh_toan_da_luu SET mac_dinh = false
    WHERE ma_tai_khoan = p_nguoi_dung AND mac_dinh AND ma_phuong_thuc <> v_id;
    UPDATE rieng_tu.phuong_thuc_thanh_toan_da_luu SET mac_dinh = true
    WHERE ma_tai_khoan = p_nguoi_dung AND ma_phuong_thuc = v_id AND NOT mac_dinh;
  ELSIF v_action = 'delete' THEN
    DELETE FROM rieng_tu.phuong_thuc_thanh_toan_da_luu
    WHERE ma_tai_khoan = p_nguoi_dung AND ma_phuong_thuc = v_id RETURNING mac_dinh INTO v_was_default;
    IF v_was_default THEN
      UPDATE rieng_tu.phuong_thuc_thanh_toan_da_luu SET mac_dinh = true
      WHERE ma_tai_khoan = p_nguoi_dung AND ma_phuong_thuc = (
        SELECT ma_phuong_thuc FROM rieng_tu.phuong_thuc_thanh_toan_da_luu
        WHERE ma_tai_khoan = p_nguoi_dung ORDER BY ngay_tao, ma_phuong_thuc LIMIT 1
      );
    END IF;
  END IF;

  SELECT coalesce(jsonb_agg(jsonb_build_object('id', ma_phuong_thuc, 'name', ten,
    'lastFour', bon_so_cuoi, 'default', mac_dinh) ORDER BY mac_dinh DESC, ngay_tao, ma_phuong_thuc), '[]'::jsonb)
  INTO v_result FROM rieng_tu.phuong_thuc_thanh_toan_da_luu WHERE ma_tai_khoan = p_nguoi_dung;
  RETURN jsonb_build_object('methods', v_result);
END;
$function$;
REVOKE EXECUTE ON FUNCTION public.quan_ly_phuong_thuc_thanh_toan_da_luu(uuid,jsonb) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.quan_ly_phuong_thuc_thanh_toan_da_luu(uuid,jsonb) TO service_role;

-- Patch the deployed dispatcher without replacing its other actions from an older baseline.
DO $migration$
DECLARE
  v_def text := pg_get_functiondef('public.xu_ly_cua_hang(uuid,text,jsonb)'::regprocedure);
  v_old_variant text := $old$
       ON CONFLICT(ma_san_pham,kich_co,mau_sac) DO NOTHING;
   END LOOP; END LOOP;
   img:=coalesce(p_du_lieu->>'imageUrl','');
$old$;
  v_new_variant text := $new$
       ON CONFLICT(ma_san_pham,kich_co,mau_sac) DO NOTHING
       RETURNING ma_bien_the, so_luong_ton INTO variant, oldstock;
     IF FOUND AND oldstock > 0 THEN
       INSERT INTO public.lich_su_kho(ma_bien_the,loai_bien_dong,so_luong_thay_doi,
         so_luong_truoc,so_luong_sau,ly_do,ma_nguoi_thuc_hien)
       VALUES(variant,'NHAP',oldstock,0,oldstock,'Tồn kho ban đầu',p_nguoi_dung);
     END IF;
   END LOOP; END LOOP;
   img:=coalesce(p_du_lieu->>'imageUrl','');
$new$;
  v_old_totals text := 'INTO count_rows,amount,inventory,oldstock,quantity,lim FROM public.don_hang WHERE ngay_dat>=created AND ngay_dat<ended;';
  v_old_series text := $old$FROM public.don_hang WHERE ngay_dat>=created AND ngay_dat<ended AND trang_thai_don='DA_GIAO'$old$;
  v_exclude_demo text := $predicate$ AND so_don_hang NOT LIKE 'DEMO-DT-%'$predicate$;
  v_report_pos integer;
  v_report text;
BEGIN
  v_report_pos := strpos(v_def, $action$ELSIF p_hanh_dong='revenueReport' THEN$action$);
  IF v_report_pos = 0 OR strpos(v_def, v_old_variant) = 0 THEN
    RAISE EXCEPTION 'Cấu trúc lưu sản phẩm hoặc báo cáo đã thay đổi';
  END IF;
  v_report := substring(v_def FROM v_report_pos);
  IF strpos(v_report, v_old_totals) = 0 OR strpos(v_report, v_old_series) = 0 THEN
    RAISE EXCEPTION 'Cấu trúc truy vấn báo cáo đã thay đổi';
  END IF;
  v_report := replace(v_report, v_old_totals, left(v_old_totals, -1) || v_exclude_demo || ';');
  v_report := replace(v_report, v_old_series, v_old_series || v_exclude_demo);
  EXECUTE replace(left(v_def, v_report_pos - 1), v_old_variant, v_new_variant) || v_report;
END;
$migration$;

NOTIFY pgrst, 'reload schema';
COMMIT;
