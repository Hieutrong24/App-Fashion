-- Chỉ chạy trong Supabase SQL Editor với tư cách quản trị project.
-- 1) Đăng ký và xác minh email trong ứng dụng.
-- 2) Lấy UUID từ Authentication > Users hoặc public.tai_khoan.
-- 3) Thay CHUOI_UUID_CAN_THAY bằng UUID thật, KHÔNG chép mã này vào Android.
UPDATE public.tai_khoan
SET ma_vai_tro=2
WHERE ma_tai_khoan='CHUOI_UUID_CAN_THAY'::uuid AND trang_thai=true;
-- Nếu UPDATE 0 dòng, kiểm tra Auth đã tạo profile và UUID.
