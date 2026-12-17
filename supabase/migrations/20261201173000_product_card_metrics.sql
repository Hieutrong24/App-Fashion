BEGIN;

CREATE INDEX IF NOT EXISTS idx_danh_gia_san_pham_visible_product
  ON public.danh_gia_san_pham (ma_san_pham)
  WHERE trang_thai_hien_thi IS TRUE;

CREATE INDEX IF NOT EXISTS idx_chi_tiet_don_hang_product_order
  ON public.chi_tiet_don_hang (ma_san_pham, ma_don_hang);

DO $migration$
DECLARE
  view_definition text;
  patched_view_definition text;
BEGIN
  SELECT pg_get_viewdef('public.api_san_pham'::regclass, true)
    INTO view_definition;
  IF view_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy view public.api_san_pham';
  END IF;

  IF position('averageRating' IN view_definition) > 0
      AND position('reviewCount' IN view_definition) > 0
      AND position('soldCount' IN view_definition) > 0 THEN
    RETURN;
  END IF;
  IF position('averageRating' IN view_definition) > 0
      OR position('reviewCount' IN view_definition) > 0
      OR position('soldCount' IN view_definition) > 0 THEN
    RAISE EXCEPTION 'View api_san_pham chỉ có một phần các trường thống kê; cần kiểm tra thủ công';
  END IF;

  patched_view_definition := regexp_replace(
    view_definition,
    '(''originalPrice''(::text)?[[:space:]]*,[[:space:]]*([A-Za-z_][A-Za-z0-9_]*)\.gia_niem_yet)',
    E'\\1, ''averageRating''::text, COALESCE((SELECT round(avg(r.so_sao)::numeric, 1) FROM public.danh_gia_san_pham AS r WHERE r.ma_san_pham = \\3.ma_san_pham AND r.trang_thai_hien_thi IS TRUE), 0), ''reviewCount''::text, (SELECT count(*)::integer FROM public.danh_gia_san_pham AS r WHERE r.ma_san_pham = \\3.ma_san_pham AND r.trang_thai_hien_thi IS TRUE), ''soldCount''::text, (SELECT COALESCE(sum(line.so_luong), 0)::bigint FROM public.chi_tiet_don_hang AS line JOIN public.don_hang AS order_header ON order_header.ma_don_hang = line.ma_don_hang WHERE line.ma_san_pham = \\3.ma_san_pham AND order_header.trang_thai_don = ''DA_GIAO'' AND order_header.so_don_hang NOT LIKE ''DEMO-DT-%'')',
    'i'
  );
  IF patched_view_definition = view_definition THEN
    RAISE EXCEPTION 'Không tìm thấy originalPrice -> gia_niem_yet trong api_san_pham; cần cập nhật migration theo định nghĩa view hiện tại';
  END IF;

  EXECUTE 'CREATE OR REPLACE VIEW public.api_san_pham AS ' || patched_view_definition;
END;
$migration$;

COMMIT;
