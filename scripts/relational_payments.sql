-- VNPay payment functions: protected RPC for trusted server only.

CREATE OR REPLACE FUNCTION public.tao_yeu_cau_vnpay(p_nguoi_dung uuid, p_don_hang uuid, p_ma_yeu_cau text)
RETURNS jsonb LANGUAGE plpgsql SECURITY INVOKER SET search_path='' AS $BODY$
DECLARE
  d public.don_hang%ROWTYPE;
  t public.thanh_toan%ROWTYPE;
  g public.giao_dich_thanh_toan%ROWTYPE;
BEGIN
  IF p_ma_yeu_cau !~ '^[A-Za-z0-9-]{12,80}$' THEN
    RAISE EXCEPTION 'Mã tham chiếu không hợp lệ';
  END IF;

  -- 1. Lock don_hang first
  SELECT * INTO d FROM public.don_hang WHERE ma_don_hang = p_don_hang FOR UPDATE;
  IF NOT FOUND OR d.ma_tai_khoan <> p_nguoi_dung OR d.phuong_thuc_thanh_toan <> 'VNPAY' OR d.trang_thai_don <> 'CHO_XAC_NHAN' OR d.trang_thai_thanh_toan = 'DA_THANH_TOAN' THEN
    RAISE EXCEPTION 'Đơn hàng không đủ điều kiện thanh toán VNPay';
  END IF;

  -- 2. Lock thanh_toan second
  SELECT * INTO t FROM public.thanh_toan WHERE ma_don_hang = d.ma_don_hang AND phuong_thuc = 'VNPAY' FOR UPDATE;
  IF NOT FOUND THEN
    RAISE EXCEPTION 'Không tìm thấy thông tin thanh toán cho đơn hàng';
  END IF;

  -- 3. Check for existing active attempt created within 15 minutes
  SELECT * INTO g FROM public.giao_dich_thanh_toan
    WHERE ma_thanh_toan = t.ma_thanh_toan
      AND trang_thai = 'CHO_THANH_TOAN'
      AND ngay_tao > now() - interval '15 minutes'
    ORDER BY ngay_tao DESC LIMIT 1 FOR UPDATE;

  IF FOUND THEN
    RETURN jsonb_build_object(
      'amount', t.so_tien,
      'orderId', d.ma_don_hang,
      'reference', g.ma_yeu_cau,
      'createdAt', g.ngay_tao
    );
  END IF;

  -- Mark expired attempts as THAT_BAI
  UPDATE public.giao_dich_thanh_toan
    SET trang_thai = 'THAT_BAI', ghi_chu = 'Hết hạn thanh toán (15 phút)'
    WHERE ma_thanh_toan = t.ma_thanh_toan AND trang_thai = 'CHO_THANH_TOAN';

  -- Create new payment attempt
  INSERT INTO public.giao_dich_thanh_toan(ma_thanh_toan, ma_yeu_cau, ten_cong_thanh_toan, so_tien, trang_thai)
    VALUES(t.ma_thanh_toan, p_ma_yeu_cau, 'VNPAY', t.so_tien, 'CHO_THANH_TOAN');

  UPDATE public.don_hang SET trang_thai_thanh_toan = 'CHO_THANH_TOAN' WHERE ma_don_hang = d.ma_don_hang;

  RETURN jsonb_build_object(
    'amount', t.so_tien,
    'orderId', d.ma_don_hang,
    'reference', p_ma_yeu_cau,
    'createdAt', now()
  );
END $BODY$;

REVOKE EXECUTE ON FUNCTION public.tao_yeu_cau_vnpay(uuid, uuid, text) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.tao_yeu_cau_vnpay(uuid, uuid, text) TO service_role;


CREATE OR REPLACE FUNCTION public.xac_nhan_vnpay(
  p_ma_yeu_cau text,
  p_so_tien_vnp numeric,
  p_thanh_cong boolean,
  p_ma_giao_dich text,
  p_ma_ket_qua text
)
RETURNS jsonb LANGUAGE plpgsql SECURITY INVOKER SET search_path='' AS $BODY$
DECLARE
  g public.giao_dich_thanh_toan%ROWTYPE;
  t public.thanh_toan%ROWTYPE;
  d public.don_hang%ROWTYPE;
BEGIN
  -- Find transaction without locking first to get order references
  SELECT * INTO g FROM public.giao_dich_thanh_toan WHERE ma_yeu_cau = p_ma_yeu_cau;
  IF NOT FOUND THEN
    RETURN jsonb_build_object('RspCode', '01', 'Message', 'Order not found');
  END IF;

  -- 1. Lock don_hang first (Maintain strict lock hierarchy: don_hang -> thanh_toan -> giao_dich_thanh_toan)
  SELECT t_sub.ma_don_hang INTO d.ma_don_hang FROM public.thanh_toan t_sub WHERE t_sub.ma_thanh_toan = g.ma_thanh_toan;
  SELECT * INTO d FROM public.don_hang WHERE ma_don_hang = d.ma_don_hang FOR UPDATE;

  -- 2. Lock thanh_toan second
  SELECT * INTO t FROM public.thanh_toan WHERE ma_thanh_toan = g.ma_thanh_toan FOR UPDATE;

  -- 3. Lock giao_dich_thanh_toan third
  SELECT * INTO g FROM public.giao_dich_thanh_toan WHERE ma_giao_dich = g.ma_giao_dich FOR UPDATE;

  -- Amount verification (vnp_Amount = amount * 100)
  IF p_so_tien_vnp <> g.so_tien * 100 OR p_so_tien_vnp <> t.so_tien * 100 THEN
    RETURN jsonb_build_object('RspCode', '04', 'Message', 'Invalid amount');
  END IF;

  -- Duplicate transaction check
  IF g.trang_thai IN ('THANH_CONG', 'THAT_BAI') THEN
    RETURN jsonb_build_object('RspCode', '00', 'Message', 'Already processed');
  END IF;

  IF d.trang_thai_don = 'DA_HUY' THEN
    RETURN jsonb_build_object('RspCode', '02', 'Message', 'Order cancelled - manual reconciliation');
  END IF;

  IF t.trang_thai = 'THANH_CONG' THEN
    RETURN jsonb_build_object('RspCode', '00', 'Message', 'Already paid');
  END IF;

  -- Update transaction
  UPDATE public.giao_dich_thanh_toan
    SET trang_thai = CASE WHEN p_thanh_cong THEN 'THANH_CONG' ELSE 'THAT_BAI' END,
        ma_giao_dich_cong = left(coalesce(p_ma_giao_dich, ''), 150),
        ma_ket_qua = left(coalesce(p_ma_ket_qua, ''), 50),
        da_xac_thuc = true,
        ngay_phan_hoi = now()
    WHERE ma_giao_dich = g.ma_giao_dich;

  -- Update payment & order
  UPDATE public.thanh_toan
    SET trang_thai = CASE WHEN p_thanh_cong THEN 'THANH_CONG' ELSE 'THAT_BAI' END,
        ngay_thanh_toan = CASE WHEN p_thanh_cong THEN now() ELSE ngay_thanh_toan END
    WHERE ma_thanh_toan = t.ma_thanh_toan;

  UPDATE public.don_hang
    SET trang_thai_thanh_toan = CASE WHEN p_thanh_cong THEN 'DA_THANH_TOAN' ELSE 'THAT_BAI' END
    WHERE ma_don_hang = d.ma_don_hang;

  INSERT INTO public.thong_bao(ma_tai_khoan, tieu_de, noi_dung, loai_thong_bao, ma_don_hang)
    VALUES(d.ma_tai_khoan, 'Kết quả thanh toán', CASE WHEN p_thanh_cong THEN 'Thanh toán VNPay thành công' ELSE 'Thanh toán VNPay không thành công' END, 'THANH_TOAN', d.ma_don_hang);

  RETURN jsonb_build_object('RspCode', '00', 'Message', 'Confirm Success');
END $BODY$;

REVOKE EXECUTE ON FUNCTION public.xac_nhan_vnpay(text, numeric, boolean, text, text) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.xac_nhan_vnpay(text, numeric, boolean, text, text) TO service_role;
