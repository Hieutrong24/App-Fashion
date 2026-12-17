BEGIN;

ALTER TABLE public.san_pham
  ADD COLUMN IF NOT EXISTS khuyen_mai jsonb;

ALTER TABLE public.bien_the_san_pham
  ADD COLUMN IF NOT EXISTS gia_khuyen_mai_rieng numeric(15,0);

CREATE OR REPLACE FUNCTION public.gia_sau_khuyen_mai(
  p_gia_co_so numeric,
  p_khuyen_mai jsonb,
  p_gia_khuyen_mai_rieng numeric,
  p_thoi_diem timestamptz
)
RETURNS numeric
LANGUAGE plpgsql
STABLE
SET search_path = ''
AS $function$
DECLARE
  v_gia numeric;
  v_loai text;
  v_gia_tri numeric;
  v_bat_dau timestamptz;
  v_ket_thuc timestamptz;
BEGIN
  IF p_gia_co_so IS NULL OR p_gia_co_so <= 0 THEN
    RAISE EXCEPTION 'Giá bán thường không hợp lệ';
  END IF;
  IF p_khuyen_mai IS NULL OR p_khuyen_mai = 'null'::jsonb THEN
    RETURN p_gia_co_so;
  END IF;

  v_loai := p_khuyen_mai->>'type';
  v_gia_tri := nullif(p_khuyen_mai->>'value', '')::numeric;
  v_bat_dau := nullif(p_khuyen_mai->>'startAt', '')::timestamptz;
  v_ket_thuc := nullif(p_khuyen_mai->>'endAt', '')::timestamptz;

  IF v_loai NOT IN ('FIXED_PRICE','AMOUNT','PERCENT')
     OR v_gia_tri IS NULL OR v_gia_tri <= 0
     OR (v_loai = 'PERCENT' AND v_gia_tri >= 100) THEN
    RAISE EXCEPTION 'Cấu hình khuyến mãi sản phẩm không hợp lệ';
  END IF;
  IF v_bat_dau IS NOT NULL AND v_ket_thuc IS NOT NULL AND v_ket_thuc <= v_bat_dau THEN
    RAISE EXCEPTION 'Thời gian khuyến mãi sản phẩm không hợp lệ';
  END IF;

  IF v_bat_dau IS NOT NULL AND p_thoi_diem < v_bat_dau THEN
    RETURN p_gia_co_so;
  END IF;
  IF v_ket_thuc IS NOT NULL AND p_thoi_diem >= v_ket_thuc THEN
    RETURN p_gia_co_so;
  END IF;

  CASE v_loai
    WHEN 'FIXED_PRICE' THEN
      v_gia := coalesce(p_gia_khuyen_mai_rieng, v_gia_tri);
    WHEN 'AMOUNT' THEN
      v_gia := p_gia_co_so - v_gia_tri;
    WHEN 'PERCENT' THEN
      v_gia := p_gia_co_so * (1 - v_gia_tri / 100);
    ELSE
      RAISE EXCEPTION 'Loại khuyến mãi sản phẩm không hợp lệ';
  END CASE;

  v_gia := round(v_gia);
  IF v_gia IS NULL OR v_gia <= 0 OR v_gia >= p_gia_co_so THEN
    RAISE EXCEPTION 'Giá sau khuyến mãi sản phẩm không hợp lệ';
  END IF;
  RETURN v_gia;
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.gia_sau_khuyen_mai(numeric,jsonb,numeric,timestamptz)
  FROM PUBLIC, anon, authenticated;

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
      'price', public.gia_sau_khuyen_mai(
        coalesce(v.gia_ban_rieng, p.gia_ban),
        p.khuyen_mai,
        v.gia_khuyen_mai_rieng,
        statement_timestamp()
      ),
      'originalPrice', p.gia_niem_yet,
      'stock', v.so_luong_ton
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

DO $promotion_save_migration$
DECLARE
  function_definition text;
  declaration_marker text := $marker$img text; sizes text[]; colors text[]; sz text; col text;$marker$;
  declaration_replacement text := $replacement$img text; promo jsonb; entry jsonb; regular numeric; sale numeric; sizes text[]; colors text[]; sz text; col text;$replacement$;
  insertion_marker text := $marker$img:=coalesce(p_du_lieu->>'imageUrl','');$marker$;
  promotion_block text := $block$
   IF p_du_lieu ? 'promotion' THEN
     promo := nullif(p_du_lieu->'promotion','null'::jsonb);
     IF promo IS NOT NULL THEN
       regular := nullif(promo->>'value','')::numeric;
       IF jsonb_typeof(promo) <> 'object'
          OR coalesce(promo->>'type','') NOT IN ('FIXED_PRICE','AMOUNT','PERCENT')
          OR regular IS NULL
          OR regular <= 0
          OR (promo->>'type'='PERCENT' AND regular >= 100) THEN
         RAISE EXCEPTION 'Cấu hình khuyến mãi sản phẩm không hợp lệ';
       END IF;
       IF (nullif(promo->>'startAt','') IS NULL)
          <> (nullif(promo->>'endAt','') IS NULL) THEN
         RAISE EXCEPTION 'Lịch khuyến mãi cần đủ thời điểm bắt đầu và kết thúc';
       END IF;
       IF nullif(promo->>'startAt','') IS NOT NULL
          AND (promo->>'endAt')::timestamptz <= (promo->>'startAt')::timestamptz THEN
         RAISE EXCEPTION 'Thời điểm kết thúc khuyến mãi phải sau thời điểm bắt đầu';
       END IF;
     END IF;
     UPDATE public.san_pham SET khuyen_mai=promo WHERE ma_san_pham=id;
   END IF;

   SELECT khuyen_mai INTO promo FROM public.san_pham WHERE ma_san_pham=id;
   IF p_du_lieu ? 'variantPrices' THEN
     IF jsonb_typeof(p_du_lieu->'variantPrices') <> 'array' THEN
       RAISE EXCEPTION 'Danh sách giá biến thể không hợp lệ';
     END IF;
     FOR entry IN SELECT value FROM jsonb_array_elements(p_du_lieu->'variantPrices') LOOP
       regular := nullif(entry->>'regularPrice','')::numeric;
       sale := nullif(entry->>'salePrice','')::numeric;
       IF entry ? 'regularPrice' AND regular IS NOT NULL AND regular <= 0 THEN
         RAISE EXCEPTION 'Giá bán riêng của biến thể phải lớn hơn 0';
       END IF;
       IF entry ? 'salePrice' AND sale IS NOT NULL
          AND (sale <= 0 OR promo IS NULL OR promo->>'type' <> 'FIXED_PRICE') THEN
         RAISE EXCEPTION 'Giá ưu đãi riêng chỉ hợp lệ với khuyến mãi giá cố định';
       END IF;
       UPDATE public.bien_the_san_pham
       SET gia_ban_rieng=CASE WHEN entry ? 'regularPrice' THEN regular ELSE gia_ban_rieng END,
           gia_khuyen_mai_rieng=CASE WHEN entry ? 'salePrice' THEN sale ELSE gia_khuyen_mai_rieng END
       WHERE ma_san_pham=id
         AND kich_co=entry->>'size'
         AND mau_sac=entry->>'color';
       IF NOT FOUND THEN
         RAISE EXCEPTION 'Không tìm thấy biến thể size/màu để cập nhật giá';
       END IF;
     END LOOP;
   END IF;

   IF p_du_lieu ? 'promotion' AND (promo IS NULL OR promo->>'type' <> 'FIXED_PRICE') THEN
     UPDATE public.bien_the_san_pham
     SET gia_khuyen_mai_rieng=NULL
     WHERE ma_san_pham=id AND gia_khuyen_mai_rieng IS NOT NULL;
   END IF;

   IF promo IS NOT NULL AND (p_du_lieu ? 'promotion' OR p_du_lieu ? 'variantPrices') THEN
     FOR vr IN
       SELECT * FROM public.bien_the_san_pham
       WHERE ma_san_pham=id AND trang_thai IS TRUE
     LOOP
       regular := coalesce(vr.gia_ban_rieng, amount);
       sale := public.gia_sau_khuyen_mai(
         regular,
         promo,
         vr.gia_khuyen_mai_rieng,
         coalesce(nullif(promo->>'startAt','')::timestamptz, statement_timestamp())
       );
     END LOOP;
   END IF;
$block$;
BEGIN
  SELECT pg_get_functiondef(
    'public.xu_ly_cua_hang(uuid,text,jsonb)'::regprocedure
  ) INTO function_definition;
  IF function_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy RPC public.xu_ly_cua_hang(uuid,text,jsonb)';
  END IF;

  IF position('khuyen_mai=promo' IN function_definition) > 0
     AND position('gia_khuyen_mai_rieng=CASE' IN function_definition) > 0 THEN
    NULL;
  ELSE
    IF position('p_du_lieu->''promotion''' IN function_definition) > 0
       OR position('gia_khuyen_mai_rieng' IN function_definition) > 0 THEN
      RAISE EXCEPTION 'RPC saveProduct chỉ hỗ trợ một phần khuyến mãi; cần kiểm tra thủ công';
    END IF;
    IF position(declaration_marker IN function_definition) = 0
       OR position(insertion_marker IN function_definition) = 0 THEN
      RAISE EXCEPTION 'RPC saveProduct không khớp phiên bản dự kiến để thêm lưu khuyến mãi';
    END IF;

    function_definition := replace(function_definition, declaration_marker, declaration_replacement);
    function_definition := replace(
      function_definition,
      insertion_marker,
      insertion_marker || E'\n' || promotion_block
    );
    EXECUTE function_definition;
  END IF;
END;
$promotion_save_migration$;

DO $invoice_migration$
DECLARE
  function_definition text;
  invoice_pattern text := '(?s)INSERT INTO public[.]hoa_don.*?RETURNING ma_hoa_don INTO v_invoice_id;';
  invoice_statement text;
  corrected_invoice text := $invoice$
  INSERT INTO public.hoa_don(
    so_hoa_don, ma_don_hang, ten_nguoi_mua, so_dien_thoai, dia_chi,
    tam_tinh, phi_van_chuyen, so_tien_giam, tong_tien, trang_thai
  )
  VALUES(
    'HD-' || replace(v_order_id::text, '-', ''), v_order_id, v_recipient, v_phone, v_address,
    v_subtotal, v_shipping, v_discount, v_total, 'TAM_TINH'
  )
  RETURNING ma_hoa_don INTO v_invoice_id;
$invoice$;
BEGIN
  SELECT pg_get_functiondef(
    'public.dat_hang_voi_uu_dai_gio_hang(uuid,jsonb)'::regprocedure
  ) INTO function_definition;
  IF function_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy RPC dat_hang_voi_uu_dai_gio_hang(uuid,jsonb)';
  END IF;

  invoice_statement := substring(function_definition FROM invoice_pattern);
  IF invoice_statement IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy INSERT hóa đơn trong RPC đặt hàng';
  END IF;
  IF position('so_tien_giam_ship' IN invoice_statement) > 0 THEN
    function_definition := regexp_replace(
      function_definition,
      invoice_pattern,
      corrected_invoice,
      ''
    );
    EXECUTE function_definition;
  END IF;
END;
$invoice_migration$;

NOTIFY pgrst, 'reload schema';
COMMIT;
