BEGIN;

DO $$
BEGIN
  IF NOT (
    SELECT relrowsecurity
    FROM pg_class
    WHERE oid = 'public.chu_de_giao_dien'::regclass
  ) THEN
    RAISE EXCEPTION 'Row Level Security phải được bật trên public.chu_de_giao_dien';
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM pg_policies
    WHERE schemaname = 'public'
      AND tablename = 'chu_de_giao_dien'
      AND cmd IN ('ALL', 'INSERT')
      AND (
        roles @> ARRAY['authenticated']::name[]
        OR roles @> ARRAY['public']::name[]
      )
  ) THEN
    RAISE EXCEPTION 'Thiếu policy RLS INSERT cho authenticated trên chu_de_giao_dien';
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM pg_policies
    WHERE schemaname = 'public'
      AND tablename = 'chu_de_giao_dien'
      AND cmd IN ('ALL', 'UPDATE')
      AND (
        roles @> ARRAY['authenticated']::name[]
        OR roles @> ARRAY['public']::name[]
      )
  ) THEN
    RAISE EXCEPTION 'Thiếu policy RLS UPDATE cho authenticated trên chu_de_giao_dien';
  END IF;
END;
$$;

REVOKE INSERT, UPDATE ON TABLE public.chu_de_giao_dien
  FROM PUBLIC, anon, authenticated;
REVOKE INSERT (ten_chu_de, mau_nen, mau_chu_dao, mau_chu, ma_quang_cao)
  ON TABLE public.chu_de_giao_dien FROM PUBLIC, anon, authenticated;
REVOKE UPDATE (ten_chu_de, mau_nen, mau_chu_dao, mau_chu, ma_quang_cao)
  ON TABLE public.chu_de_giao_dien FROM PUBLIC, anon, authenticated;

GRANT INSERT (ten_chu_de, mau_nen, mau_chu_dao, mau_chu, ma_quang_cao)
  ON TABLE public.chu_de_giao_dien TO authenticated;
GRANT UPDATE (ten_chu_de, mau_nen, mau_chu_dao, mau_chu, ma_quang_cao)
  ON TABLE public.chu_de_giao_dien TO authenticated;

COMMIT;
