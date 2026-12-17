BEGIN;

DO $migration$
DECLARE
  view_definition text;
  projected_columns text;
  data_type_oid oid;
  data_expression text;
  variant_expression text := $expression$
    jsonb_build_object(
      'variantStocks',
      COALESCE(
        (
          SELECT jsonb_agg(
            jsonb_build_object(
              'size', variant.kich_co,
              'color', variant.mau_sac,
              'stock', variant.so_luong_ton,
              'sku', variant.ma_hang_hoa
            )
            ORDER BY variant.mau_sac, variant.kich_co
          )
          FROM public.bien_the_san_pham AS variant
          WHERE variant.ma_san_pham = source.id::uuid
            AND variant.trang_thai IS TRUE
        ),
        '[]'::jsonb
      )
    )
  $expression$;
BEGIN
  SELECT pg_get_viewdef('public.api_san_pham'::regclass, true)
    INTO view_definition;
  IF view_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy view public.api_san_pham';
  END IF;
  view_definition := regexp_replace(rtrim(view_definition), ';$', '');

  IF position('variantStocks' IN view_definition) > 0
      AND position('variant.trang_thai IS TRUE' IN view_definition) > 0 THEN
    RETURN;
  END IF;

  SELECT attribute.atttypid
    INTO data_type_oid
    FROM pg_attribute AS attribute
    WHERE attribute.attrelid = 'public.api_san_pham'::regclass
      AND attribute.attname = 'data'
      AND attribute.attnum > 0
      AND NOT attribute.attisdropped;
  IF data_type_oid IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy cột data trong public.api_san_pham';
  ELSIF data_type_oid = 'jsonb'::regtype THEN
    data_expression := format(
      '(COALESCE(source.data, ''{}''::jsonb) || %s)',
      variant_expression
    );
  ELSIF data_type_oid = 'json'::regtype THEN
    data_expression := format(
      '((COALESCE(source.data::jsonb, ''{}''::jsonb) || %s)::json)',
      variant_expression
    );
  ELSE
    RAISE EXCEPTION 'Kiểu cột data không được hỗ trợ: %', data_type_oid::regtype;
  END IF;

  SELECT string_agg(
      CASE
        WHEN attribute.attname = 'data'
          THEN format('%s AS %I', data_expression, attribute.attname)
        ELSE format('source.%I', attribute.attname)
      END,
      ', ' ORDER BY attribute.attnum
    )
    INTO projected_columns
    FROM pg_attribute AS attribute
    WHERE attribute.attrelid = 'public.api_san_pham'::regclass
      AND attribute.attnum > 0
      AND NOT attribute.attisdropped;
  IF projected_columns IS NULL OR position('source.id' IN projected_columns) = 0 THEN
    RAISE EXCEPTION 'api_san_pham phải có các cột id và data';
  END IF;

  EXECUTE format(
    'CREATE OR REPLACE VIEW public.api_san_pham AS SELECT %s FROM (%s) AS source',
    projected_columns,
    view_definition
  );
END;
$migration$;

COMMIT;
