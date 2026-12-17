DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
    RAISE EXCEPTION 'Publication supabase_realtime không tồn tại. Kiểm tra cấu hình Realtime của Supabase.';
  END IF;

  IF to_regclass('public.yeu_cau_ho_tro') IS NULL
     OR to_regclass('public.tin_nhan_ho_tro') IS NULL THEN
    RAISE EXCEPTION 'Thiếu bảng yêu_cầu_hỗ_trợ hoặc tin_nhan_ho_tro trong schema public.';
  END IF;

  EXECUTE 'ALTER TABLE public.yeu_cau_ho_tro REPLICA IDENTITY FULL';
  EXECUTE 'ALTER TABLE public.tin_nhan_ho_tro REPLICA IDENTITY FULL';

  IF NOT EXISTS (
    SELECT 1 FROM pg_publication_tables
    WHERE pubname = 'supabase_realtime'
      AND schemaname = 'public'
      AND tablename = 'yeu_cau_ho_tro'
  ) THEN
    EXECUTE 'ALTER PUBLICATION supabase_realtime ADD TABLE public.yeu_cau_ho_tro';
  END IF;

  IF NOT EXISTS (
    SELECT 1 FROM pg_publication_tables
    WHERE pubname = 'supabase_realtime'
      AND schemaname = 'public'
      AND tablename = 'tin_nhan_ho_tro'
  ) THEN
    EXECUTE 'ALTER PUBLICATION supabase_realtime ADD TABLE public.tin_nhan_ho_tro';
  END IF;
END
$$;
