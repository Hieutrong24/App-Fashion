// VNPay return only shows confirmation instructions; IPN is the sole authority for paid status.
Deno.serve(()=>new Response(`<!doctype html><html lang="vi"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width"><title>Kết quả thanh toán</title></head>
<body><h2>Đã quay về từ VNPay</h2><p>Mở lại ứng dụng BanThoiTrang để xem trạng thái giao dịch.
Ứng dụng chỉ xác nhận đã thanh toán sau khi hệ thống nhận và kiểm tra thông báo VNPay hợp lệ.</p></body></html>`,
{headers:{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'}}));
