# Kiểm thử và hạn chế của phiên bản này

## Đã kiểm tra

- `python scripts/verify_migration.py`: kiểm tra 118 file Java, ánh xạ đủ 17 collection, không còn Firebase SDK hoặc `app_documents` trong các lớp client.
- `javac` biên dịch riêng `SupaTables.java` thành công.
- 3 Edge Functions qua bộ phân tích cú pháp TypeScript.
- Supabase: 25 bảng, 17 view, bật RLS mọi bảng; Security Advisor không phát hiện cảnh báo (tại thời điểm kiểm tra).
- RPC nghiệp vụ: kiểm thử transaction tạo hồ sơ, sản phẩm, biến thể, COD, trừ kho, hủy/hoàn kho (rollback), trước bản chỉnh sửa đồng bộ địa chỉ sau đó.
- Khi kiểm thử đồng bộ địa chỉ mở rộng, đã phát hiện và sửa lỗi trùng tên biến trong SQL. Sau đó đã kiểm thử lại đồng bộ địa chỉ (revision=1), COD đặt và hủy đơn/hoàn kho, giao dịch VNPay và IPN gọi lặp ở mức database: thành công với rollback.

## Chưa được xác nhận

- Android Studio build APK (thiếu Android SDK/Gradle Android trong môi trường đóng gói).
- Đăng ký/xác minh email, đăng nhập, lưu giỏ hàng, hỗ trợ và phân quyền Admin bằng tài khoản thật (project chưa có user Auth khi kiểm tra).
- Gọi API thật từ APK đến View/Edge Function (cần điện thoại/emulator, kết nối Internet và đúng cấu hình Auth email).
- VNPay sandbox/production (chưa có merchant và webhook đối soát). Trạng thái mặc định: **tắt**.
- Lưu giỏ hàng trên nhiều thiết bị khi có xung đột phiên bản, mất mạng và đồng bộ UI (chưa chạy qua Android thực).

## Checklist thử trên Android Studio

1. Sync Gradle, Build APK. Sửa các lỗi biên dịch còn xuất hiện nếu SDK/plugin máy khác.
2. Authentication > bật Email Confirm, thêm Redirect URLs; đăng ký tài khoản mới rồi xác minh email.
3. Xem `public.tai_khoan` đã có profile; đăng nhập, đăng xuất, đổi mật khẩu, reset password.
4. Tạo Admin bằng `scripts/bootstrap_admin.sql`, đăng xuất vào lại; kiểm tra màn Admin không xuất hiện với khách.
5. Admin thêm danh mục/sản phẩm với size, màu, số lượng. So sánh bảng `san_pham` và `bien_the_san_pham`.
6. Khách thêm giỏ, yêu thích, địa chỉ; thoát vào lại xem còn dữ liệu.
7. Đặt đơn COD, kiểm tra giá/lịch sử kho/voucher/phiếu bán hàng; kiểm tra không thể đặt vượt tồn.
8. Hủy đơn khi được phép, kiểm tra số lượng kho và voucher hoàn lại đúng.
9. Admin cập nhật trạng thái giao hàng, xem lịch sử và báo cáo.
10. Đánh giá chỉ khi đã giao; gửi/đóng yêu cầu hỗ trợ, xem thông báo.
11. Kiểm tra khách không truy cập dữ liệu người khác, không được tự cấp quyền admin, không sửa giá đơn từ client.
12. Không bật `PAYMENTS_ENABLED=true` khi chưa có sandbox VNPay thực và kịch bản test callback.
