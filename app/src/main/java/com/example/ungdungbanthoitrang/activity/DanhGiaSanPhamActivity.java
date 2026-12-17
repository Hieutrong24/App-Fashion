package com.example.ungdungbanthoitrang.activity;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DanhGiaSanPhamActivity extends DataActivity {
    private static final int STAR_SELECTED = Color.rgb(245, 166, 35);
    private static final int STAR_UNSELECTED = Color.rgb(156, 163, 175);
    private static final int STATUS_ERROR = Color.rgb(217, 56, 58);
    private static final int STATUS_SUCCESS = Color.rgb(21, 128, 61);
    private static final int STATUS_PROGRESS = Color.rgb(100, 116, 139);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Map<String, Object>> orderItems = new ArrayList<>();
    private final List<TextView> starViews = new ArrayList<>();

    private Spinner productSpinner;
    private View productSelectorContainer;
    private ImageView productImage;
    private TextView productName;
    private TextView productVariant;
    private TextView statusView;
    private EditText reviewInput;
    private Button sendButton;
    private int selectedItem = 0;
    private int selectedStars = 5;
    private int statusColor = STATUS_PROGRESS;
    private boolean orderLoaded;
    private boolean sending;
    private boolean submitted;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        setContentView(R.layout.activity_danh_gia_san_pham);

        productSpinner = findViewById(R.id.spinner_san_pham_danh_gia);
        productSelectorContainer = findViewById(R.id.khung_chon_san_pham_danh_gia);
        productImage = findViewById(R.id.iv_san_pham_danh_gia);
        productName = findViewById(R.id.tv_ten_san_pham_danh_gia);
        productVariant = findViewById(R.id.tv_bien_the_san_pham_danh_gia);
        statusView = findViewById(R.id.tv_trang_thai_gui_danh_gia);
        reviewInput = findViewById(R.id.edt_noi_dung_danh_gia);
        sendButton = findViewById(R.id.btn_gui_danh_gia);

        findViewById(R.id.btn_quay_lai_danh_gia).setOnClickListener(v -> finish());
        sendButton.setOnClickListener(v -> sendReview());
        createStarSelector();

        String orderId = getIntent().getStringExtra("MA_DON_HANG");
        if (orderId == null || orderId.trim().isEmpty() || orderId.contains("/")) {
            finish();
            return;
        }

        setStatus("Đang tải thông tin đơn hàng...", STATUS_PROGRESS);
        updateSendButton();
        loadOrder(orderId);
    }

    @Override
    protected void apDungMauGiaoDien() {
        super.apDungMauGiaoDien();
        renderStars();
        if (statusView != null && statusView.getVisibility() == View.VISIBLE) {
            statusView.setTextColor(statusColor);
        }
    }

    private void loadOrder(String orderId) {
        SupabaseStore.hydrateOrder(orderId)
                .addOnSuccessListener(this, order -> {
                    if (isFinishing() || isDestroyed()) return;

                    orderItems.clear();
                    orderItems.addAll(SupabaseStore.rows(order, "items"));
                    if (orderItems.isEmpty()) {
                        setStatus("Đơn hàng này chưa có sản phẩm để đánh giá.", STATUS_ERROR);
                        updateSendButton();
                        return;
                    }

                    configureProductSelector();
                    orderLoaded = true;
                    renderSelectedProduct();
                    clearStatus();
                    updateSendButton();
                })
                .addOnFailureListener(this, error -> {
                    if (isFinishing() || isDestroyed()) return;
                    setStatus("Không tải được thông tin đơn hàng. Vui lòng thử lại.", STATUS_ERROR);
                    updateSendButton();
                    SupabaseStore.error(error);
                });
    }

    private void configureProductSelector() {
        TextView selectorLabel = findViewById(R.id.tv_chon_san_pham_danh_gia);
        if (orderItems.size() < 2) {
            selectorLabel.setVisibility(View.GONE);
            productSelectorContainer.setVisibility(View.GONE);
            selectedItem = 0;
            return;
        }

        selectorLabel.setVisibility(View.VISIBLE);
        productSelectorContainer.setVisibility(View.VISIBLE);
        List<String> options = new ArrayList<>();
        for (Map<String, Object> item : orderItems) {
            String name = productNameOf(item);
            String variant = variantOf(item);
            options.add(variant.isEmpty() ? name : name + " · " + variant);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        productSpinner.setAdapter(adapter);
        productSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                selectedItem = position;
                renderSelectedProduct();
                updateSendButton();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                selectedItem = -1;
                updateSendButton();
            }
        });
        productSpinner.setSelection(0);
    }

    private void createStarSelector() {
        LinearLayout row = findViewById(R.id.nhom_sao_danh_gia);
        row.removeAllViews();
        starViews.clear();

        for (int rating = 1; rating <= 5; rating++) {
            final int value = rating;
            TextView star = new TextView(this);
            star.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            star.setBackgroundResource(android.R.drawable.list_selector_background);
            star.setGravity(android.view.Gravity.CENTER);
            star.setText("★");
            star.setTextSize(32);
            star.setFocusable(true);
            star.setClickable(true);
            star.setContentDescription(value + " sao");
            star.setOnClickListener(v -> {
                selectedStars = value;
                renderStars();
                updateSendButton();
            });
            row.addView(star);
            starViews.add(star);
        }
        renderStars();
    }

    private void renderStars() {
        for (int i = 0; i < starViews.size(); i++) {
            TextView star = starViews.get(i);
            boolean filled = i < selectedStars;
            boolean chosen = i + 1 == selectedStars;
            star.setTextColor(filled ? STAR_SELECTED : STAR_UNSELECTED);
            star.setSelected(chosen);
            star.setContentDescription((i + 1) + " sao" + (i + 1 == selectedStars ? ", đã chọn" : ""));
        }
    }

    private void renderSelectedProduct() {
        if (selectedItem < 0 || selectedItem >= orderItems.size()) return;
        Map<String, Object> item = orderItems.get(selectedItem);

        String name = productNameOf(item);
        String variant = variantOf(item);
        productName.setText(name);
        productVariant.setText(variant);
        productVariant.setVisibility(variant.isEmpty() ? View.GONE : View.VISIBLE);
        productImage.setContentDescription(name);

        String imageUrl = firstNonEmpty(item, "imageUrl", "image_url", "image", "hinhAnh", "hinh_anh");
        if (imageUrl.isEmpty()) {
            String productId = firstNonEmpty(item, "productId", "product_id");
            if (!productId.isEmpty()) {
                imageUrl = SupabaseStore.product(productId, item).getHinhAnh();
            }
        }
        Glide.with(this)
                .load(imageUrl.isEmpty() ? null : imageUrl)
                .placeholder(R.drawable.ic_thoi_trang_placeholder)
                .error(R.drawable.ic_thoi_trang_placeholder)
                .centerCrop()
                .into(productImage);
    }

    private void sendReview() {
        if (!canSend()) return;

        Map<String, Object> item = orderItems.get(selectedItem);
        String orderId = getIntent().getStringExtra("MA_DON_HANG");
        String detailId = detailIdOf(item);
        sending = true;
        setStatus("Đang gửi đánh giá...", STATUS_PROGRESS);
        updateSendButton();

        SupabaseStore.call("saveReview", SupabaseStore.map(
                        "orderId", orderId,
                        "detailId", detailId,
                        "stars", selectedStars,
                        "text", reviewInput.getText().toString().trim()))
                .addOnCompleteListener(this, task -> {
                    if (isFinishing() || isDestroyed()) return;
                    sending = false;
                    if (task.isSuccessful()) {
                        submitted = true;
                        setStatus("Đã gửi đánh giá thành công.", STATUS_SUCCESS);
                        sendButton.setText("Đã gửi đánh giá");
                        updateSendButton();
                        handler.postDelayed(() -> {
                            if (!isFinishing() && !isDestroyed()) finish();
                        }, 1200);
                    } else {
                        Exception error = task.getException();
                        String detail = error == null || error.getLocalizedMessage() == null
                                ? "Vui lòng thử lại."
                                : error.getLocalizedMessage();
                        setStatus("Không gửi được đánh giá: " + detail, STATUS_ERROR);
                        updateSendButton();
                        SupabaseStore.error(error);
                    }
                });
    }

    private boolean canSend() {
        return orderLoaded
                && !sending
                && !submitted
                && selectedItem >= 0
                && selectedItem < orderItems.size()
                && !detailIdOf(orderItems.get(selectedItem)).isEmpty()
                && selectedStars >= 1
                && selectedStars <= 5;
    }

    private void updateSendButton() {
        if (sendButton == null) return;
        boolean enabled = canSend();
        sendButton.setEnabled(enabled);
        sendButton.setAlpha(enabled ? 1f : 0.55f);
        if (sending) {
            sendButton.setText("Đang gửi...");
        } else if (submitted) {
            sendButton.setText("Đã gửi đánh giá");
        } else {
            sendButton.setText(R.string.gui_danh_gia);
        }
    }

    private void setStatus(String message, int color) {
        statusColor = color;
        statusView.setText(message);
        statusView.setTextColor(color);
        statusView.setVisibility(View.VISIBLE);
    }

    private void clearStatus() {
        statusView.setText("");
        statusView.setVisibility(View.GONE);
    }

    private static String detailIdOf(Map<String, Object> item) {
        return firstNonEmpty(item, "id", "detailId", "detail_id");
    }

    private static String productNameOf(Map<String, Object> item) {
        String name = firstNonEmpty(item, "name", "productName", "product_name");
        return name.isEmpty() ? "Sản phẩm" : name;
    }

    private static String variantOf(Map<String, Object> item) {
        String size = firstNonEmpty(item, "size");
        String color = firstNonEmpty(item, "color");
        if (size.isEmpty()) return color.isEmpty() ? "" : "Màu: " + color;
        if (color.isEmpty()) return "Size: " + size;
        return "Size: " + size + " · Màu: " + color;
    }

    private static String firstNonEmpty(Map<String, Object> item, String... keys) {
        for (String key : keys) {
            Object value = item.get(key);
            if (value != null) {
                String text = String.valueOf(value).trim();
                if (!text.isEmpty() && !"null".equalsIgnoreCase(text)) return text;
            }
        }
        return "";
    }
}
