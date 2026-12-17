-- Migration: Bổ sung cột duong_dan_video và seed dữ liệu banner Giáng sinh 3D 4K
ALTER TABLE public.anh_quang_cao ADD COLUMN IF NOT EXISTS duong_dan_video text;

-- Cập nhật hoặc chèn 3 banner Giáng sinh vào public.anh_quang_cao
-- Slide 1: Video Giáng sinh 3D 4K
INSERT INTO public.anh_quang_cao (id, tieu_de, mo_ta, duong_dan_anh, duong_dan_video, thu_tu, hoat_dong)
VALUES (
  'banner_video_christmas_01',
  'Bộ Sưu Tập Giáng Sinh 3D 4K',
  'Khám phá bộ sưu tập thời trang Giáng Sinh đỉnh cao 2026',
  'https://xiomtbvgxfpmbtumlpoy.supabase.co/storage/v1/object/public/video-banner/cover_christmas_red.jpg',
  'https://xiomtbvgxfpmbtumlpoy.supabase.co/storage/v1/object/public/video-banner/Christmas_Fashion_3D_4K.mp4',
  1,
  true
)
ON CONFLICT (id) DO UPDATE SET
  tieu_de = EXCLUDED.tieu_de,
  mo_ta = EXCLUDED.mo_ta,
  duong_dan_anh = EXCLUDED.duong_dan_anh,
  duong_dan_video = EXCLUDED.duong_dan_video,
  thu_tu = EXCLUDED.thu_tu,
  hoat_dong = EXCLUDED.hoat_dong;

-- Slide 2: Ưu đãi Giáng sinh (Ảnh nền đỏ)
INSERT INTO public.anh_quang_cao (id, tieu_de, mo_ta, duong_dan_anh, duong_dan_video, thu_tu, hoat_dong)
VALUES (
  'banner_image_christmas_02',
  'Ưu Đãi Giáng Sinh',
  'Giảm giá cực sốc lên tới 50% cho các mẫu trang phục đỏ lễ hội',
  'https://xiomtbvgxfpmbtumlpoy.supabase.co/storage/v1/object/public/video-banner/cover_christmas_red.jpg',
  NULL,
  2,
  true
)
ON CONFLICT (id) DO UPDATE SET
  tieu_de = EXCLUDED.tieu_de,
  mo_ta = EXCLUDED.mo_ta,
  duong_dan_anh = EXCLUDED.duong_dan_anh,
  duong_dan_video = EXCLUDED.duong_dan_video,
  thu_tu = EXCLUDED.thu_tu,
  hoat_dong = EXCLUDED.hoat_dong;

-- Slide 3: Quà tặng Giáng sinh (Ảnh nền kem)
INSERT INTO public.anh_quang_cao (id, tieu_de, mo_ta, duong_dan_anh, duong_dan_video, thu_tu, hoat_dong)
VALUES (
  'banner_image_christmas_03',
  'Quà Tặng Giáng Sinh',
  'Nhận ngay bộ quà tặng độc quyền cho mỗi đơn hàng từ 1.000.000đ',
  'https://xiomtbvgxfpmbtumlpoy.supabase.co/storage/v1/object/public/video-banner/cover_christmas_cream.jpg',
  NULL,
  3,
  true
)
ON CONFLICT (id) DO UPDATE SET
  tieu_de = EXCLUDED.tieu_de,
  mo_ta = EXCLUDED.mo_ta,
  duong_dan_anh = EXCLUDED.duong_dan_anh,
  duong_dan_video = EXCLUDED.duong_dan_video,
  thu_tu = EXCLUDED.thu_tu,
  hoat_dong = EXCLUDED.hoat_dong;
