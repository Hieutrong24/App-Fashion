-- Synthetic checkout and VNPay callbacks. Run after the atomic checkout migration.
BEGIN;
DO $test$
DECLARE
  uid uuid := gen_random_uuid();
  cid uuid := gen_random_uuid();
  pid uuid := gen_random_uuid();
  oid uuid;
  addr uuid;
  req jsonb;
  res jsonb;
  quote jsonb;
  original_order uuid;
  ref1 text := gen_random_uuid()::text;
  ref2 text := gen_random_uuid()::text;
  tx uuid;
  revision_before bigint;
BEGIN
  INSERT INTO auth.users(id,email,raw_user_meta_data)
    VALUES(uid,uid::text||'@regression.invalid','{"ho_ten":"Rollback test"}');
  BEGIN
    PERFORM public.quan_ly_doi_soat_vnpay(uid,'getPaymentReconciliation','{}');
    RAISE EXCEPTION 'Customer could access reconciliation';
  EXCEPTION WHEN raise_exception THEN
    IF SQLERRM NOT LIKE '%Không có quyền quản trị%' THEN RAISE; END IF;
  END;
  UPDATE public.tai_khoan SET ma_vai_tro=2 WHERE ma_tai_khoan=uid;
  PERFORM public.xu_ly_cua_hang(uid,'ensureProfile','{}');
  PERFORM public.xu_ly_cua_hang(uid,'saveCategory',jsonb_build_object('id',cid,'name','Danh mục kiểm thử '||cid,'active',true));
  PERFORM public.xu_ly_cua_hang(uid,'saveProduct',jsonb_build_object('id',pid,'categoryId',cid,'name','Rollback test','price',100000,'regularPrice',100000,'sizes','S','colors','Đen','active',true));
  UPDATE public.bien_the_san_pham SET so_luong_ton=3 WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen';
  IF NOT FOUND THEN RAISE EXCEPTION 'Test fixture variant was not created'; END IF;
  PERFORM public.them_vao_gio_hang(uid,jsonb_build_object('productId',pid,'size','S','color','Đen','quantity',2));
  addr := (public.quan_ly_dia_chi_giao_hang(uid,'saveAddress','{"name":"Khách thử","phone":"0901234567","address":"123 Đường Kiểm Thử"}')->>'id')::uuid;
  req := jsonb_build_object('requestId',gen_random_uuid(),'shippingCode','standard','paymentMethod','COD','addressId',addr,
      'items',jsonb_build_array(jsonb_build_object('productId',pid,'size','S','color','Đen','quantity',1)));

  quote := public.xem_truoc_uu_dai_gio_hang(uid,req);
  SELECT phien_ban INTO revision_before FROM public.gio_hang WHERE ma_tai_khoan=uid;
  req := req || jsonb_build_object('expectedTotal',quote->'total','cartRevision',revision_before);
  res := public.dat_hang_va_cap_nhat_gio(uid,req || '{"expectedTotal":1}');
  IF (res->>'requiresConfirmation')::boolean IS DISTINCT FROM true
     OR (SELECT phien_ban FROM public.gio_hang WHERE ma_tai_khoan=uid) IS DISTINCT FROM revision_before THEN
    RAISE EXCEPTION 'Price confirmation modified the cart';
  END IF;
  res := public.dat_hang_va_cap_nhat_gio(uid,req);

  oid := (res->>'orderId')::uuid;
  IF oid IS NULL THEN RAISE EXCEPTION 'No order id returned'; END IF;
  original_order := oid;
  IF (res->>'cartRevision')::bigint IS DISTINCT FROM revision_before + 1
     OR (res->'cartItems'->0->>'quantity')::integer IS DISTINCT FROM 1 THEN
    RAISE EXCEPTION 'Atomic checkout returned an incorrect cart: %',res;
  END IF;
  res := public.dat_hang_va_cap_nhat_gio(uid,req);
  IF (res->>'orderId')::uuid IS DISTINCT FROM original_order
     OR (res->>'cartRevision')::bigint IS DISTINCT FROM revision_before + 1 THEN
    RAISE EXCEPTION 'Retry did not return the same order/revision';
  END IF;
  BEGIN
    PERFORM public.dat_hang_va_cap_nhat_gio(uid,req || jsonb_build_object('requestId',gen_random_uuid()));
    RAISE EXCEPTION 'Stale checkout succeeded';
  EXCEPTION WHEN SQLSTATE 'P4090' THEN NULL;
  END;
  PERFORM public.xu_ly_cua_hang(uid,'updateOrderStatus',jsonb_build_object('orderId',original_order,'status','Đã hủy'));

  req := req || jsonb_build_object('requestId',gen_random_uuid(),'cartRevision',revision_before + 1,'paymentMethod','VNPAY');
  res := public.dat_hang_va_cap_nhat_gio(uid,req);
  oid := (res->>'orderId')::uuid;
  IF oid IS NULL OR jsonb_array_length(res->'cartItems') <> 0 THEN RAISE EXCEPTION 'Checkout did not empty the cart'; END IF;
  PERFORM public.tao_yeu_cau_vnpay(uid,oid,ref1);
  PERFORM public.xu_ly_cua_hang(uid,'updateOrderStatus',jsonb_build_object('orderId',oid,'status','Đã hủy'));
  res := public.xac_nhan_vnpay(ref1,(quote->>'total')::numeric*100,true,'rollback-trace-late','00');
  IF res->>'RspCode' IS DISTINCT FROM '00' THEN RAISE EXCEPTION 'Late VNPay callback was rejected: %',res; END IF;
  PERFORM public.xac_nhan_vnpay(ref1,(quote->>'total')::numeric*100,true,'rollback-trace-late','00');
  res := public.quan_ly_doi_soat_vnpay(uid,'getPaymentReconciliation',jsonb_build_object('orderId',oid));
  IF jsonb_array_length(res->'entries') IS DISTINCT FROM 1 OR res->'entries'->0->>'reason' IS DISTINCT FROM 'DA_HUY' THEN
    RAISE EXCEPTION 'Late payment should queue exactly one refund: %',res;
  END IF;
  tx := (res->'entries'->0->>'transactionId')::uuid;
  res := public.quan_ly_doi_soat_vnpay(uid,'confirmPaymentRefund',jsonb_build_object('orderId',oid,'transactionId',tx,'refundReference',ref1));
  IF (res->'entries'->0->>'refunded')::boolean IS DISTINCT FROM true THEN RAISE EXCEPTION 'Refund not saved'; END IF;
  PERFORM public.quan_ly_doi_soat_vnpay(uid,'confirmPaymentRefund',jsonb_build_object('orderId',oid,'transactionId',tx,'refundReference',ref1));
  IF NOT EXISTS (SELECT 1 FROM public.don_hang WHERE ma_don_hang=oid AND trang_thai_don='DA_HUY' AND trang_thai_thanh_toan='DA_HOAN_TIEN') THEN
    RAISE EXCEPTION 'Refund modified the cancelled order incorrectly';
  END IF;

  PERFORM public.them_vao_gio_hang(uid,jsonb_build_object('productId',pid,'size','S','color','Đen','quantity',1,'revision',revision_before+2));
  req := req || jsonb_build_object('requestId',gen_random_uuid(),'cartRevision',revision_before+3);
  res := public.dat_hang_va_cap_nhat_gio(uid,req);
  oid := (res->>'orderId')::uuid;
  PERFORM public.tao_yeu_cau_vnpay(uid,oid,ref2);
  PERFORM public.xac_nhan_vnpay(ref2,(quote->>'total')::numeric*100,true,'rollback-trace-paid','00');
  BEGIN
    PERFORM public.xu_ly_cua_hang(uid,'updateOrderStatus',jsonb_build_object('orderId',oid,'status','Đã hủy'));
    RAISE EXCEPTION 'Direct cancellation accepted for a paid order';
  EXCEPTION WHEN raise_exception THEN
    IF SQLERRM NOT LIKE '%cần hoàn tiền trước khi hủy%' THEN RAISE; END IF;
  END;
  res := public.quan_ly_doi_soat_vnpay(uid,'getPaymentReconciliation',jsonb_build_object('orderId',oid));
  IF (res->>'canRequestRefund')::boolean IS DISTINCT FROM true THEN
    RAISE EXCEPTION 'Paid order cannot enter refund reconciliation after direct cancellation was rejected';
  END IF;
  res := public.quan_ly_doi_soat_vnpay(uid,'requestPaymentRefund',jsonb_build_object('orderId',oid));
  tx := (res->'entries'->0->>'transactionId')::uuid;
  BEGIN
    PERFORM public.xu_ly_cua_hang(uid,'updateOrderStatus',jsonb_build_object('orderId',oid,'status','Đang xử lý'));
    RAISE EXCEPTION 'Fulfillment proceeded while awaiting a refund';
  EXCEPTION WHEN raise_exception THEN
    IF SQLERRM NOT LIKE '%đang chờ hoàn tiền%' THEN RAISE; END IF;
  END;
  PERFORM public.quan_ly_doi_soat_vnpay(uid,'confirmPaymentRefund',jsonb_build_object('orderId',oid,'transactionId',tx,'refundReference',ref2));
  IF NOT EXISTS (SELECT 1 FROM public.don_hang WHERE ma_don_hang=oid AND trang_thai_don='DA_HUY' AND trang_thai_thanh_toan='DA_HOAN_TIEN') THEN
    RAISE EXCEPTION 'Paid order was not cancelled after refund';
  END IF;
  IF (SELECT so_luong_ton FROM public.bien_the_san_pham WHERE ma_san_pham=pid AND kich_co='S' AND mau_sac='Đen') IS DISTINCT FROM 3 THEN
    RAISE EXCEPTION 'Cancelled orders did not restore stock exactly once';
  END IF;
END;
$test$;
ROLLBACK;
