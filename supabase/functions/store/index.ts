// BanThoiTrang API — normalized Vietnamese PostgreSQL schema.
// No service-role credential is included in the Android APK.
import { createClient } from 'https://esm.sh/@supabase/supabase-js@2.49.4';

const URL = Deno.env.get('SUPABASE_URL') || '';
const SECRET = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY') || '';
const db = createClient(URL, SECRET, { auth: { persistSession: false, autoRefreshToken: false } });

const reply = (value: unknown, status = 200) => new Response(JSON.stringify(value), {
  status, headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' },
});

const errorMessage = (err: unknown) => err instanceof Error ? err.message : String(err);

Deno.serve(async req => {
  if (req.method !== 'POST') return reply({ error: 'Method not allowed' }, 405);
  if (!URL || !SECRET) return reply({ error: 'Missing server configuration' }, 503);

  try {
    const token = (req.headers.get('Authorization') || '').replace(/^Bearer\s+/i, '');
    if (!token) return reply({ error: 'Bạn chưa đăng nhập' }, 401);

    const { data: auth, error: authError } = await db.auth.getUser(token);
    if (authError || !auth.user) return reply({ error: 'Phiên đăng nhập không hợp lệ' }, 401);
    if (!auth.user.email_confirmed_at) return reply({ error: 'Email chưa xác minh' }, 403);

    const uid = auth.user.id;
    const body = await req.json() as { action?: string; data?: Record<string, unknown> };
    const action = body.action || '';
    const payload = body.data && typeof body.data === 'object' && !Array.isArray(body.data) ? body.data : {};

    if (action === 'placeOrder' && payload.paymentMethod === 'VNPAY' && Deno.env.get('PAYMENTS_ENABLED') !== 'true') {
      return reply({ error: 'VNPay chưa bật. Vui lòng dùng COD.' }, 409);
    }

    if (action === 'saveAddress' || action === 'deleteAddress' || action === 'setDefaultAddress') {
      const { data, error } = await db.rpc('quan_ly_dia_chi_giao_hang', {
        p_nguoi_dung: uid,
        p_hanh_dong: action,
        p_du_lieu: payload,
      });
      if (error) return reply({ error: error.message }, 400);
      return reply(data ?? { ok: true });
    }

    if (action === 'saveState') {
      const { data, error } = await db.rpc('dong_bo_gio_hang_va_yeu_thich', {
        p_nguoi_dung: uid,
        p_du_lieu: payload,
      });
      if (error) return reply({ error: error.message }, 400);
      return reply(data ?? { ok: true });
    }

    if (action === 'addCartItem') {
      const { data, error } = await db.rpc('them_vao_gio_hang', {
        p_nguoi_dung: uid,
        p_du_lieu: payload,
      });
      if (error) return reply({ error: error.message }, 409);
      return reply(data ?? { ok: true });
    }

    if (action === 'setCartQuantity') {
      const { data, error } = await db.rpc('cap_nhat_so_luong_gio', {
        p_nguoi_dung: uid, p_du_lieu: payload,
      });
      if (error) return reply({ error: error.message }, error.code === 'P4090' ? 409 : 400);
      return reply(data);
    }

    if (action === 'setFavorite') {
      if (typeof payload.productId !== 'string' || typeof payload.favorite !== 'boolean') {
        return reply({ error: 'Thông tin sản phẩm yêu thích không hợp lệ' }, 400);
      }
      const { error } = await db.rpc('cap_nhat_yeu_thich', {
        p_nguoi_dung: uid, p_san_pham: payload.productId, p_yeu_thich: payload.favorite,
      });
      if (error) return reply({ error: error.message }, 400);
      return reply({ favorite: payload.favorite });
    }

    if (action === 'savedPaymentMethods') {
      const { data, error } = await db.rpc('quan_ly_phuong_thuc_thanh_toan_da_luu', {
        p_nguoi_dung: uid, p_du_lieu: payload,
      });
      if (error) return reply({ error: error.message }, 400);
      return reply(data);
    }

    if (action === 'manageVoucher') {
      const { data, error } = await db.rpc('quan_ly_ma_giam_gia', {
        p_nguoi_dung: uid,
        p_du_lieu: payload,
      });
      if (error) return reply({ error: error.message }, 400);
      return reply(data ?? { ok: true });
    }

    if (action === 'storeCapabilities') {
      const returnUrl = Deno.env.get('VNPAY_RETURN_URL') || '';
      const vnpayEnabled = Deno.env.get('PAYMENTS_ENABLED') === 'true'
        && Boolean(Deno.env.get('VNPAY_TMN_CODE'))
        && Boolean(Deno.env.get('VNPAY_HASH_SECRET'))
        && returnUrl.startsWith('https://');
      return reply({ vnpayEnabled });
    }

    if (action === 'getProductEditor') {
      const { data: profile, error: profileError } = await db
        .from('tai_khoan')
        .select('ma_vai_tro, trang_thai')
        .eq('ma_tai_khoan', uid)
        .maybeSingle();
      if (profileError) return reply({ error: profileError.message }, 500);
      if (!profile || profile.ma_vai_tro !== 2 || profile.trang_thai !== true)
        return reply({ error: 'Không có quyền quản trị' }, 403);

      const productId = String(payload.id || '');
      if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(productId))
        return reply({ error: 'Mã sản phẩm không hợp lệ' }, 400);

      const [productResult, productConfigResult, imageResult, variantResult] = await Promise.all([
        db.from('api_san_pham').select('data').eq('id', productId).maybeSingle(),
        db.from('san_pham').select('khuyen_mai, gia_ban, gia_niem_yet')
          .eq('ma_san_pham', productId).maybeSingle(),
        db.from('hinh_anh_san_pham')
          .select('duong_dan_anh, la_anh_chinh')
          .eq('ma_san_pham', productId)
          .order('la_anh_chinh', { ascending: false }),
        db.from('bien_the_san_pham')
          .select('kich_co, mau_sac, gia_ban_rieng, gia_khuyen_mai_rieng')
          .eq('ma_san_pham', productId),
      ]);
      if (productResult.error) return reply({ error: productResult.error.message }, 500);
      if (productConfigResult.error) return reply({ error: productConfigResult.error.message }, 500);
      if (imageResult.error) return reply({ error: imageResult.error.message }, 500);
      if (variantResult.error) return reply({ error: variantResult.error.message }, 500);
      if (!productResult.data?.data) return reply({ error: 'Không tìm thấy sản phẩm' }, 404);
      if (!productConfigResult.data) return reply({ error: 'Không tìm thấy sản phẩm' }, 404);

      const productData = { ...productResult.data.data };
      const productConfig = productConfigResult.data;
      const imageRows = imageResult.data || [];
      const primaryImage = imageRows.find(row => row.la_anh_chinh)?.duong_dan_anh;
      const variantPrices = (variantResult.data || []).map(row => ({
        size: row.kich_co,
        color: row.mau_sac,
        ...(row.gia_ban_rieng == null ? {} : { regularPrice: Number(row.gia_ban_rieng) }),
        ...(row.gia_khuyen_mai_rieng == null ? {} : { salePrice: Number(row.gia_khuyen_mai_rieng) }),
      }));
      const price = Number(productConfig?.gia_ban ?? productData.price ?? 0);
      const originalPrice = Number(productConfig?.gia_niem_yet ?? productData.originalPrice ?? price);
      const legacyPromotion = originalPrice > price ? { type: 'FIXED_PRICE', value: price } : null;
      const promotion = productConfig?.khuyen_mai ?? legacyPromotion;
      const regularPrice = productConfig?.khuyen_mai ? price : (legacyPromotion ? originalPrice : price);
      return reply({
        ...productData,
        regularPrice,
        promotion,
        imageUrl: primaryImage || productData.imageUrl,
        images: imageRows.map(row => ({ url: row.duong_dan_anh })),
        variantPrices,
      });
    }

    if (action === 'createPayment') {
      if (Deno.env.get('PAYMENTS_ENABLED') !== 'true')
        return reply({ error: 'VNPay chưa được kích hoạt. Vui lòng dùng COD.' }, 409);

      const tmn = Deno.env.get('VNPAY_TMN_CODE') || '';
      const secret = Deno.env.get('VNPAY_HASH_SECRET') || '';
      const returnUrl = Deno.env.get('VNPAY_RETURN_URL') || '';
      const paymentBase = Deno.env.get('VNPAY_PAYMENT_URL') || 'https://sandbox.vnpayment.vn/paymentv2/vpcpay.html';

      if (!tmn || !secret || !returnUrl.startsWith('https://') || !paymentBase.startsWith('https://'))
        return reply({ error: 'Chưa cấu hình VNPay Merchant/Sandbox' }, 503);

      const orderId = String(payload.orderId || '');
      if (!/^[0-9a-f-]{36}$/i.test(orderId)) return reply({ error: 'Mã đơn hàng không hợp lệ' }, 400);

      // Verify order belongs to current user, is VNPAY, and eligible
      const { data: donHang, error: donHangErr } = await db
        .from('don_hang')
        .select('ma_don_hang, ma_tai_khoan, phuong_thuc_thanh_toan, trang_thai_don, trang_thai_thanh_toan, tong_tien')
        .eq('ma_don_hang', orderId)
        .single();

      if (donHangErr || !donHang) return reply({ error: 'Không tìm thấy đơn hàng' }, 404);
      if (donHang.ma_tai_khoan !== uid) return reply({ error: 'Bạn không có quyền thanh toán đơn hàng này' }, 403);
      if (donHang.phuong_thuc_thanh_toan !== 'VNPAY') return reply({ error: 'Đơn hàng không dùng phương thức thanh toán VNPay' }, 400);
      if (donHang.trang_thai_don !== 'CHO_XAC_NHAN' || donHang.trang_thai_thanh_toan === 'DA_THANH_TOAN') {
        return reply({ error: 'Đơn hàng không đủ điều kiện thanh toán (Đã thanh toán hoặc đã hủy)' }, 400);
      }

      const total = Number(donHang.tong_tien);
      if (!Number.isSafeInteger(total) || total <= 0) {
        return reply({ error: 'Số tiền thanh toán phải lớn hơn 0' }, 400);
      }

      const reference = crypto.randomUUID().replaceAll('-', '');
      const { data: attempt, error: attemptErr } = await db.rpc('tao_yeu_cau_vnpay_co_han', {
        p_nguoi_dung: uid, p_don_hang: orderId, p_ma_yeu_cau: reference,
      });

      if (attemptErr || !attempt) return reply({ error: attemptErr?.message || 'Không tạo được thanh toán' }, 400);

      const finalAmount = Number(attempt.amount);
      const activeRef = String(attempt.reference || reference);

      // Extract client IP address from proxy headers or fallback
      const clientIp = (req.headers.get('x-forwarded-for') || '')
        .split(',')[0].trim() ||
        req.headers.get('cf-connecting-ip') ||
        req.headers.get('x-real-ip') ||
        '127.0.0.1';

      const start = attempt.createdAt ? new Date(attempt.createdAt).getTime() : Date.now();
      const expires = Math.min(start + 15 * 60000, Date.parse(String(attempt.orderExpiresAt)));
      if (!Number.isFinite(expires) || expires <= Date.now()) {
        return reply({ error: 'Đơn hàng đã hết thời hạn thanh toán VNPay' }, 409);
      }
      const dateVn = (ms: number) => new Date(ms + 7 * 3600000).toISOString().replace(/[-:T]/g, '').slice(0, 14);

      const params: Record<string, string> = {
        vnp_Version: '2.1.0',
        vnp_Command: 'pay',
        vnp_TmnCode: tmn,
        vnp_Amount: String(finalAmount * 100),
        vnp_CreateDate: dateVn(start),
        vnp_CurrCode: 'VND',
        vnp_IpAddr: clientIp.substring(0, 45),
        vnp_Locale: 'vn',
        vnp_OrderInfo: 'Thanh toan don hang ' + orderId,
        vnp_OrderType: 'other',
        vnp_ReturnUrl: returnUrl,
        vnp_TxnRef: activeRef,
        vnp_ExpireDate: dateVn(expires),
      };

      const enc = (v: string) => encodeURIComponent(v).replace(/%20/g, '+').replace(/[!'()*]/g,
        c => '%' + c.charCodeAt(0).toString(16).toUpperCase());

      const canonical = Object.keys(params).sort().map(k => enc(k) + '=' + enc(params[k])).join('&');

      const key = await crypto.subtle.importKey('raw', new TextEncoder().encode(secret),
        { name: 'HMAC', hash: 'SHA-512' }, false, ['sign']);

      const bytes = await crypto.subtle.sign('HMAC', key, new TextEncoder().encode(canonical));
      const hash = Array.from(new Uint8Array(bytes)).map(b => b.toString(16).padStart(2, '0')).join('');

      return reply({
        url: paymentBase + '?' + canonical + '&vnp_SecureHash=' + hash,
        orderId,
        reference: activeRef,
        amount: finalAmount
      });
    }

    if (action === 'manageUser') {
      const { data: actor, error: e } = await db.from('tai_khoan').select('ma_vai_tro,trang_thai').eq('ma_tai_khoan', uid).single();
      if (e || actor?.ma_vai_tro !== 2 || actor?.trang_thai !== true) return reply({ error: 'Không có quyền quản trị' }, 403);
      const target = String(payload.uid || '');
      if (!/^[0-9a-f-]{36}$/i.test(target) || target === uid) return reply({ error: 'Tài khoản đích không hợp lệ' }, 400);
      const active = payload.active === true;
      const role = payload.roleId === 'admin' ? 2 : payload.roleId === 'customer' ? 1 : null;
      if (role === null) return reply({ error: 'Vai trò không hợp lệ' }, 400);
      const { data: old } = await db.from('tai_khoan').select('ma_vai_tro,trang_thai').eq('ma_tai_khoan', target).single();
      if (!old) return reply({ error: 'Tài khoản không tồn tại' }, 404);
      const ban = await db.auth.admin.updateUserById(target, { ban_duration: active ? 'none' : '876000h' });
      if (ban.error) return reply({ error: ban.error.message }, 400);
      const update = await db.from('tai_khoan').update({ ma_vai_tro: role, trang_thai: active }).eq('ma_tai_khoan', target);
      if (update.error) {
        await db.auth.admin.updateUserById(target, { ban_duration: old.trang_thai ? 'none' : '876000h' });
        return reply({ error: 'Không thể cập nhật hồ sơ: ' + update.error.message }, 400);
      }
      return reply({ ok: true });
    }

    if (action === 'inventoryReport') {
      const start = Number(payload.start);
      const end = Number(payload.end);
      if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) || end <= start) {
        return reply({ error: 'Khoảng ngày báo cáo kho không hợp lệ' }, 400);
      }
      const { data, error } = await db.rpc('bao_cao_bien_dong_kho', {
        p_nguoi_dung: uid,
        p_bat_dau_ms: start,
        p_ket_thuc_ms: end,
      });
      if (error) return reply({ error: error.message }, 400);
      return reply(data ?? { days: {}, hasInbound: false });
    }

    if (action === 'commitCartOrder') {
      const { data, error } = await db.rpc('dat_hang_va_cap_nhat_gio', {
        p_nguoi_dung: uid,
        p_du_lieu: {
          ...payload,
          paymentUnavailable: payload.paymentMethod === 'VNPAY' && Deno.env.get('PAYMENTS_ENABLED') !== 'true',
        },
      });
      if (error?.code === 'P4090') return reply({ rejected: true, cartConflict: true, message: error.message });
      if (error?.code === 'P0001') return reply({ rejected: true, message: error.message });
      if (error || !data) return reply({ error: 'Chưa xác định được kết quả đặt hàng. Hãy thử lại cùng yêu cầu.' }, 503);
      return reply(data);
    }

    if (action === 'getPaymentReconciliation' || action === 'requestPaymentRefund' || action === 'confirmPaymentRefund') {
      const { data, error } = await db.rpc('quan_ly_doi_soat_vnpay', {
        p_nguoi_dung: uid, p_hanh_dong: action, p_du_lieu: payload,
      });
      if (error) return reply({ error: error.message }, 400);
      return reply(data);
    }

    if (action === 'previewCartPromotions' || action === 'placeOrder') {
      const rpcName = action === 'previewCartPromotions'
        ? 'xem_bao_gia_va_ton_kho'
        : 'dat_hang_voi_uu_dai_gio_hang';
      const { data, error } = await db.rpc(rpcName, {
        p_nguoi_dung: uid,
        p_du_lieu: payload,
      });
      if (error) return reply({ error: error.message }, action === 'placeOrder' ? 409 : 400);
      if (action === 'previewCartPromotions' && data?.stockIssues?.length && payload.includeStockIssues !== true) {
        const issue = data.stockIssues[0];
        return reply({ error: `${issue.name} (${issue.size} / ${issue.color}) chỉ còn ${issue.available} sản phẩm.` }, 409);
      }
      return reply(data ?? { ok: true });
    }

    const { data, error } = await db.rpc('xu_ly_cua_hang', {
      p_nguoi_dung: uid, p_hanh_dong: action, p_du_lieu: payload,
    });

    if (error) return reply({ error: error.message }, 400);
    return reply(data ?? { ok: true });
  } catch (e) {
    console.error('store error', errorMessage(e));
    return reply({ error: errorMessage(e) }, 400);
  }
});
