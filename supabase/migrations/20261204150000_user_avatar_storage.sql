BEGIN;

SET LOCAL search_path = public, pg_catalog;

INSERT INTO storage.buckets(id, name, public, file_size_limit, allowed_mime_types)
VALUES (
  'avatars',
  'avatars',
  true,
  5242880,
  ARRAY['image/jpeg', 'image/png', 'image/webp']
)
ON CONFLICT (id) DO UPDATE
SET public = EXCLUDED.public,
    file_size_limit = EXCLUDED.file_size_limit,
    allowed_mime_types = EXCLUDED.allowed_mime_types;

DROP POLICY IF EXISTS "avatar_owner_upload" ON storage.objects;
CREATE POLICY "avatar_owner_upload"
ON storage.objects
FOR INSERT
TO authenticated
WITH CHECK (
  bucket_id = 'avatars'
  AND (storage.foldername(name))[1] = (SELECT auth.uid())::text
);

DO $migration$
DECLARE
  view_definition text;
  function_definition text;
  old_avatar_projection text := $old$'phone', so_dien_thoai, 'birthday'$old$;
  new_avatar_projection text := $new$'phone', so_dien_thoai, 'avatar', anh_dai_dien, 'birthday'$new$;
  old_profile_save text := $old$gioi_tinh=left(coalesce(p_du_lieu->>'gender',''),20)$old$;
  new_profile_save text := $new$gioi_tinh=left(coalesce(p_du_lieu->>'gender',''),20),anh_dai_dien=CASE WHEN coalesce(p_du_lieu->>'avatar','') <> '' THEN left(p_du_lieu->>'avatar',2048) ELSE anh_dai_dien END$new$;
BEGIN
  SELECT pg_get_viewdef('public.api_tai_khoan'::regclass, true)
  INTO view_definition;
  IF view_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy view public.api_tai_khoan';
  END IF;
  IF position(old_avatar_projection IN view_definition) > 0 THEN
    view_definition := replace(view_definition, old_avatar_projection, new_avatar_projection);
  ELSIF position('''avatar'', anh_dai_dien' IN view_definition) = 0 THEN
    RAISE EXCEPTION 'View api_tai_khoan không khớp cấu trúc hồ sơ; dừng migration để tránh ghi đè thay đổi khác';
  END IF;
  EXECUTE 'CREATE OR REPLACE VIEW public.api_tai_khoan AS '
    || rtrim(view_definition, ';');

  SELECT pg_get_functiondef('public.xu_ly_cua_hang(uuid,text,jsonb)'::regprocedure)
  INTO function_definition;
  IF function_definition IS NULL THEN
    RAISE EXCEPTION 'Không tìm thấy RPC public.xu_ly_cua_hang(uuid,text,jsonb)';
  END IF;
  IF position(old_profile_save IN function_definition) > 0 THEN
    function_definition := replace(function_definition, old_profile_save, new_profile_save);
  ELSIF position('anh_dai_dien=CASE WHEN coalesce(p_du_lieu->>''avatar''' IN function_definition) = 0 THEN
    RAISE EXCEPTION 'RPC saveProfile không khớp cấu trúc hồ sơ; dừng migration để tránh ghi đè thay đổi khác';
  END IF;
  EXECUTE function_definition;
END;
$migration$;

COMMIT;
