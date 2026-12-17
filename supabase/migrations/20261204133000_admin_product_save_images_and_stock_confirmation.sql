BEGIN;

DO $migration$
DECLARE
  function_definition text;
  old_price_stock text := $old$
   amount:=round(coalesce((p_du_lieu->>'price')::numeric,0)); inventory:=coalesce((p_du_lieu->>'stock')::integer,0);
$old$;
  new_price_stock text := $new$
   amount:=round(coalesce(nullif(p_du_lieu->>'price','')::numeric,
      nullif(p_du_lieu->>'regularPrice','')::numeric,0));
   inventory:=coalesce(nullif(p_du_lieu->>'stock','')::integer,
      (SELECT coalesce(sum(so_luong_ton),0)::integer FROM public.bien_the_san_pham WHERE ma_san_pham=id),0);
$new$;
  old_list_price text := $old$
round(coalesce((p_du_lieu->>'listPrice')::numeric,amount))
$old$;
  new_list_price text := $new$
round(coalesce(nullif(p_du_lieu->>'listPrice','')::numeric,nullif(p_du_lieu->>'regularPrice','')::numeric,amount))
$new$;
  old_variant_creation text := $old$
   FOREACH sz IN ARRAY sizes LOOP FOREACH col IN ARRAY colors LOOP
     INSERT INTO public.bien_the_san_pham(ma_san_pham,ma_hang_hoa,kich_co,mau_sac,so_luong_ton)
       VALUES(id,'SKU-'||replace(id::text,'-','')||'-'||md5(sz||':'||col),btrim(sz),btrim(col),0)
       ON CONFLICT(ma_san_pham,kich_co,mau_sac) DO NOTHING;
   END LOOP; END LOOP;
$old$;
  new_variant_creation text := $new$
   IF NOT (p_du_lieu ? 'stockAddition') THEN
     FOREACH sz IN ARRAY sizes LOOP FOREACH col IN ARRAY colors LOOP
       INSERT INTO public.bien_the_san_pham(ma_san_pham,ma_hang_hoa,kich_co,mau_sac,so_luong_ton)
         VALUES(id,'SKU-'||replace(id::text,'-','')||'-'||md5(sz||':'||col),btrim(sz),btrim(col),0)
         ON CONFLICT(ma_san_pham,kich_co,mau_sac) DO NOTHING;
     END LOOP; END LOOP;
   END IF;
$new$;
  old_image_save text := $old$
   IF img<>'' THEN
      IF img NOT LIKE 'https://%' THEN RAISE EXCEPTION 'Ảnh phải dùng HTTPS'; END IF;
      INSERT INTO public.hinh_anh_san_pham(ma_san_pham,duong_dan_anh,la_anh_chinh) VALUES(id,img,true)
      ON CONFLICT DO NOTHING;
   END IF;
$old$;
  new_image_save text := $new$
   IF img<>'' THEN
      IF img NOT LIKE 'https://%' THEN RAISE EXCEPTION 'Ảnh phải dùng HTTPS'; END IF;
      UPDATE public.hinh_anh_san_pham SET la_anh_chinh=false
       WHERE ma_san_pham=id AND la_anh_chinh IS TRUE;
      UPDATE public.hinh_anh_san_pham SET la_anh_chinh=true
       WHERE ma_san_pham=id AND duong_dan_anh=img;
      IF NOT FOUND THEN
        INSERT INTO public.hinh_anh_san_pham(ma_san_pham,duong_dan_anh,la_anh_chinh)
         VALUES(id,img,true);
      END IF;
   END IF;
$new$;
  old_save_return text := $old$
   END IF;
   RETURN jsonb_build_object('id',id);
 ELSIF p_hanh_dong='saveVoucher' THEN
$old$;
  new_save_return text := $new$
   END IF;
   IF p_du_lieu ? 'stockAddition' THEN
     SELECT * INTO vr FROM public.bien_the_san_pham WHERE ma_bien_the=variant;
     SELECT coalesce(sum(so_luong_ton),0)::integer INTO inventory
       FROM public.bien_the_san_pham WHERE ma_san_pham=id;
     RETURN jsonb_build_object(
       'id',id,
       'stockAddition',delta,
       'variantStock',jsonb_build_object('size',vr.kich_co,'color',vr.mau_sac,'stock',vr.so_luong_ton),
       'stock',inventory
     );
   END IF;
   RETURN jsonb_build_object('id',id);
 ELSIF p_hanh_dong='saveVoucher' THEN
$new$;
BEGIN
  SELECT pg_get_functiondef('public.xu_ly_cua_hang(uuid,text,jsonb)'::regprocedure)
    INTO function_definition;
  IF function_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy RPC public.xu_ly_cua_hang(uuid,text,jsonb)';
  END IF;

  IF position(old_price_stock IN function_definition) > 0 THEN
    function_definition := replace(function_definition, old_price_stock, new_price_stock);
  ELSIF position('nullif(p_du_lieu->>''regularPrice'','''')::numeric' IN function_definition) = 0 THEN
    RAISE EXCEPTION 'RPC saveProduct không khớp phần giá/tồn; dừng migration để tránh ghi đè thay đổi khác';
  END IF;

  IF position(old_list_price IN function_definition) > 0 THEN
    function_definition := replace(function_definition, old_list_price, new_list_price);
  ELSIF position('nullif(p_du_lieu->>''regularPrice'','''')::numeric,amount' IN function_definition) = 0 THEN
    RAISE EXCEPTION 'RPC saveProduct không khớp phần giá niêm yết; dừng migration để tránh ghi đè thay đổi khác';
  END IF;

  IF position(old_variant_creation IN function_definition) > 0 THEN
    function_definition := replace(function_definition, old_variant_creation, new_variant_creation);
  ELSIF position('IF NOT (p_du_lieu ? ''stockAddition'') THEN' IN function_definition) = 0 THEN
    RAISE EXCEPTION 'RPC saveProduct không khớp phần tạo biến thể; dừng migration để tránh ghi đè thay đổi khác';
  END IF;

  IF position(old_image_save IN function_definition) > 0 THEN
    function_definition := replace(function_definition, old_image_save, new_image_save);
  ELSIF position('UPDATE public.hinh_anh_san_pham SET la_anh_chinh=false' IN function_definition) = 0 THEN
    RAISE EXCEPTION 'RPC saveProduct không khớp phần lưu ảnh chính; dừng migration để tránh ghi đè thay đổi khác';
  END IF;

  IF position('variantStock' IN function_definition) = 0 THEN
    IF position(old_save_return IN function_definition) = 0 THEN
      RAISE EXCEPTION 'RPC saveProduct không khớp phần trả kết quả; dừng migration để tránh ghi đè thay đổi khác';
    END IF;
    function_definition := replace(function_definition, old_save_return, new_save_return);
  END IF;

  EXECUTE function_definition;
END;
$migration$;

COMMIT;
