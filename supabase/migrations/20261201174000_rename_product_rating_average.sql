BEGIN;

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

  IF position('ratingAverage' IN view_definition) > 0
      AND position('averageRating' IN view_definition) = 0 THEN
    RETURN;
  END IF;
  IF position('ratingAverage' IN view_definition) > 0
      AND position('averageRating' IN view_definition) > 0 THEN
    RAISE EXCEPTION 'api_san_pham chứa cả ratingAverage và averageRating; cần kiểm tra thủ công';
  END IF;

  patched_view_definition := replace(
    view_definition,
    '''averageRating''',
    '''ratingAverage'''
  );
  IF patched_view_definition = view_definition THEN
    RAISE EXCEPTION 'Không tìm thấy khóa averageRating trong api_san_pham';
  END IF;
  EXECUTE 'CREATE OR REPLACE VIEW public.api_san_pham AS ' || patched_view_definition;
END;
$migration$;

COMMIT;
