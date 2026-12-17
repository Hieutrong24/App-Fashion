-- Public catalog photos with administrator-only upload. Supabase Free storage quota applies.
INSERT INTO storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
 VALUES('anh-thoi-trang','anh-thoi-trang',true,5242880,ARRAY['image/jpeg','image/png','image/webp'])
 ON CONFLICT(id) DO UPDATE SET file_size_limit=excluded.file_size_limit,allowed_mime_types=excluded.allowed_mime_types;
CREATE POLICY "quan_tri_tai_anh_thoi_trang" ON storage.objects FOR INSERT TO authenticated
 WITH CHECK(bucket_id='anh-thoi-trang' AND (SELECT rieng_tu.la_quan_tri()));
CREATE POLICY "quan_tri_sua_anh_thoi_trang" ON storage.objects FOR UPDATE TO authenticated
 USING(bucket_id='anh-thoi-trang' AND (SELECT rieng_tu.la_quan_tri()))
 WITH CHECK(bucket_id='anh-thoi-trang' AND (SELECT rieng_tu.la_quan_tri()));
CREATE POLICY "quan_tri_xoa_anh_thoi_trang" ON storage.objects FOR DELETE TO authenticated
 USING(bucket_id='anh-thoi-trang' AND (SELECT rieng_tu.la_quan_tri()));
