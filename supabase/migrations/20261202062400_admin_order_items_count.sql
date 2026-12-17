BEGIN;

DO $migration$
DECLARE
  view_definition text;
  patched_view_definition text;
BEGIN
  SELECT pg_get_viewdef('public.api_don_hang'::regclass, true)
    INTO view_definition;
  IF view_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy view public.api_don_hang';
  END IF;

  IF position('itemsCount' IN view_definition) > 0 THEN
    RETURN;
  END IF;

  patched_view_definition := regexp_replace(
    view_definition,
    '(''total''(::text)?[[:space:]]*,[[:space:]]*([A-Za-z_][A-Za-z0-9_]*)\.tong_tien)',
    E'\\1, ''itemsCount''::text, COALESCE((SELECT sum(line.so_luong)::integer FROM public.chi_tiet_don_hang AS line WHERE line.ma_don_hang = \\3.ma_don_hang), 0)',
    'i'
  );
  IF patched_view_definition = view_definition THEN
    RAISE EXCEPTION 'Không tìm thấy total -> tong_tien trong api_don_hang';
  END IF;

  EXECUTE 'CREATE OR REPLACE VIEW public.api_don_hang AS ' || patched_view_definition;
END;
$migration$;

COMMIT;
