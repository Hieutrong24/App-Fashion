BEGIN;

ALTER TABLE public.lich_su_kho
  ADD COLUMN IF NOT EXISTS ngay_tao timestamp with time zone;

CREATE OR REPLACE FUNCTION public.gan_ngay_tao_bien_dong_kho()
RETURNS trigger
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $function$
BEGIN
  IF NEW.ngay_tao IS NULL THEN
    NEW.ngay_tao := statement_timestamp();
  END IF;
  RETURN NEW;
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.gan_ngay_tao_bien_dong_kho()
  FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS gan_ngay_tao_bien_dong_kho ON public.lich_su_kho;
CREATE TRIGGER gan_ngay_tao_bien_dong_kho
  BEFORE INSERT ON public.lich_su_kho
  FOR EACH ROW
  EXECUTE FUNCTION public.gan_ngay_tao_bien_dong_kho();

CREATE OR REPLACE FUNCTION public.bao_cao_bien_dong_kho(
  p_nguoi_dung uuid,
  p_bat_dau_ms bigint,
  p_ket_thuc_ms bigint
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $function$
DECLARE
  start_at timestamp with time zone;
  end_at timestamp with time zone;
  daily jsonb;
  has_inbound boolean;
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM public.tai_khoan
    WHERE ma_tai_khoan = p_nguoi_dung
      AND ma_vai_tro = 2
      AND trang_thai IS TRUE
  ) THEN
    RAISE EXCEPTION 'Không có quyền quản trị';
  END IF;
  IF p_bat_dau_ms IS NULL OR p_ket_thuc_ms IS NULL OR p_ket_thuc_ms <= p_bat_dau_ms THEN
    RAISE EXCEPTION 'Khoảng ngày báo cáo kho không hợp lệ';
  END IF;

  start_at := to_timestamp(p_bat_dau_ms::numeric / 1000);
  end_at := to_timestamp(p_ket_thuc_ms::numeric / 1000);

  SELECT coalesce(jsonb_object_agg(day::text,
      jsonb_build_object('NHAP', nhap, 'XUAT', xuat, 'HOAN', hoan)), '{}'::jsonb)
    INTO daily
    FROM (
      SELECT (ngay_tao AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS day,
        sum(CASE WHEN loai_bien_dong = 'NHAP' THEN abs(so_luong_thay_doi) ELSE 0 END)::bigint AS nhap,
        sum(CASE WHEN loai_bien_dong = 'XUAT' THEN abs(so_luong_thay_doi) ELSE 0 END)::bigint AS xuat,
        sum(CASE WHEN loai_bien_dong = 'HOAN' THEN abs(so_luong_thay_doi) ELSE 0 END)::bigint AS hoan
      FROM public.lich_su_kho
      WHERE ngay_tao >= start_at AND ngay_tao < end_at
        AND loai_bien_dong IN ('NHAP', 'XUAT', 'HOAN')
      GROUP BY 1
    ) movements;

  SELECT EXISTS (
    SELECT 1 FROM public.lich_su_kho
    WHERE ngay_tao >= start_at AND ngay_tao < end_at
      AND loai_bien_dong = 'NHAP'
  ) INTO has_inbound;

  RETURN jsonb_build_object('days', daily, 'hasInbound', has_inbound);
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.bao_cao_bien_dong_kho(uuid,bigint,bigint)
  FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.bao_cao_bien_dong_kho(uuid,bigint,bigint)
  TO service_role;

NOTIFY pgrst, 'reload schema';

COMMIT;
