// Public VNPay IPN webhook. Never trusts redirect/query without verifying HMAC SHA-512.
// No end-user JWT: VNPay itself calls this URL. Signature + merchant + DB constraints are required.
import { createClient } from 'https://esm.sh/@supabase/supabase-js@2.49.4';

const enc = (s: string) => encodeURIComponent(s).replace(/%20/g, '+').replace(/[!'()*]/g, c => '%' + c.charCodeAt(0).toString(16).toUpperCase());

const reply = (RspCode: string, Message: string) => new Response(
  JSON.stringify({ RspCode, Message }),
  { headers: { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' } }
);

Deno.serve(async request => {
  if (request.method !== 'GET') return reply('99', 'Method not allowed');
  if (Deno.env.get('PAYMENTS_ENABLED') !== 'true') return reply('99', 'Payment unavailable');

  const url = new URL(request.url), params: Record<string, string> = {};
  for (const [key, value] of url.searchParams.entries()) {
    if (Object.prototype.hasOwnProperty.call(params, key)) return reply('97', 'Duplicate parameter');
    params[key] = value;
  }

  const sign = params.vnp_SecureHash || '', secret = Deno.env.get('VNPAY_HASH_SECRET') || '';
  const tmn = Deno.env.get('VNPAY_TMN_CODE') || '';

  if (!/^[a-fA-F0-9]{128}$/.test(sign) || !secret || !tmn) return reply('97', 'Invalid signature');

  const canonical = Object.keys(params)
    .filter(k => k.startsWith('vnp_') && k !== 'vnp_SecureHash' && k !== 'vnp_SecureHashType')
    .sort()
    .map(k => enc(k) + '=' + enc(params[k]))
    .join('&');

  const key = await crypto.subtle.importKey('raw', new TextEncoder().encode(secret),
    { name: 'HMAC', hash: 'SHA-512' }, false, ['verify']);

  const signature = new Uint8Array((sign.match(/.{2}/g) || []).map(b => parseInt(b, 16)));

  if (!await crypto.subtle.verify('HMAC', key, signature, new TextEncoder().encode(canonical)))
    return reply('97', 'Invalid signature');

  if (params.vnp_TmnCode !== tmn) return reply('97', 'Invalid merchant');

  if (!/^[0-9]{1,18}$/.test(params.vnp_Amount || '') || !params.vnp_TxnRef)
    return reply('04', 'Invalid amount or transaction');

  const supabaseUrl = Deno.env.get('SUPABASE_URL') || '';
  const serviceKey = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY') || '';

  if (!supabaseUrl || !serviceKey) return reply('99', 'Server not configured');

  const api = createClient(supabaseUrl, serviceKey, { auth: { persistSession: false, autoRefreshToken: false } });

  try {
    const isSuccess = params.vnp_ResponseCode === '00' && params.vnp_TransactionStatus === '00';

    const { data, error } = await api.rpc('xac_nhan_vnpay', {
      p_ma_yeu_cau: params.vnp_TxnRef,
      p_so_tien_vnp: Number(params.vnp_Amount),
      p_thanh_cong: isSuccess,
      p_ma_giao_dich: params.vnp_TransactionNo || '',
      p_ma_ket_qua: params.vnp_ResponseCode || '',
    });

    if (error) throw error;

    if (data && typeof data === 'object' && 'RspCode' in data) {
      return reply(String(data.RspCode), String(data.Message || ''));
    }

    return reply('00', 'Confirm Success');
  } catch (e) {
    console.error('IPN DB failed', e);
    return reply('99', 'Retry later');
  }
});
