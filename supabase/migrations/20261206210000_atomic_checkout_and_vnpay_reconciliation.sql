BEGIN;

CREATE OR REPLACE FUNCTION public.dat_hang_va_cap_nhat_gio(p_nguoi_dung uuid, p_du_lieu jsonb)
RETURNS jsonb
LANGUAGE plpgsql
SET search_path = ''
AS $function$
DECLARE
  v_request text := p_du_lieu->>'requestId';
  v_expected_revision bigint := (p_du_lieu->>'cartRevision')::bigint;
  v_cart public.gio_hang%ROWTYPE;
  v_order_id uuid;
  v_result jsonb;
  v_line jsonb;
  v_detail public.chi_tiet_gio_hang%ROWTYPE;
  v_quantity integer;
  v_items jsonb;
BEGIN
  IF v_request IS NULL OR v_request !~ '^[a-zA-Z0-9-]{8,80}$' OR v_expected_revision IS NULL THEN
    RAISE EXCEPTION 'Thiếu mã yêu cầu hoặc phiên bản giỏ hàng';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM public.tai_khoan WHERE ma_tai_khoan = p_nguoi_dung AND trang_thai IS TRUE) THEN
    RAISE EXCEPTION 'Tài khoản chưa khởi tạo hoặc bị khóa';
  END IF;

  SELECT * INTO v_cart FROM public.gio_hang WHERE ma_tai_khoan = p_nguoi_dung FOR UPDATE;
  IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy giỏ hàng'; END IF;
  SELECT ma_don_hang INTO v_order_id FROM public.don_hang
  WHERE ma_tai_khoan = p_nguoi_dung AND so_don_hang = 'BT-' || left(v_request, 24);

  IF v_order_id IS NULL THEN
    IF (p_du_lieu->>'paymentUnavailable')::boolean IS TRUE THEN
      RAISE EXCEPTION 'VNPay chưa bật. Vui lòng dùng COD.';
    END IF;
    IF v_cart.phien_ban <> v_expected_revision THEN
      RAISE EXCEPTION USING ERRCODE = 'P4090',
        MESSAGE = 'Giỏ hàng đã thay đổi trên thiết bị khác. Hãy tải lại giỏ hàng.';
    END IF;
    IF jsonb_typeof(p_du_lieu->'items') IS DISTINCT FROM 'array' THEN
      RAISE EXCEPTION 'Danh sách sản phẩm thanh toán không hợp lệ';
    END IF;
    FOR v_line IN SELECT value FROM jsonb_array_elements(p_du_lieu->'items') LOOP
      v_quantity := (v_line->>'quantity')::integer;
      SELECT c.* INTO v_detail FROM public.chi_tiet_gio_hang AS c
      JOIN public.bien_the_san_pham AS b ON b.ma_bien_the = c.ma_bien_the
      WHERE c.ma_gio_hang = v_cart.ma_gio_hang
        AND b.ma_san_pham = (v_line->>'productId')::uuid
        AND b.kich_co = btrim(v_line->>'size') AND b.mau_sac = btrim(v_line->>'color');
      IF NOT FOUND OR v_quantity IS NULL OR v_quantity < 1 OR v_detail.so_luong < v_quantity THEN
        RAISE EXCEPTION USING ERRCODE = 'P4090',
          MESSAGE = 'Số lượng trong giỏ đã thay đổi. Vui lòng tải lại giỏ hàng.';
      END IF;
    END LOOP;

    v_result := public.dat_hang_voi_uu_dai_gio_hang(p_nguoi_dung, p_du_lieu);
    IF coalesce((v_result->>'requiresConfirmation')::boolean, false) THEN RETURN v_result; END IF;
    IF v_result->>'orderId' IS NULL THEN RAISE EXCEPTION 'Không tạo được đơn hàng'; END IF;

    FOR v_line IN SELECT value FROM jsonb_array_elements(p_du_lieu->'items') LOOP
      v_quantity := (v_line->>'quantity')::integer;
      SELECT c.* INTO STRICT v_detail FROM public.chi_tiet_gio_hang AS c
      JOIN public.bien_the_san_pham AS b ON b.ma_bien_the = c.ma_bien_the
      WHERE c.ma_gio_hang = v_cart.ma_gio_hang
        AND b.ma_san_pham = (v_line->>'productId')::uuid
        AND b.kich_co = btrim(v_line->>'size') AND b.mau_sac = btrim(v_line->>'color');
      IF v_detail.so_luong = v_quantity THEN
        DELETE FROM public.chi_tiet_gio_hang WHERE ma_chi_tiet_gio_hang = v_detail.ma_chi_tiet_gio_hang;
      ELSE
        UPDATE public.chi_tiet_gio_hang SET so_luong = so_luong - v_quantity
        WHERE ma_chi_tiet_gio_hang = v_detail.ma_chi_tiet_gio_hang;
      END IF;
    END LOOP;
    UPDATE public.gio_hang SET phien_ban = phien_ban + 1
    WHERE ma_gio_hang = v_cart.ma_gio_hang RETURNING * INTO v_cart;
  ELSE
    v_result := jsonb_build_object('orderId', v_order_id, 'requiresConfirmation', false);
  END IF;

  SELECT coalesce(jsonb_agg(a.data ORDER BY c.ngay_them, c.ma_chi_tiet_gio_hang), '[]'::jsonb)
  INTO v_items
  FROM public.chi_tiet_gio_hang AS c
  JOIN public.api_chi_tiet_gio_hang AS a ON a.id = c.ma_chi_tiet_gio_hang::text
  WHERE c.ma_gio_hang = v_cart.ma_gio_hang;
  RETURN v_result || jsonb_build_object('cartRevision', v_cart.phien_ban, 'cartItems', v_items);
END;
$function$;

CREATE TABLE IF NOT EXISTS rieng_tu.doi_soat_vnpay (
  ma_giao_dich uuid PRIMARY KEY REFERENCES public.giao_dich_thanh_toan(ma_giao_dich),
  ma_don_hang uuid NOT NULL REFERENCES public.don_hang(ma_don_hang),
  ly_do text NOT NULL CHECK (ly_do IN ('DA_HUY', 'TRUNG_THANH_TOAN', 'HUY_DON')),
  ngay_tao timestamptz NOT NULL DEFAULT now(),
  ma_hoan_tien text UNIQUE,
  ngay_hoan_tien timestamptz,
  nguoi_xac_nhan uuid REFERENCES public.tai_khoan(ma_tai_khoan)
);
ALTER TABLE rieng_tu.doi_soat_vnpay ENABLE ROW LEVEL SECURITY;
CREATE INDEX IF NOT EXISTS doi_soat_vnpay_don_hang_idx ON rieng_tu.doi_soat_vnpay (ma_don_hang);

CREATE OR REPLACE FUNCTION public.xac_nhan_vnpay(
  p_ma_yeu_cau text, p_so_tien_vnp numeric, p_thanh_cong boolean,
  p_ma_giao_dich text, p_ma_ket_qua text
)
RETURNS jsonb LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $function$
DECLARE
  g public.giao_dich_thanh_toan%ROWTYPE;
  t public.thanh_toan%ROWTYPE;
  d public.don_hang%ROWTYPE;
  v_order_id uuid;
  v_reason text;
BEGIN
  SELECT * INTO g FROM public.giao_dich_thanh_toan
  WHERE ma_yeu_cau = p_ma_yeu_cau AND ten_cong_thanh_toan = 'VNPAY';
  IF NOT FOUND THEN RETURN jsonb_build_object('RspCode', '01', 'Message', 'Order not found'); END IF;
  SELECT ma_don_hang INTO v_order_id FROM public.thanh_toan WHERE ma_thanh_toan = g.ma_thanh_toan;
  SELECT * INTO d FROM public.don_hang WHERE ma_don_hang = v_order_id FOR UPDATE;
  SELECT * INTO t FROM public.thanh_toan WHERE ma_thanh_toan = g.ma_thanh_toan FOR UPDATE;
  SELECT * INTO g FROM public.giao_dich_thanh_toan WHERE ma_giao_dich = g.ma_giao_dich FOR UPDATE;

  IF p_so_tien_vnp IS DISTINCT FROM g.so_tien * 100 OR p_so_tien_vnp IS DISTINCT FROM t.so_tien * 100 THEN
    RETURN jsonb_build_object('RspCode', '04', 'Message', 'Invalid amount');
  END IF;
  IF g.trang_thai = 'THANH_CONG' OR (g.da_xac_thuc IS TRUE AND p_thanh_cong IS NOT TRUE) THEN
    RETURN jsonb_build_object('RspCode', '00', 'Message', 'Already processed');
  END IF;
  IF p_thanh_cong IS TRUE AND nullif(btrim(p_ma_giao_dich), '') IS NULL THEN
    RETURN jsonb_build_object('RspCode', '99', 'Message', 'Missing transaction reference');
  END IF;
  IF p_thanh_cong IS TRUE AND EXISTS (
    SELECT 1 FROM public.giao_dich_thanh_toan AS confirmed
    WHERE confirmed.ma_thanh_toan = t.ma_thanh_toan
      AND confirmed.trang_thai = 'THANH_CONG'
      AND confirmed.ma_giao_dich_cong = left(btrim(p_ma_giao_dich), 150)
  ) THEN RETURN jsonb_build_object('RspCode', '00', 'Message', 'Already processed'); END IF;

  UPDATE public.giao_dich_thanh_toan
  SET trang_thai = CASE WHEN p_thanh_cong IS TRUE THEN 'THANH_CONG' ELSE 'THAT_BAI' END,
      ma_giao_dich_cong = left(btrim(coalesce(p_ma_giao_dich, '')), 150),
      ma_ket_qua = left(coalesce(p_ma_ket_qua, ''), 50),
      da_xac_thuc = true, ngay_phan_hoi = now()
  WHERE ma_giao_dich = g.ma_giao_dich;

  IF p_thanh_cong IS TRUE AND (d.trang_thai_don = 'DA_HUY' OR t.trang_thai IN ('THANH_CONG', 'DA_HOAN_TIEN')) THEN
    v_reason := CASE WHEN d.trang_thai_don = 'DA_HUY' THEN 'DA_HUY' ELSE 'TRUNG_THANH_TOAN' END;
    INSERT INTO rieng_tu.doi_soat_vnpay(ma_giao_dich, ma_don_hang, ly_do)
    VALUES (g.ma_giao_dich, d.ma_don_hang, v_reason)
    ON CONFLICT (ma_giao_dich) DO NOTHING;
    INSERT INTO public.thong_bao(ma_tai_khoan, tieu_de, noi_dung, loai_thong_bao, ma_don_hang)
    VALUES (d.ma_tai_khoan, 'Đang đối soát VNPay', 'Đã ghi nhận giao dịch và chuyển sang đối soát.', 'THANH_TOAN', d.ma_don_hang);
    INSERT INTO public.thong_bao(ma_tai_khoan, tieu_de, noi_dung, loai_thong_bao, ma_don_hang)
    SELECT ma_tai_khoan, 'Có giao dịch VNPay cần đối soát', 'Mở chi tiết đơn để kiểm tra giao dịch và khoản hoàn tiền.',
      'THANH_TOAN', d.ma_don_hang
    FROM public.tai_khoan WHERE ma_vai_tro = 2 AND trang_thai IS TRUE AND ma_tai_khoan <> d.ma_tai_khoan;
    RETURN jsonb_build_object('RspCode', '00', 'Message', 'Recorded for reconciliation');
  END IF;
  IF d.trang_thai_don = 'DA_HUY' OR t.trang_thai IN ('THANH_CONG', 'DA_HOAN_TIEN') THEN
    RETURN jsonb_build_object('RspCode', '00', 'Message', 'Callback recorded');
  END IF;

  UPDATE public.thanh_toan
  SET trang_thai = CASE WHEN p_thanh_cong IS TRUE THEN 'THANH_CONG' ELSE 'THAT_BAI' END,
      ngay_thanh_toan = CASE WHEN p_thanh_cong IS TRUE THEN now() ELSE ngay_thanh_toan END,
      ma_tham_chieu = CASE WHEN p_thanh_cong IS TRUE THEN g.ma_yeu_cau ELSE ma_tham_chieu END
  WHERE ma_thanh_toan = t.ma_thanh_toan;
  UPDATE public.don_hang
  SET trang_thai_thanh_toan = CASE WHEN p_thanh_cong IS TRUE THEN 'DA_THANH_TOAN' ELSE 'THAT_BAI' END
  WHERE ma_don_hang = d.ma_don_hang;
  INSERT INTO public.thong_bao(ma_tai_khoan, tieu_de, noi_dung, loai_thong_bao, ma_don_hang)
  VALUES (d.ma_tai_khoan, 'Kết quả thanh toán',
    CASE WHEN p_thanh_cong IS TRUE THEN 'Thanh toán VNPay thành công' ELSE 'Thanh toán VNPay không thành công' END,
    'THANH_TOAN', d.ma_don_hang);
  RETURN jsonb_build_object('RspCode', '00', 'Message', 'Confirm Success');
END;
$function$;

CREATE OR REPLACE FUNCTION rieng_tu.giu_trang_thai_don_cho_hoan_tien()
RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $function$
BEGIN
  IF NEW.trang_thai_don IS DISTINCT FROM OLD.trang_thai_don AND EXISTS (
    SELECT 1 FROM rieng_tu.doi_soat_vnpay
    WHERE ma_don_hang = OLD.ma_don_hang AND ly_do = 'HUY_DON' AND ngay_hoan_tien IS NULL
  ) THEN RAISE EXCEPTION 'Đơn đang chờ hoàn tiền. Vui lòng xử lý đối soát trước.'; END IF;
  RETURN NEW;
END;
$function$;
DROP TRIGGER IF EXISTS giu_trang_thai_don_cho_hoan_tien ON public.don_hang;
CREATE TRIGGER giu_trang_thai_don_cho_hoan_tien
BEFORE UPDATE OF trang_thai_don ON public.don_hang
FOR EACH ROW EXECUTE FUNCTION rieng_tu.giu_trang_thai_don_cho_hoan_tien();

CREATE OR REPLACE FUNCTION public.quan_ly_doi_soat_vnpay(
  p_nguoi_dung uuid, p_hanh_dong text, p_du_lieu jsonb
)
RETURNS jsonb LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $function$
DECLARE
  d public.don_hang%ROWTYPE;
  v_transaction uuid;
  v_can_request boolean;
  v_refund text;
  v_row rieng_tu.doi_soat_vnpay%ROWTYPE;
  v_rows jsonb;
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM public.tai_khoan WHERE ma_tai_khoan = p_nguoi_dung AND ma_vai_tro = 2 AND trang_thai IS TRUE
  ) THEN RAISE EXCEPTION 'Không có quyền quản trị'; END IF;
  SELECT * INTO d FROM public.don_hang
  WHERE ma_don_hang = (p_du_lieu->>'orderId')::uuid AND phuong_thuc_thanh_toan = 'VNPAY' FOR UPDATE;
  IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy đơn VNPay'; END IF;

  SELECT g.ma_giao_dich INTO v_transaction
  FROM public.thanh_toan t JOIN public.giao_dich_thanh_toan g USING (ma_thanh_toan)
  WHERE t.ma_don_hang = d.ma_don_hang AND g.ten_cong_thanh_toan = 'VNPAY'
    AND g.trang_thai = 'THANH_CONG' AND g.da_xac_thuc IS TRUE
  ORDER BY (g.ma_yeu_cau = t.ma_tham_chieu) DESC NULLS LAST, g.ngay_phan_hoi, g.ma_giao_dich LIMIT 1;
  v_can_request := d.trang_thai_thanh_toan = 'DA_THANH_TOAN'
    AND d.trang_thai_don IN ('CHO_XAC_NHAN', 'DANG_XU_LY') AND v_transaction IS NOT NULL;

  IF p_hanh_dong = 'requestPaymentRefund' THEN
    IF NOT v_can_request THEN RAISE EXCEPTION 'Đơn hàng không đủ điều kiện hủy và hoàn tiền'; END IF;
    INSERT INTO rieng_tu.doi_soat_vnpay(ma_giao_dich, ma_don_hang, ly_do)
    VALUES (v_transaction, d.ma_don_hang, 'HUY_DON') ON CONFLICT (ma_giao_dich) DO NOTHING;
  ELSIF p_hanh_dong = 'confirmPaymentRefund' THEN
    v_refund := upper(btrim(coalesce(p_du_lieu->>'refundReference', '')));
    IF length(v_refund) NOT BETWEEN 1 AND 150 THEN RAISE EXCEPTION 'Vui lòng nhập mã giao dịch hoàn tiền hợp lệ'; END IF;
    SELECT * INTO v_row FROM rieng_tu.doi_soat_vnpay
    WHERE ma_don_hang = d.ma_don_hang AND ma_giao_dich = (p_du_lieu->>'transactionId')::uuid FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Không tìm thấy yêu cầu hoàn tiền'; END IF;
    IF v_row.ngay_hoan_tien IS NOT NULL THEN
      IF v_row.ma_hoan_tien <> v_refund THEN RAISE EXCEPTION 'Yêu cầu đã được xác nhận hoàn tiền'; END IF;
    ELSE
      UPDATE rieng_tu.doi_soat_vnpay
      SET ngay_hoan_tien = now(), ma_hoan_tien = v_refund, nguoi_xac_nhan = p_nguoi_dung
      WHERE ma_giao_dich = v_row.ma_giao_dich;
      IF v_row.ly_do = 'HUY_DON' OR (d.trang_thai_don = 'DA_HUY' AND NOT EXISTS (
        SELECT 1 FROM rieng_tu.doi_soat_vnpay WHERE ma_don_hang = d.ma_don_hang AND ngay_hoan_tien IS NULL
      )) THEN
        UPDATE public.thanh_toan SET trang_thai = 'DA_HOAN_TIEN' WHERE ma_don_hang = d.ma_don_hang;
        UPDATE public.don_hang SET trang_thai_thanh_toan = 'DA_HOAN_TIEN' WHERE ma_don_hang = d.ma_don_hang;
      END IF;
      IF v_row.ly_do = 'HUY_DON' THEN
        PERFORM public.xu_ly_cua_hang(p_nguoi_dung, 'updateOrderStatus',
          jsonb_build_object('orderId', d.ma_don_hang, 'status', 'Đã hủy'));
        v_can_request := false;
      END IF;
    END IF;
  ELSIF p_hanh_dong IS DISTINCT FROM 'getPaymentReconciliation' THEN
    RAISE EXCEPTION 'Thao tác đối soát không hợp lệ';
  END IF;

  SELECT coalesce(jsonb_agg(jsonb_build_object(
    'transactionId', g.ma_giao_dich, 'gatewayReference', g.ma_giao_dich_cong, 'amount', g.so_tien,
    'reason', r.ly_do, 'refundReference', r.ma_hoan_tien, 'refunded', r.ngay_hoan_tien IS NOT NULL
  ) ORDER BY r.ngay_tao), '[]'::jsonb) INTO v_rows
  FROM rieng_tu.doi_soat_vnpay r JOIN public.giao_dich_thanh_toan g USING (ma_giao_dich)
  WHERE r.ma_don_hang = d.ma_don_hang;
  RETURN jsonb_build_object('entries', v_rows, 'canRequestRefund', v_can_request
    AND NOT EXISTS (SELECT 1 FROM rieng_tu.doi_soat_vnpay WHERE ma_giao_dich = v_transaction));
END;
$function$;

REVOKE EXECUTE ON FUNCTION public.dat_hang_va_cap_nhat_gio(uuid,jsonb) FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION public.xac_nhan_vnpay(text,numeric,boolean,text,text) FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION public.quan_ly_doi_soat_vnpay(uuid,text,jsonb) FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION rieng_tu.giu_trang_thai_don_cho_hoan_tien() FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.dat_hang_va_cap_nhat_gio(uuid,jsonb) TO service_role;
GRANT EXECUTE ON FUNCTION public.xac_nhan_vnpay(text,numeric,boolean,text,text) TO service_role;
GRANT EXECUTE ON FUNCTION public.quan_ly_doi_soat_vnpay(uuid,text,jsonb) TO service_role;

NOTIFY pgrst, 'reload schema';
COMMIT;
