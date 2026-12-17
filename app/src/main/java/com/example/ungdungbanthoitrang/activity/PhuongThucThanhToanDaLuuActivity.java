package com.example.ungdungbanthoitrang.activity;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.PhuongThucThanhToanDaLuuAdapter;
import com.example.ungdungbanthoitrang.model.PhuongThucThanhToanItem;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class PhuongThucThanhToanDaLuuActivity extends DataActivity {
    private final List<PhuongThucThanhToanItem> methods = new ArrayList<>();
    private RecyclerView methodsView;
    private Button addMethod;
    private TextView emptyMessage;
    private LinearLayout emptyState;
    private PhuongThucThanhToanDaLuuAdapter adapter;
    private boolean busy;
    private CharSequence initialEmptyMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_phuong_thuc_thanh_toan_da_luu);

        findViewById(R.id.btn_quay_lai).setOnClickListener(v -> finish());
        methodsView = findViewById(R.id.rv_phuong_thuc_da_luu);
        addMethod = findViewById(R.id.btn_them_phuong_thuc);
        emptyMessage = findViewById(R.id.txt_danh_sach_trong);
        emptyState = findViewById(R.id.khung_thanh_toan_trong);
        initialEmptyMessage = emptyMessage.getText();

        adapter = new PhuongThucThanhToanDaLuuAdapter(methods,
                new PhuongThucThanhToanDaLuuAdapter.OnThanhToanDaLuuListener() {
                    @Override
                    public void onChonMacDinh(PhuongThucThanhToanItem item) {
                        request(SupabaseStore.map("operation", "setDefault", "id", item.getId()),
                                "Đã đặt làm phương thức mặc định.", null);
                    }

                    @Override
                    public void onXoa(PhuongThucThanhToanItem item) {
                        new AlertDialog.Builder(PhuongThucThanhToanDaLuuActivity.this)
                                .setTitle("Xóa phương thức thanh toán")
                                .setMessage("Bạn có chắc chắn muốn xóa phương thức này?")
                                .setPositiveButton("Xóa", (dialog, button) ->
                                        request(SupabaseStore.map("operation", "delete", "id", item.getId()),
                                                "Đã xóa phương thức thanh toán.", null))
                                .setNegativeButton("Hủy", null)
                                .show();
                    }
                });
        methodsView.setLayoutManager(new LinearLayoutManager(this));
        methodsView.setAdapter(adapter);
        addMethod.setOnClickListener(v -> showAddDialog());
        renderMethods();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (SupabaseStore.ready) loadMethods();
    }

    private void loadMethods() {
        request(SupabaseStore.map("operation", "list"), null, null);
    }

    private void showAddDialog() {
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        int horizontalPadding = Math.round(24 * getResources().getDisplayMetrics().density);
        fields.setPadding(horizontalPadding, 0, horizontalPadding, 0);

        TextView hint = new TextView(this);
        hint.setText("Thông tin dùng để nhận biết phương thức đã lưu. Việc thanh toán vẫn thực hiện qua COD hoặc VNPay.");
        fields.addView(hint);

        EditText name = new EditText(this);
        name.setSingleLine();
        name.setHint("Tên phương thức");
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        fields.addView(name);

        EditText lastFour = new EditText(this);
        lastFour.setSingleLine();
        lastFour.setInputType(InputType.TYPE_CLASS_NUMBER);
        lastFour.setHint("4 số cuối (không bắt buộc)");
        lastFour.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        fields.addView(lastFour);

        String id = UUID.randomUUID().toString();
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Thêm phương thức thanh toán")
                .setView(fields)
                .setPositiveButton("Thêm", null)
                .setNegativeButton("Hủy", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String label = name.getText().toString().trim();
            String digits = lastFour.getText().toString().trim();
            if (label.isEmpty() || label.replaceAll("[^0-9]", "").length() > 4) {
                name.setError("Nhập tên phương thức, tránh nhập số thẻ.");
                return;
            }
            if (!digits.isEmpty() && !digits.matches("[0-9]{4}")) {
                lastFour.setError("Nhập đúng bốn số cuối hoặc để trống.");
                return;
            }
            request(SupabaseStore.map("operation", "add", "id", id, "name", label, "lastFour", digits),
                    "Đã thêm phương thức thanh toán.", dialog);
        });
    }

    private void request(Map<String, Object> data, String successMessage, AlertDialog dialog) {
        if (busy) return;
        String uid = SupabaseStore.auth.getUid();
        if (uid == null) return;

        busy = true;
        emptyMessage.setOnClickListener(null);
        emptyMessage.setText("Đang tải phương thức thanh toán...");
        renderMethods();
        if (dialog != null) dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        SupabaseStore.call("savedPaymentMethods", data).addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed() || !Objects.equals(uid, SupabaseStore.auth.getUid())) return;
            busy = false;
            if (dialog != null) dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
            if (!task.isSuccessful() || task.getResult() == null) {
                emptyMessage.setText("Chưa tải được phương thức. Chạm để thử lại.");
                emptyMessage.setOnClickListener(v -> loadMethods());
                renderMethods();
                if (task.getException() != null) SupabaseStore.error(task.getException());
                return;
            }

            methods.clear();
            for (Map<String, Object> row : SupabaseStore.rows(task.getResult(), "methods")) {
                methods.add(new PhuongThucThanhToanItem(SupabaseStore.str(row, "id"),
                        SupabaseStore.str(row, "name"), SupabaseStore.str(row, "lastFour"),
                        SupabaseStore.bool(row, "default")));
            }
            emptyMessage.setText(initialEmptyMessage);
            renderMethods();
            if (dialog != null) dialog.dismiss();
            if (successMessage != null) SupabaseStore.message(successMessage);
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void renderMethods() {
        addMethod.setEnabled(!busy);
        adapter.setActionsEnabled(!busy);
        adapter.notifyDataSetChanged();
        methodsView.setVisibility(methods.isEmpty() ? View.GONE : View.VISIBLE);
        emptyState.setVisibility(methods.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
