BEGIN;

DO $$
BEGIN
  IF NOT (
    SELECT relrowsecurity
    FROM pg_class
    WHERE oid = 'public.cau_hinh_giao_dien'::regclass
  ) THEN
    RAISE EXCEPTION 'Row Level Security phải được bật trên public.cau_hinh_giao_dien';
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM pg_policies
    WHERE schemaname = 'public'
      AND tablename = 'cau_hinh_giao_dien'
      AND policyname = 'quan_tri_cap_nhat_giao_dien'
      AND cmd = 'UPDATE'
  ) THEN
    RAISE EXCEPTION 'Thiếu policy UPDATE quan_tri_cap_nhat_giao_dien trên cau_hinh_giao_dien';
  END IF;
END;
$$;

REVOKE UPDATE ON TABLE public.cau_hinh_giao_dien FROM PUBLIC, anon, authenticated;
GRANT UPDATE (ten_chu_de, mau_nen, mau_chu_dao, mau_chu)
  ON TABLE public.cau_hinh_giao_dien TO authenticated;

COMMIT;
