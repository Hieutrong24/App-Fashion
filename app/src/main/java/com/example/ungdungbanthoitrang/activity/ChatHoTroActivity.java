package com.example.ungdungbanthoitrang.activity;

import android.os.Bundle;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.PopupMenu;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.ChatAdapter;
import com.example.ungdungbanthoitrang.model.TinNhan;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaDocument;
import com.example.ungdungbanthoitrang.supabase.SupaQuery;
import com.example.ungdungbanthoitrang.supabase.SupaSubscription;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ChatHoTroActivity extends DataActivity {

    private ImageButton btnQuayLaiChat;
    private ImageButton btnMenuChat;
    private TextView tvTenHoTro;
    private TextView tvTrangThaiHoTro;
    private RecyclerView dsTinNhan;
    private ImageButton btnDinhKem;
    private EditText edtNoiDungTinNhan;
    private Button btnGuiTinNhan;

    private ChatAdapter adapter;
    private LinearLayoutManager layoutManager;
    private final List<TinNhan> danhSachTinNhan = new ArrayList<>();

    private SupaSubscription listenerMessages;
    private SupaSubscription listenerTicket;

    private String ticketId;
    private String customerIdRequested;
    private int customerNameRequestVersion;
    private boolean isClosed;
    private boolean conversationReady;
    private boolean isSending;
    private boolean isClosing;
    private boolean markingMessagesRead;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_ho_tro);

        ticketId = getIntent().getStringExtra("TICKET_ID");
        anhXaViews();
        caiDatSuKien();
        caiDatDanhSach();
        tvTenHoTro.setSelected(true);
        tvTenHoTro.setText(SupabaseStore.admin ? "Khách hàng" : "Chăm sóc khách hàng");

        btnMenuChat.setVisibility(SupabaseStore.admin && !TextUtils.isEmpty(ticketId)
                ? ImageButton.VISIBLE : ImageButton.GONE);
        btnGuiTinNhan.setEnabled(false);
        tvTrangThaiHoTro.setText("Đang tải hội thoại...");

        if (!TextUtils.isEmpty(ticketId)) {
            langNgheCuocHoiThoai();
        } else if (SupabaseStore.admin) {
            tvTrangThaiHoTro.setText("Chọn một yêu cầu hỗ trợ để mở hội thoại");
        } else {
            moTiepHoiThoaiDangMo();
        }
    }

    private void anhXaViews() {
        btnQuayLaiChat = findViewById(R.id.btn_quay_lai_chat);
        if (SupabaseStore.admin) {
            btnQuayLaiChat.setImageTintList(ColorStateList.valueOf(
                    getColor(R.color.admin_text_primary)));
        }
        btnMenuChat = findViewById(R.id.btn_menu_chat);
        tvTenHoTro = findViewById(R.id.tv_ten_ho_tro);
        tvTrangThaiHoTro = findViewById(R.id.tv_trang_thai_ho_tro);
        dsTinNhan = findViewById(R.id.ds_tin_nhan);
        btnDinhKem = findViewById(R.id.btn_dinh_kem);
        edtNoiDungTinNhan = findViewById(R.id.edt_noi_dung_tin_nhan);
        btnGuiTinNhan = findViewById(R.id.btn_gui_tin_nhan);
    }

    private void caiDatDanhSach() {
        adapter = new ChatAdapter(danhSachTinNhan);
        layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        dsTinNhan.setLayoutManager(layoutManager);
        dsTinNhan.setAdapter(adapter);
    }

    private void caiDatSuKien() {
        btnQuayLaiChat.setOnClickListener(v -> finish());
        btnDinhKem.setOnClickListener(v ->
                SupabaseStore.message("Tính năng đính kèm tệp sẽ sớm được cập nhật."));
        btnGuiTinNhan.setOnClickListener(v -> xuLyGuiTinNhan());
        btnMenuChat.setOnClickListener(v -> moMenuYeuCau());
    }

    private void moMenuYeuCau() {
        if (!SupabaseStore.admin || TextUtils.isEmpty(ticketId) || !conversationReady
                || isClosed || isClosing) return;
        PopupMenu menu = new PopupMenu(this, btnMenuChat);
        MenuItem closeItem = menu.getMenu().add("Đóng yêu cầu");
        closeItem.setOnMenuItemClickListener(item -> {
            dongYeuCau();
            return true;
        });
        menu.show();
    }

    private void moTiepHoiThoaiDangMo() {
        String uid = SupabaseStore.auth.getUid();
        if (TextUtils.isEmpty(uid)) {
            tvTrangThaiHoTro.setText("Vui lòng đăng nhập để liên hệ hỗ trợ");
            return;
        }

        SupabaseStore.db.collection("YeuCauHoTro")
                .whereEqualTo("userId", uid)
                .get()
                .addOnCompleteListener(this, task -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (!task.isSuccessful()) {
                        tvTrangThaiHoTro.setText("Không tải được yêu cầu hỗ trợ");
                        SupabaseStore.error(task.getException());
                        return;
                    }

                    SupaDocument newestOpenTicket = null;
                    for (SupaDocument document : task.getResult()) {
                        if (!isClosedStatus(document.getString("status"))
                                && (newestOpenTicket == null
                                || SupabaseStore.num(document.getData(), "createdAt")
                                > SupabaseStore.num(newestOpenTicket.getData(), "createdAt"))) {
                            newestOpenTicket = document;
                        }
                    }

                    if (newestOpenTicket == null) {
                        conversationReady = true;
                        isClosed = false;
                        tvTrangThaiHoTro.setText("Gửi tin nhắn để bắt đầu yêu cầu hỗ trợ");
                        capNhatTrangThaiComposer();
                        return;
                    }

                    ticketId = newestOpenTicket.getId();
                    langNgheCuocHoiThoai();
                });
    }

    private void langNgheCuocHoiThoai() {
        if (listenerMessages != null) listenerMessages.remove();
        if (listenerTicket != null) listenerTicket.remove();
        conversationReady = false;
        capNhatTrangThaiComposer();

        listenerTicket = SupabaseStore.db.collection("YeuCauHoTro")
                .document(ticketId)
                .addSnapshotListener((doc, error) -> {
                    if (error != null) {
                        SupabaseStore.error(error);
                        return;
                    }
                    if (doc == null) return;
                    if (!doc.exists()) {
                        conversationReady = false;
                        tvTrangThaiHoTro.setText("Không tìm thấy yêu cầu hỗ trợ");
                        capNhatTrangThaiComposer();
                        return;
                    }

                    conversationReady = true;
                    isClosed = isClosedStatus(doc.getString("status"));
                    if (SupabaseStore.admin) capNhatTenKhach(doc.getData());
                    String status = displayStatus(doc.getString("status"));
                    tvTrangThaiHoTro.setText(status);
                    tvTrangThaiHoTro.setTextColor(getResources().getColor(
                            isClosed ? R.color.mau_chu_phu : R.color.mau_chinh, getTheme()));
                    capNhatTrangThaiComposer();
                });

        SupaQuery query = SupabaseStore.db.collection("TinNhan")
                .whereEqualTo("ticketId", ticketId);
        if (!SupabaseStore.admin) {
            query = query.whereEqualTo("userId", SupabaseStore.auth.getUid());
        }
        listenerMessages = query.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                SupabaseStore.error(error);
                return;
            }
            if (snapshot == null) return;

            int previousCount = danhSachTinNhan.size();
            int lastVisible = layoutManager.findLastVisibleItemPosition();
            boolean shouldScroll = previousCount == 0 || lastVisible >= previousCount - 2;
            danhSachTinNhan.clear();
            boolean hasUnreadIncoming = false;
            String currentUid = SupabaseStore.auth.getUid();

            List<Map<String, Object>> rows = SupabaseStore.docRows(snapshot);
            rows.sort((a, b) -> Double.compare(
                    SupabaseStore.num(a, "createdAt"), SupabaseStore.num(b, "createdAt")));

            for (Map<String, Object> row : rows) {
                TinNhan message = new TinNhan();
                message.setMaTinNhan(SupabaseStore.str(row, "id"));
                message.setMaYeuCau(SupabaseStore.str(row, "ticketId"));
                message.setMaTaiKhoanGui(SupabaseStore.str(row, "senderId"));
                message.setNoiDung(SupabaseStore.str(row, "text"));
                message.setThoiGianGui((long) SupabaseStore.num(row, "createdAt"));
                message.setDaDoc(SupabaseStore.bool(row, "read"));
                danhSachTinNhan.add(message);

                if (!message.getDaDoc() && currentUid != null
                        && !currentUid.equals(message.getMaTaiKhoanGui())) {
                    hasUnreadIncoming = true;
                }
            }

            adapter.notifyDataSetChanged();
            if (shouldScroll && !danhSachTinNhan.isEmpty()) {
                dsTinNhan.scrollToPosition(danhSachTinNhan.size() - 1);
            }

            if (hasUnreadIncoming && !markingMessagesRead) {
                markingMessagesRead = true;
                SupabaseStore.call("markMessagesRead", SupabaseStore.map("ticketId", ticketId))
                        .addOnCompleteListener(this, task -> {
                            markingMessagesRead = false;
                            if (!task.isSuccessful()) SupabaseStore.error(task.getException());
                        });
            }
        });
    }

    private void xuLyGuiTinNhan() {
        if (!conversationReady || isSending) return;
        if (isClosed) {
            SupabaseStore.message("Yêu cầu hỗ trợ này đã đóng. Hãy bắt đầu yêu cầu mới.");
            return;
        }

        String text = edtNoiDungTinNhan.getText().toString().trim();
        if (TextUtils.isEmpty(text) || text.length() > 2000) {
            SupabaseStore.message("Nội dung tin nhắn từ 1 đến 2000 ký tự.");
            return;
        }

        isSending = true;
        capNhatTrangThaiComposer();
        SupabaseStore.call("sendSupport", SupabaseStore.map(
                "text", text,
                "ticketId", ticketId == null ? "" : ticketId
        )).addOnCompleteListener(this, task -> {
            isSending = false;
            if (!task.isSuccessful()) {
                capNhatTrangThaiComposer();
                SupabaseStore.error(task.getException());
                return;
            }

            Map<String, Object> result = task.getResult();
            String createdTicketId = SupabaseStore.str(result, "ticketId");
            if (TextUtils.isEmpty(ticketId)) {
                if (TextUtils.isEmpty(createdTicketId)) {
                    capNhatTrangThaiComposer();
                    SupabaseStore.message("Máy chủ không trả về mã yêu cầu hỗ trợ.");
                    return;
                }
                ticketId = createdTicketId;
                langNgheCuocHoiThoai();
            }
            edtNoiDungTinNhan.setText("");
            capNhatTrangThaiComposer();
        });
    }

    private void dongYeuCau() {
        if (!SupabaseStore.admin || TextUtils.isEmpty(ticketId) || isClosed || isClosing) return;
        new android.app.AlertDialog.Builder(this)
                .setMessage("Đóng yêu cầu hỗ trợ này? Khách hàng sẽ không thể gửi thêm tin nhắn.")
                .setPositiveButton("Đóng yêu cầu", (dialog, which) -> {
                    isClosing = true;
                    capNhatTrangThaiComposer();
                    SupabaseStore.call("closeSupport", SupabaseStore.map("ticketId", ticketId))
                            .addOnCompleteListener(this, task -> {
                                isClosing = false;
                                if (!task.isSuccessful()) {
                                    capNhatTrangThaiComposer();
                                    SupabaseStore.error(task.getException());
                                    return;
                                }
                                isClosed = true;
                                tvTrangThaiHoTro.setText("Đã đóng yêu cầu");
                                tvTrangThaiHoTro.setTextColor(getResources().getColor(
                                        R.color.mau_chu_phu, getTheme()));
                                capNhatTrangThaiComposer();
                            });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void capNhatTrangThaiComposer() {
        boolean canSend = conversationReady && !isClosed && !isSending && !isClosing;
        btnGuiTinNhan.setEnabled(canSend);
        edtNoiDungTinNhan.setEnabled(canSend);
        btnDinhKem.setEnabled(canSend);
        btnMenuChat.setVisibility(SupabaseStore.admin && !TextUtils.isEmpty(ticketId)
                ? ImageButton.VISIBLE : ImageButton.GONE);
        btnMenuChat.setEnabled(conversationReady && !isClosed && !isClosing);
        if (isClosed) {
            edtNoiDungTinNhan.setHint("Yêu cầu đã đóng");
        } else if (conversationReady && TextUtils.isEmpty(ticketId)) {
            edtNoiDungTinNhan.setHint("Nhập tin nhắn để bắt đầu hỗ trợ");
        } else {
            edtNoiDungTinNhan.setHint(R.string.nhap_tin_nhan);
        }
    }

    private void capNhatTenKhach(Map<String, Object> ticket) {
        String customerId = SupabaseStore.str(ticket, "userId");
        if (TextUtils.isEmpty(customerId) || customerId.equals(customerIdRequested)) return;

        customerIdRequested = customerId;
        final int requestVersion = ++customerNameRequestVersion;
        String fallbackName = firstNonEmpty(
                SupabaseStore.str(ticket, "customerName"),
                SupabaseStore.str(ticket, "userName"),
                SupabaseStore.str(ticket, "name"));
        if (!TextUtils.isEmpty(fallbackName)) tvTenHoTro.setText(fallbackName);

        SupabaseStore.db.collection("TaiKhoan").document(customerId).get()
                .addOnCompleteListener(this, task -> {
                    if (isFinishing() || isDestroyed()
                            || requestVersion != customerNameRequestVersion) return;
                    if (!task.isSuccessful()) {
                        SupabaseStore.error(task.getException());
                        if (TextUtils.isEmpty(fallbackName)) tvTenHoTro.setText("Khách hàng");
                        return;
                    }

                    SupaDocument account = task.getResult();
                    String name = account != null && account.exists()
                            ? firstNonEmpty(
                                    SupabaseStore.str(account.getData(), "name"),
                                    SupabaseStore.str(account.getData(), "fullName"),
                                    SupabaseStore.str(account.getData(), "hoTen"),
                                    fallbackName,
                                    SupabaseStore.str(account.getData(), "email"),
                                    "Khách hàng")
                            : firstNonEmpty(fallbackName, "Khách hàng");
                    tvTenHoTro.setText(name);
                });
    }

    private String firstNonEmpty(String... values) {
        for (String value : values) {
            if (!TextUtils.isEmpty(value)) return value;
        }
        return "";
    }

    private boolean isClosedStatus(String status) {
        return "DA_DONG".equalsIgnoreCase(status)
                || "Đã đóng".equalsIgnoreCase(status)
                || "CLOSED".equalsIgnoreCase(status)
                || "CLOSE".equalsIgnoreCase(status);
    }

    private String displayStatus(String status) {
        if (isClosedStatus(status)) return "Đã đóng yêu cầu";
        if ("DANG_XU_LY".equalsIgnoreCase(status)) return "Đang xử lý";
        if ("MOI".equalsIgnoreCase(status) || "OPEN".equalsIgnoreCase(status)) {
            return "Đang hoạt động";
        }
        return TextUtils.isEmpty(status) ? "Đang hoạt động" : status;
    }

    @Override
    protected void onDestroy() {
        if (listenerMessages != null) listenerMessages.remove();
        if (listenerTicket != null) listenerTicket.remove();
        super.onDestroy();
    }
}
