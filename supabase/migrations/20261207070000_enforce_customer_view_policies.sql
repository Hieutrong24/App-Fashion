BEGIN;

ALTER VIEW public.api_tai_khoan SET (security_invoker = true);
ALTER VIEW public.api_don_hang SET (security_invoker = true);

REVOKE ALL ON public.api_tai_khoan, public.api_don_hang FROM PUBLIC, anon;
GRANT SELECT ON public.api_tai_khoan, public.api_don_hang TO authenticated, service_role;

NOTIFY pgrst, 'reload schema';
COMMIT;
