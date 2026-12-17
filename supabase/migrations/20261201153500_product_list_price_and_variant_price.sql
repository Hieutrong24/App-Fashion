BEGIN;

DO $migration$
DECLARE
  function_definition text;
  view_definition text;
  patched_view_definition text;
  old_values text := $old$amount,amount,coalesce((p_du_lieu->>'lowStockThreshold')::integer,5)$old$;
  new_values text := $new$amount,round(coalesce((p_du_lieu->>'listPrice')::numeric,amount)),coalesce((p_du_lieu->>'lowStockThreshold')::integer,5)$new$;
  old_update text := $old$gia_ban=excluded.gia_ban,nguong_canh_bao_ton=excluded.nguong_canh_bao_ton$old$;
  new_update text := $new$gia_ban=excluded.gia_ban,gia_niem_yet=excluded.gia_niem_yet,nguong_canh_bao_ton=excluded.nguong_canh_bao_ton$new$;
  old_validation text := $old$IF amount<0 OR inventory<0 THEN RAISE EXCEPTION 'Giá hoặc tồn kho không hợp lệ'; END IF;$old$;
  new_validation text := $new$IF amount<0 OR round(coalesce((p_du_lieu->>'listPrice')::numeric,amount))<0 OR inventory<0 THEN RAISE EXCEPTION 'Giá hoặc tồn kho không hợp lệ'; END IF;$new$;
BEGIN
  SELECT pg_get_functiondef('public.xu_ly_cua_hang(uuid,text,jsonb)'::regprocedure)
    INTO function_definition;
  IF function_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy RPC public.xu_ly_cua_hang(uuid,text,jsonb)';
  END IF;

  IF position(new_values IN function_definition) = 0 THEN
    IF position(old_values IN function_definition) = 0 THEN
      RAISE EXCEPTION 'Nhánh saveProduct không khớp phiên bản dự kiến khi cập nhật gia_niem_yet';
    END IF;
    function_definition := replace(function_definition, old_values, new_values);
  END IF;
  IF position(new_update IN function_definition) = 0 THEN
    IF position(old_update IN function_definition) = 0 THEN
      RAISE EXCEPTION 'Nhánh saveProduct không khớp phiên bản dự kiến khi cập nhật gia_niem_yet';
    END IF;
    function_definition := replace(function_definition, old_update, new_update);
  END IF;
  IF position(new_validation IN function_definition) = 0 THEN
    IF position(old_validation IN function_definition) = 0 THEN
      RAISE EXCEPTION 'Không tìm thấy kiểm tra giá trong RPC saveProduct';
    END IF;
    function_definition := replace(function_definition, old_validation, new_validation);
  END IF;
  EXECUTE function_definition;

  SELECT pg_get_viewdef('public.api_san_pham'::regclass, true)
    INTO view_definition;
  IF view_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy view public.api_san_pham';
  END IF;
  IF position('originalPrice' IN view_definition) = 0 THEN
    patched_view_definition := regexp_replace(
      view_definition,
      '(''price''(::text)?[[:space:]]*,[[:space:]]*([A-Za-z_][A-Za-z0-9_]*)\.gia_ban)',
      E'\\1, ''originalPrice''::text, \\3.gia_niem_yet',
      'i'
    );
    IF patched_view_definition = view_definition THEN
      RAISE EXCEPTION 'Không tìm thấy ánh xạ price -> gia_ban trong api_san_pham; cần cập nhật view theo schema thực tế';
    END IF;
    EXECUTE 'CREATE OR REPLACE VIEW public.api_san_pham AS ' || patched_view_definition;
  END IF;
END;
$migration$;

CREATE OR REPLACE FUNCTION public.gia_ban_bien_the(
  p_san_pham uuid,
  p_kich_co text,
  p_mau_sac text
)
RETURNS jsonb
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = ''
AS $function$
DECLARE
  result jsonb;
BEGIN
  SELECT jsonb_build_object(
      'price', coalesce(v.gia_ban_rieng, p.gia_ban),
      'originalPrice', p.gia_niem_yet
    )
    INTO result
    FROM public.bien_the_san_pham AS v
    JOIN public.san_pham AS p ON p.ma_san_pham = v.ma_san_pham
    WHERE v.ma_san_pham = p_san_pham
      AND v.kich_co = p_kich_co
      AND v.mau_sac = p_mau_sac
      AND v.trang_thai IS TRUE
      AND p.trang_thai IS TRUE;
  IF result IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy biến thể đang bán';
  END IF;
  RETURN result;
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.gia_ban_bien_the(uuid,text,text)
  FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.gia_ban_bien_the(uuid,text,text)
  TO anon, authenticated;

COMMIT;
