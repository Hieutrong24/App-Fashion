package com.example.ungdungbanthoitrang.activity;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentResolver;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.widget.CompoundButtonCompat;

import com.bumptech.glide.Glide;
import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaHttp;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;

public class AdminProductEditorActivity extends DataActivity {
    public static final String EXTRA_PRODUCT_ID = "PRODUCT_ID";
    private static final long MAX_IMAGE_BYTES = 10L * 1024L * 1024L;
    private static final int MAX_IMAGES = 20;
    private static final TimeZone VIETNAM_TIME_ZONE = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private final List<String> categoryIds = new ArrayList<>();
    private final List<ProductImage> images = new ArrayList<>();
    private final Map<String, Map<String, Object>> existingVariantPrices = new HashMap<>();
    private final Map<String, Object> changedRegularPrices = new LinkedHashMap<>();
    private final Map<String, Object> changedSalePrices = new LinkedHashMap<>();
    private final List<BatchControls> batchControls = new ArrayList<>();

    private ImageButton backButton;
    private TextView titleView;
    private TextView errorView;
    private EditText nameInput;
    private EditText descriptionInput;
    private Spinner categorySpinner;
    private EditText sizesInput;
    private EditText colorsInput;
    private EditText thresholdInput;
    private CheckBox activeCheck;
    private LinearLayout imagesContainer;
    private EditText regularPriceInput;
    private LinearLayout regularBatchContainer;
    private CheckBox promotionEnabledCheck;
    private LinearLayout promotionFields;
    private Spinner promotionTypeSpinner;
    private EditText promotionValueInput;
    private TextView promotionPreview;
    private TextView promotionBatchHeading;
    private LinearLayout saleBatchContainer;
    private CheckBox scheduleEnabledCheck;
    private LinearLayout scheduleFields;
    private TextView scheduleStartView;
    private TextView scheduleEndView;
    private Button saveButton;
    private Button cancelButton;
    private ScrollView scrollView;

    private String productId;
    private PromotionType activePromotionType = PromotionType.FIXED_PRICE;
    private boolean fixedSaleOverridesCleared;
    private boolean bindingData;
    private boolean settingPromotionSelection;
    private boolean isLoading;
    private boolean isSaving;
    private Calendar promotionStart;
    private Calendar promotionEnd;

    private final ActivityResultLauncher<String> imagePicker = registerForActivityResult(
            new ActivityResultContracts.GetMultipleContents(),
            this::onImagesPicked);

    @Override
    protected boolean usesCustomerTheme() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_UngDungBanThoiTrang_Admin);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_product_editor);
        if (!SupabaseStore.admin) {
            SupabaseStore.message("Bạn không có quyền quản trị.");
            finish();
            return;
        }

        productId = getIntent().getStringExtra(EXTRA_PRODUCT_ID);
        bindViews();
        setupCategorySpinner("");
        setupPromotionTypes();
        setupBatchControls();
        setupListeners();
        titleView.setText(TextUtils.isEmpty(productId) ? "Thêm sản phẩm" : "Sửa sản phẩm");
        activeCheck.setChecked(true);
        sizesInput.setText("S,M,L,XL");
        colorsInput.setText("Đen,Trắng,Xanh ngọc,Be");
        thresholdInput.setText("5");
        updateBatchChoices();

        if (!TextUtils.isEmpty(productId)) {
            loadProductEditor();
        } else if (categoryIds.isEmpty()) {
            showError("Chưa có danh mục đang hoạt động. Hãy tạo danh mục trước.");
        }
    }

    private void bindViews() {
        backButton = findViewById(R.id.btn_product_editor_back);
        titleView = findViewById(R.id.tv_product_editor_title);
        errorView = findViewById(R.id.tv_product_editor_error);
        nameInput = findViewById(R.id.edt_product_name);
        descriptionInput = findViewById(R.id.edt_product_description);
        categorySpinner = findViewById(R.id.spinner_product_category);
        sizesInput = findViewById(R.id.edt_product_sizes);
        colorsInput = findViewById(R.id.edt_product_colors);
        thresholdInput = findViewById(R.id.edt_product_low_stock);
        activeCheck = findViewById(R.id.check_product_active);
        imagesContainer = findViewById(R.id.layout_product_images);
        regularPriceInput = findViewById(R.id.edt_product_regular_price);
        regularBatchContainer = findViewById(R.id.layout_regular_price_batch);
        promotionEnabledCheck = findViewById(R.id.check_promotion_enabled);
        applyAdminCheckboxStyle(promotionEnabledCheck);
        promotionFields = findViewById(R.id.layout_promotion_fields);
        promotionTypeSpinner = findViewById(R.id.spinner_promotion_type);
        promotionValueInput = findViewById(R.id.edt_promotion_value);
        promotionPreview = findViewById(R.id.tv_promotion_preview);
        promotionBatchHeading = findViewById(R.id.tv_promotion_batch_heading);
        saleBatchContainer = findViewById(R.id.layout_sale_price_batch);
        scheduleEnabledCheck = findViewById(R.id.check_promotion_schedule);
        applyAdminCheckboxStyle(scheduleEnabledCheck);
        scheduleFields = findViewById(R.id.layout_promotion_schedule);
        scheduleStartView = findViewById(R.id.tv_promotion_start);
        scheduleEndView = findViewById(R.id.tv_promotion_end);
        Button rebuildVariantsButton = findViewById(R.id.btn_rebuild_product_variants);
        rebuildVariantsButton.setBackgroundResource(R.drawable.bg_admin_button);
        rebuildVariantsButton.setBackgroundTintList(null);
        rebuildVariantsButton.setTextColor(
                androidx.core.content.ContextCompat.getColor(this, R.color.white));
        saveButton = findViewById(R.id.btn_product_editor_save);
        cancelButton = findViewById(R.id.btn_product_editor_cancel);
        cancelButton.setBackgroundResource(R.drawable.bg_admin_button_secondary);
        cancelButton.setBackgroundTintList(null);
        cancelButton.setTextColor(
                androidx.core.content.ContextCompat.getColorStateList(this, R.color.admin_button_secondary_text));
        saveButton.setBackgroundResource(R.drawable.bg_admin_button);
        saveButton.setBackgroundTintList(null);
        saveButton.setTextColor(getColor(R.color.admin_surface));
        scrollView = findViewById(R.id.product_editor_scroll);
        applyAdminCheckboxStyle((CheckBox) findViewById(R.id.check_product_active));
    }

    private void applyAdminCheckboxStyle(CheckBox checkbox) {
        checkbox.setButtonDrawable(R.drawable.admin_checkbox_button);
        CompoundButtonCompat.setButtonTintList(checkbox, null);
    }

    private void setupCategorySpinner(String selectedId) {
        categoryIds.clear();
        List<String> categoryNames = new ArrayList<>();
        for (Map.Entry<String, String> entry : SupabaseStore.categories.entrySet()) {
            categoryIds.add(entry.getKey());
            categoryNames.add(entry.getValue());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categoryNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(adapter);
        int selectedPosition = categoryIds.indexOf(selectedId);
        if (selectedPosition >= 0) categorySpinner.setSelection(selectedPosition);
    }

    private void setupPromotionTypes() {
        ArrayAdapter<PromotionType> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                PromotionType.values());
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        promotionTypeSpinner.setAdapter(adapter);
    }

    private void setupBatchControls() {
        batchControls.add(createBatchControls(regularBatchContainer, false));
        batchControls.add(createBatchControls(saleBatchContainer, true));
    }

    private BatchControls createBatchControls(LinearLayout parent, boolean salePrice) {
        BatchControls controls = new BatchControls(salePrice);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        controls.sizeButton = new Button(this);
        controls.sizeButton.setText("Chọn size");
        controls.sizeButton.setAllCaps(false);
        controls.sizeButton.setMinHeight(dp(48));
        controls.sizeButton.setBackgroundResource(R.drawable.bg_admin_button_secondary);
        controls.sizeButton.setBackgroundTintList(null);
        controls.sizeButton.setTextColor(
                androidx.core.content.ContextCompat.getColorStateList(this, R.color.admin_button_secondary_text));
        row.addView(controls.sizeButton, new LinearLayout.LayoutParams(-1, dp(48)));

        controls.colorSpinner = new Spinner(this);
        controls.colorSpinner.setBackground(fieldBackground());
        LinearLayout.LayoutParams colorParams = new LinearLayout.LayoutParams(-1, dp(48));
        colorParams.topMargin = dp(8);
        row.addView(controls.colorSpinner, colorParams);

        controls.priceInput = new EditText(this);
        controls.priceInput.setSingleLine(true);
        controls.priceInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        controls.priceInput.setHint(salePrice ? "Giá sau giảm (₫)" : "Giá bán riêng (₫)");
        controls.priceInput.setPadding(dp(12), 0, dp(12), 0);
        controls.priceInput.setBackground(fieldBackground());
        controls.priceInput.setTextColor(getColor(R.color.admin_text_primary));
        controls.priceInput.setHintTextColor(getColor(R.color.admin_text_secondary));
        LinearLayout.LayoutParams priceParams = new LinearLayout.LayoutParams(-1, dp(48));
        priceParams.topMargin = dp(8);
        row.addView(controls.priceInput, priceParams);

        controls.applyButton = new Button(this);
        controls.applyButton.setText(salePrice ? "Áp giá sau giảm" : "Áp dụng giá riêng");
        controls.applyButton.setAllCaps(false);
        controls.applyButton.setMinHeight(dp(48));
        controls.applyButton.setBackgroundResource(R.drawable.bg_admin_button_text);
        controls.applyButton.setBackgroundTintList(null);
        controls.applyButton.setTextColor(
                androidx.core.content.ContextCompat.getColorStateList(this, R.color.admin_action_text));

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionRowParams = new LinearLayout.LayoutParams(-1, dp(48));
        actionRowParams.topMargin = dp(4);
        row.addView(actionRow, actionRowParams);
        actionRow.addView(controls.applyButton, new LinearLayout.LayoutParams(0, dp(48), 1f));

        controls.resetButton = new Button(this);
        controls.resetButton.setText(salePrice ? "Mặc định" : "Giá chung");
        controls.resetButton.setAllCaps(false);
        controls.resetButton.setMinHeight(dp(48));
        controls.resetButton.setBackgroundResource(R.drawable.bg_admin_button_secondary);
        controls.resetButton.setBackgroundTintList(null);
        controls.resetButton.setTextColor(
                androidx.core.content.ContextCompat.getColorStateList(this, R.color.admin_button_secondary_text));
        controls.resetButton.setTextSize(12);
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(-2, dp(48));
        resetParams.setMargins(dp(8), 0, 0, 0);
        actionRow.addView(controls.resetButton, resetParams);

        controls.currentPriceView = new TextView(this);
        controls.currentPriceView.setTextColor(getColor(R.color.admin_text_secondary));
        controls.currentPriceView.setTextSize(12);
        LinearLayout.LayoutParams currentPriceParams = new LinearLayout.LayoutParams(-1, -2);
        currentPriceParams.topMargin = dp(4);
        row.addView(controls.currentPriceView, currentPriceParams);

        controls.countView = new TextView(this);
        controls.countView.setTextColor(getColor(R.color.admin_text_secondary));
        controls.countView.setTextSize(12);
        controls.countView.setVisibility(View.GONE);
        row.addView(controls.countView);
        parent.addView(row);

        controls.sizeButton.setOnClickListener(v -> showSizeSelection(controls));
        controls.applyButton.setOnClickListener(v -> applyBatchPrice(controls));
        controls.resetButton.setOnClickListener(v -> resetBatchPrice(controls));
        controls.colorSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view,
                                       int position, long id) {
                updateBatchSummary(controls);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                updateBatchSummary(controls);
            }
        });
        refreshBatchColorSpinner(controls);
        return controls;
    }

    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());
        cancelButton.setOnClickListener(v -> finish());
        saveButton.setOnClickListener(v -> saveProduct());
        findViewById(R.id.btn_pick_product_images).setOnClickListener(v -> {
            if (images.size() >= MAX_IMAGES) {
                showError("Mỗi sản phẩm được chọn tối đa 20 ảnh.");
                return;
            }
            imagePicker.launch("image/*");
        });
        findViewById(R.id.btn_rebuild_product_variants).setOnClickListener(v -> {
            updateBatchChoices();
        });
        sizesInput.setOnFocusChangeListener((view, hasFocus) -> {
            if (!hasFocus) updateBatchChoices();
        });
        colorsInput.setOnFocusChangeListener((view, hasFocus) -> {
            if (!hasFocus) updateBatchChoices();
        });
        regularPriceInput.setOnFocusChangeListener((view, hasFocus) -> {
            if (!hasFocus) updatePromotionPreview();
        });
        regularPriceInput.addTextChangedListener(simpleWatcher(() -> {
            updatePromotionPreview();
            updateBatchSummaries();
        }));
        promotionValueInput.addTextChangedListener(simpleWatcher(() -> {
            updatePromotionPreview();
            updateBatchSummaries();
        }));
        promotionEnabledCheck.setOnCheckedChangeListener((button, checked) -> {
            if (bindingData) return;
            promotionFields.setVisibility(checked ? View.VISIBLE : View.GONE);
            updatePromotionMode();
            updatePromotionPreview();
            updateBatchSummaries();
        });
        promotionTypeSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                PromotionType type = (PromotionType) parent.getItemAtPosition(position);
                PromotionType selected = selectedPromotionType();
                if (bindingData || settingPromotionSelection || type != selected) return;
                if (type == activePromotionType) return;
                promotionValueInput.setText("");
                if (type != PromotionType.FIXED_PRICE) {
                    fixedSaleOverridesCleared = true;
                    changedSalePrices.clear();
                }
                activePromotionType = type;
                updatePromotionMode();
                updatePromotionPreview();
                updateBatchSummaries();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
        scheduleEnabledCheck.setOnCheckedChangeListener((button, checked) -> {
            if (!bindingData) scheduleFields.setVisibility(checked ? View.VISIBLE : View.GONE);
        });
        scheduleStartView.setOnClickListener(v -> pickScheduleTime(true));
        scheduleEndView.setOnClickListener(v -> pickScheduleTime(false));
    }

    private TextWatcher simpleWatcher(Runnable action) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!bindingData) action.run();
            }
            @Override public void afterTextChanged(Editable s) { }
        };
    }

    private void loadProductEditor() {
        isLoading = true;
        saveButton.setEnabled(false);
        showMessage("Đang tải thông tin sản phẩm...");
        SupabaseStore.call("getProductEditor", SupabaseStore.map("id", productId))
                .addOnCompleteListener(this, task -> {
                    isLoading = false;
                    if (!task.isSuccessful() || task.getResult() == null) {
                        saveButton.setEnabled(false);
                        showError("Không thể tải sản phẩm: "
                                + (task.getException() == null ? "Vui lòng thử lại." : task.getException().getLocalizedMessage())
                                + "\nChạm vào thông báo để thử lại.");
                        errorView.setOnClickListener(v -> loadProductEditor());
                        return;
                    }
                    try {
                        populateEditor(task.getResult());
                        hideError();
                        saveButton.setEnabled(true);
                    } catch (Exception e) {
                        saveButton.setEnabled(false);
                        showError("Dữ liệu sản phẩm không hợp lệ: " + e.getMessage());
                    }
                });
    }

    private void populateEditor(Map<String, Object> result) {
        Map<String, Object> root = new HashMap<>(result);
        Map<String, Object> data = mapValue(root.get("data"));
        Map<String, Object> product = mapValue(root.get("product"));
        if (product.isEmpty()) product = mapValue(data.get("product"));
        if (product.isEmpty()) product = data;
        Map<String, Object> fields = new HashMap<>(root);
        fields.putAll(data);
        fields.putAll(product);

        Object promotionValue = fields.get("promotion");
        Map<String, Object> promotion = mapValue(promotionValue);
        PromotionType loadedPromotionType = PromotionType.fromApiPromotion(promotionValue);
        Double loadedPromotionValue = null;
        if (loadedPromotionType != null) {
            loadedPromotionValue = parseApiPromotionValue(promotion.get("value"));
            if (loadedPromotionValue == null) {
                throw new IllegalArgumentException("Cấu hình giảm giá thiếu giá trị hợp lệ.");
            }
        }

        bindingData = true;
        nameInput.setText(SupabaseStore.str(fields, "name"));
        descriptionInput.setText(SupabaseStore.str(fields, "description"));
        setupCategorySpinner(SupabaseStore.str(fields, "categoryId"));
        sizesInput.setText(joinValues(fields.get("sizes"), "S,M,L,XL"));
        colorsInput.setText(joinValues(fields.get("colors"), "Đen,Trắng,Xanh ngọc,Be"));
        thresholdInput.setText(String.valueOf((int) SupabaseStore.num(fields, "lowStockThreshold")));
        activeCheck.setChecked(!fields.containsKey("active") || SupabaseStore.bool(fields, "active"));
        double regularPrice = firstNumber(fields, "regularPrice", "price");
        regularPriceInput.setText(regularPrice > 0 ? amountText(regularPrice) : "");

        existingVariantPrices.clear();
        List<Map<String, Object>> variants = rowsFrom(fields.get("variantPrices"));
        for (Map<String, Object> variant : variants) {
            String size = SupabaseStore.str(variant, "size");
            String color = SupabaseStore.str(variant, "color");
            if (!size.isEmpty() && !color.isEmpty()) existingVariantPrices.put(variantKey(size, color), variant);
        }

        images.clear();
        Object imageValue = fields.containsKey("images") ? fields.get("images") : root.get("images");
        if (imageValue instanceof List) {
            for (Object image : (List<?>) imageValue) {
                String url = image instanceof Map ? SupabaseStore.str(mapValue(image), "url")
                        : image == null ? "" : image.toString();
                if (!url.isEmpty()) images.add(ProductImage.existing(url));
            }
        }
        if (images.isEmpty()) {
            String imageUrl = SupabaseStore.str(fields, "imageUrl");
            if (!imageUrl.isEmpty()) images.add(ProductImage.existing(imageUrl));
        }

        boolean hasPromotion = loadedPromotionType != null;
        activePromotionType = hasPromotion ? loadedPromotionType : PromotionType.FIXED_PRICE;
        fixedSaleOverridesCleared = !hasPromotion || loadedPromotionType != PromotionType.FIXED_PRICE;
        promotionEnabledCheck.setChecked(hasPromotion);
        setPromotionTypeSelection(activePromotionType);
        double value = loadedPromotionValue == null ? 0 : loadedPromotionValue;
        promotionValueInput.setText(value > 0 ? amountText(value) : "");
        String startAt = SupabaseStore.str(promotion, "startAt");
        String endAt = SupabaseStore.str(promotion, "endAt");
        promotionStart = parseIso(startAt);
        promotionEnd = parseIso(endAt);
        if ((!startAt.isEmpty() && promotionStart == null)
                || (!endAt.isEmpty() && promotionEnd == null)) {
            bindingData = false;
            throw new IllegalArgumentException("Lịch giảm giá có thời gian không hợp lệ.");
        }
        boolean hasSchedule = promotionStart != null || promotionEnd != null;
        scheduleEnabledCheck.setChecked(hasSchedule);
        if (promotionStart != null) scheduleStartView.setText(formatSchedule(promotionStart));
        if (promotionEnd != null) scheduleEndView.setText(formatSchedule(promotionEnd));
        bindingData = false;

        renderImages();
        updateBatchChoices();
        updatePromotionMode();
        scheduleFields.setVisibility(scheduleEnabledCheck.isChecked() ? View.VISIBLE : View.GONE);
        updatePromotionPreview();
        updateBatchSummaries();
    }

    private void showSizeSelection(BatchControls controls) {
        List<String> sizes = parseCsv(sizesInput.getText().toString());
        if (sizes.isEmpty()) {
            showError("Nhập size trước khi áp dụng giá hàng loạt.");
            return;
        }
        String[] labels = sizes.toArray(new String[0]);
        boolean[] checked = new boolean[labels.length];
        for (int i = 0; i < labels.length; i++) checked[i] = controls.selectedSizes.contains(labels[i]);
        new AlertDialog.Builder(this)
                .setTitle("Chọn size")
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                    if (isChecked) controls.selectedSizes.add(labels[which]);
                    else controls.selectedSizes.remove(labels[which]);
                })
                .setPositiveButton("Xong", (dialog, which) -> updateSizeButton(controls))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void updateSizeButton(BatchControls controls) {
        if (controls.selectedSizes.isEmpty()) {
            controls.sizeButton.setText("Chọn size");
        } else {
            controls.sizeButton.setText("Size: " + TextUtils.join(", ", controls.selectedSizes));
        }
        updateBatchSummary(controls);
    }

    private void updateBatchChoices() {
        List<String> sizes = parseCsv(sizesInput.getText().toString());
        for (BatchControls controls : batchControls) {
            controls.selectedSizes.retainAll(sizes);
            updateSizeButton(controls);
            refreshBatchColorSpinner(controls);
            updateBatchSummary(controls);
        }
    }

    private void refreshBatchColorSpinner(BatchControls controls) {
        if (controls.colorSpinner == null) return;
        String selectedColor = controls.colorSpinner.getSelectedItem() == null ? "Tất cả màu"
                : controls.colorSpinner.getSelectedItem().toString();
        List<String> labels = new ArrayList<>();
        labels.add("Tất cả màu");
        labels.addAll(parseCsv(colorsInput.getText().toString()));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        controls.colorSpinner.setAdapter(adapter);
        int position = labels.indexOf(selectedColor);
        controls.colorSpinner.setSelection(position < 0 ? 0 : position);
        updateBatchSummary(controls);
    }

    private void applyBatchPrice(BatchControls controls) {
        List<String> keys = selectedBatchVariantKeys(controls);
        if (keys.isEmpty()) {
            showError("Chọn ít nhất một size và một màu để áp dụng giá.");
            return;
        }
        Double value = parseCurrency(controls.priceInput.getText().toString());
        if (value == null || value <= 0) {
            showError("Nhập giá hợp lệ trước khi áp dụng hàng loạt.");
            return;
        }
        for (String key : keys) {
            if (controls.salePrice) changedSalePrices.put(key, value);
            else changedRegularPrices.put(key, value);
        }
        controls.countView.setText("Đã áp dụng cho " + keys.size() + " biến thể.");
        controls.countView.setVisibility(View.VISIBLE);
        updateBatchSummary(controls);
        hideError();
    }

    private void resetBatchPrice(BatchControls controls) {
        List<String> keys = selectedBatchVariantKeys(controls);
        if (keys.isEmpty()) {
            showError("Chọn ít nhất một size và một màu để đưa giá về mặc định.");
            return;
        }
        Map<String, Object> changedPrices = controls.salePrice ? changedSalePrices : changedRegularPrices;
        for (String key : keys) {
            changedPrices.put(key, JSONObject.NULL);
        }
        controls.countView.setText(controls.salePrice
                ? "Đã đưa " + keys.size() + " biến thể về giá ưu đãi mặc định."
                : "Đã đưa " + keys.size() + " biến thể về Giá chung.");
        controls.countView.setVisibility(View.VISIBLE);
        updateBatchSummary(controls);
        hideError();
    }

    private List<String> selectedBatchVariantKeys(BatchControls controls) {
        List<String> selectedSizes = new ArrayList<>(controls.selectedSizes);
        String colorSelection = controls.colorSpinner.getSelectedItem() == null ? "Tất cả màu"
                : controls.colorSpinner.getSelectedItem().toString();
        List<String> selectedColors = "Tất cả màu".equals(colorSelection)
                ? parseCsv(colorsInput.getText().toString()) : singleton(colorSelection);
        List<String> keys = new ArrayList<>();
        for (String size : selectedSizes) {
            for (String color : selectedColors) {
                keys.add(variantKey(size, color));
            }
        }
        return keys;
    }

    private void updateBatchSummaries() {
        for (BatchControls controls : batchControls) updateBatchSummary(controls);
    }

    private void updateBatchSummary(BatchControls controls) {
        if (controls.currentPriceView == null) return;
        String colorSelection = controls.colorSpinner.getSelectedItem() == null ? "Tất cả màu"
                : controls.colorSpinner.getSelectedItem().toString();
        List<String> selectedColors = "Tất cả màu".equals(colorSelection)
                ? parseCsv(colorsInput.getText().toString()) : singleton(colorSelection);
        if (controls.selectedSizes.size() != 1 || selectedColors.size() != 1) {
            controls.currentPriceView.setText(controls.selectedSizes.isEmpty() || selectedColors.isEmpty()
                    ? "Chọn size và màu để xem giá hiện tại."
                    : "Chọn đúng một size và một màu để xem giá đã lưu.");
            return;
        }
        String key = variantKey(controls.selectedSizes.iterator().next(), selectedColors.get(0));
        double value = controls.salePrice
                ? effectiveFixedSalePrice(key) : effectiveRegularPrice(key);
        String label = controls.salePrice ? "Giá ưu đãi hiện tại: " : "Giá hiện tại: ";
        controls.currentPriceView.setText(label
                + (value > 0 ? SanPham.formatGia(value) : "Chưa có giá riêng"));
    }

    private void updatePromotionPreview() {
        if (promotionPreview == null || !promotionEnabledCheck.isChecked()) return;
        Double regular = parseCurrency(regularPriceInput.getText().toString());
        Double value = parsePromotionValue();
        if (regular == null || regular <= 0 || value == null || value <= 0) {
            promotionPreview.setText("Nhập giá thường và giá trị giảm để xem giá kết quả.");
            promotionPreview.setTextColor(getColor(R.color.admin_text_secondary));
            return;
        }
        PromotionType type = currentPromotionType();
        double sale = type.salePrice(regular, value);
        boolean valid = sale > 0 && sale < regular;
        promotionPreview.setText(valid
                ? "Giá thường " + formatPromotionPrice(regular) + " → giá sau giảm " + formatPromotionPrice(sale)
                : "Giá sau giảm không hợp lệ");
        promotionPreview.setTextColor(getColor(valid ? R.color.admin_text_primary : R.color.admin_danger));
    }

    private Double effectiveSalePrice(String key, double regularPrice) {
        if (!promotionEnabledCheck.isChecked()) return null;
        Double value = parsePromotionValue();
        if (value == null) return null;
        PromotionType type = currentPromotionType();
        double sale = type == PromotionType.FIXED_PRICE
                ? effectiveFixedSalePrice(key) : type.salePrice(regularPrice, value);
        return sale > 0 ? sale : null;
    }

    private double effectiveRegularPrice(String key) {
        Object changed = changedRegularPrices.get(key);
        if (changedRegularPrices.containsKey(key)) {
            return changed == JSONObject.NULL ? parseOrZero(regularPriceInput.getText().toString())
                    : numberValue(changed);
        }
        Map<String, Object> existing = existingVariantPrices.get(key);
        if (existing != null && existing.get("regularPrice") instanceof Number) {
            return numberValue(existing.get("regularPrice"));
        }
        return parseOrZero(regularPriceInput.getText().toString());
    }

    private double effectiveFixedSalePrice(String key) {
        Object changed = changedSalePrices.get(key);
        if (changedSalePrices.containsKey(key)) {
            return changed == JSONObject.NULL ? parseOrZero(promotionValueInput.getText().toString())
                    : numberValue(changed);
        }
        Map<String, Object> existing = existingVariantPrices.get(key);
        if (!fixedSaleOverridesCleared && existing != null
                && existing.get("salePrice") instanceof Number) {
            return numberValue(existing.get("salePrice"));
        }
        return parseOrZero(promotionValueInput.getText().toString());
    }

    private void saveProduct() {
        if (isLoading || isSaving) return;
        final Map<String, Object> payload;
        try {
            payload = buildPayload();
            hideError();
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }
        if (images.size() > MAX_IMAGES) {
            showError("Mỗi sản phẩm được chọn tối đa 20 ảnh.");
            return;
        }
        isSaving = true;
        setFormEnabled(false);
        saveButton.setText("Đang tải ảnh...");
        List<ProductImage> imageSnapshot = new ArrayList<>(images);
        SupaHttp.async(() -> uploadImages(imageSnapshot))
                .addOnCompleteListener(this, uploadTask -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (!uploadTask.isSuccessful() || uploadTask.getResult() == null) {
                        finishSaving();
                        showError("Không tải được ảnh. Ảnh đã tải thành công được giữ để dùng khi thử lại. "
                                + (uploadTask.getException() == null ? "" : uploadTask.getException().getLocalizedMessage()));
                        return;
                    }
                    List<String> imageUrls = uploadTask.getResult();
                    payload.put("images", imageUrls);
                    if (!imageUrls.isEmpty()) {
                        payload.put("imageUrl", imageUrls.get(0));
                    }
                    saveButton.setText("Đang lưu sản phẩm...");
                    SupabaseStore.call("saveProduct", payload).addOnCompleteListener(this, saveTask -> {
                        if (isFinishing() || isDestroyed()) return;
                        if (!saveTask.isSuccessful() || saveTask.getResult() == null) {
                            finishSaving();
                            showError("Không lưu được sản phẩm: "
                                    + (saveTask.getException() == null ? "Vui lòng thử lại." : saveTask.getException().getLocalizedMessage()));
                            return;
                        }
                        String savedId = extractSavedId(saveTask.getResult());
                        if (TextUtils.isEmpty(savedId)) {
                            finishSaving();
                            showError("Máy chủ chưa trả về id sản phẩm; dữ liệu nhập vẫn được giữ lại.");
                            return;
                        }
                        SupabaseStore.message("Đã lưu sản phẩm.");
                        finish();
                    });
                });
    }

    private Map<String, Object> buildPayload() {
        String name = nameInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        List<String> sizes = parseCsv(sizesInput.getText().toString());
        List<String> colors = parseCsv(colorsInput.getText().toString());
        if (name.isEmpty()) throw new IllegalArgumentException("Nhập tên sản phẩm.");
        if (categoryIds.isEmpty() || categorySpinner.getSelectedItemPosition() < 0) {
            throw new IllegalArgumentException("Chọn danh mục đang hoạt động.");
        }
        if (sizes.isEmpty() || colors.isEmpty()) {
            throw new IllegalArgumentException("Nhập ít nhất một size và một màu.");
        }
        int threshold;
        try {
            threshold = Integer.parseInt(thresholdInput.getText().toString().trim());
            if (threshold < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ngưỡng cảnh báo tồn phải là số nguyên không âm.");
        }
        Double regularPrice = parseCurrency(regularPriceInput.getText().toString());
        if (regularPrice == null || regularPrice <= 0) {
            throw new IllegalArgumentException("Giá bán thường phải lớn hơn 0.");
        }
        if (images.isEmpty()) throw new IllegalArgumentException("Chọn ít nhất một ảnh sản phẩm.");

        boolean promotionEnabled = promotionEnabledCheck.isChecked();
        PromotionType type = currentPromotionType();
        Double promotionValue = promotionEnabled ? parsePromotionValue() : null;
        if (promotionEnabled && (promotionValue == null || promotionValue <= 0)) {
            throw new IllegalArgumentException("Giá trị giảm phải lớn hơn 0.");
        }
        if (promotionEnabled && type == PromotionType.PERCENT && promotionValue >= 100) {
            throw new IllegalArgumentException("Phần trăm giảm phải nhỏ hơn 100%.");
        }
        for (String size : sizes) {
            for (String color : colors) {
                String key = variantKey(size, color);
                double variantRegular = effectiveRegularPrice(key);
                if (variantRegular <= 0) {
                    throw new IllegalArgumentException(size + " – " + color
                            + ": giá thường phải lớn hơn 0.");
                }
                if (promotionEnabled) {
                    double sale = type == PromotionType.FIXED_PRICE
                            ? effectiveFixedSalePrice(key) : type.salePrice(variantRegular, promotionValue);
                    if (sale <= 0 || sale >= variantRegular) {
                        throw new IllegalArgumentException(size + " – " + color
                                + ": giá sau giảm phải lớn hơn 0 và thấp hơn giá thường ("
                                + SanPham.formatGia(variantRegular) + ").");
                    }
                }
            }
        }

        if (promotionEnabled && scheduleEnabledCheck.isChecked()) {
            if (promotionStart == null || promotionEnd == null) {
                throw new IllegalArgumentException("Chọn ngày giờ bắt đầu và kết thúc.");
            }
            if (promotionEnd.getTimeInMillis() <= promotionStart.getTimeInMillis()) {
                throw new IllegalArgumentException("Thời điểm kết thúc phải sau thời điểm bắt đầu.");
            }
        }

        for (ProductImage image : images) {
            if (image.uri == null && (image.url == null || !image.url.startsWith("https://"))) {
                throw new IllegalArgumentException("Ảnh sản phẩm phải có URL HTTPS hợp lệ.");
            }
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("name", name);
        payload.put("description", description);
        payload.put("categoryId", categoryIds.get(categorySpinner.getSelectedItemPosition()));
        payload.put("active", activeCheck.isChecked());
        payload.put("lowStockThreshold", threshold);
        payload.put("price", regularPrice);
        payload.put("listPrice", regularPrice);
        payload.put("regularPrice", regularPrice);
        payload.put("sizes", TextUtils.join(",", sizes));
        payload.put("colors", TextUtils.join(",", colors));
        List<Map<String, Object>> variantPayload = buildChangedVariantPrices(
                promotionEnabled && type == PromotionType.FIXED_PRICE);
        if (!variantPayload.isEmpty()) payload.put("variantPrices", variantPayload);
        if (promotionEnabled) {
            String startAt = scheduleEnabledCheck.isChecked() ? formatIso(promotionStart) : null;
            String endAt = scheduleEnabledCheck.isChecked() ? formatIso(promotionEnd) : null;
            payload.put("promotion", PromotionType.toApiPromotion(type, promotionValue, startAt, endAt));
        } else {
            payload.put("promotion", JSONObject.NULL);
        }
        if (!TextUtils.isEmpty(productId)) payload.put("id", productId);
        return payload;
    }

    private List<Map<String, Object>> buildChangedVariantPrices(boolean includeSalePrices) {
        Set<String> validKeys = new LinkedHashSet<>();
        for (String size : parseCsv(sizesInput.getText().toString())) {
            for (String color : parseCsv(colorsInput.getText().toString())) {
                validKeys.add(variantKey(size, color));
            }
        }
        Set<String> keys = new LinkedHashSet<>(changedRegularPrices.keySet());
        if (includeSalePrices) keys.addAll(changedSalePrices.keySet());
        List<Map<String, Object>> result = new ArrayList<>();
        for (String key : keys) {
            if (!validKeys.contains(key)) continue;
            String[] pair = splitVariantKey(key);
            if (pair.length != 2) continue;
            Map<String, Object> variant = new LinkedHashMap<>();
            variant.put("size", pair[0]);
            variant.put("color", pair[1]);
            if (changedRegularPrices.containsKey(key)) {
                variant.put("regularPrice", changedRegularPrices.get(key));
            }
            if (includeSalePrices && changedSalePrices.containsKey(key)) {
                variant.put("salePrice", changedSalePrices.get(key));
            }
            result.add(variant);
        }
        return result;
    }

    private List<String> uploadImages(List<ProductImage> selectedImages) throws Exception {
        List<String> urls = new ArrayList<>();
        for (ProductImage image : selectedImages) {
            if (image.uri == null) {
                if (image.url == null || !image.url.startsWith("https://")) {
                    throw new IllegalArgumentException("Ảnh cũ không có URL HTTPS hợp lệ.");
                }
                urls.add(image.url);
                continue;
            }
            if (image.uploadedUrl != null) {
                urls.add(image.uploadedUrl);
                continue;
            }
            ImageBytes file = readImage(image.uri);
            if (image.objectPath == null) {
                image.objectPath = "products/" + UUID.randomUUID() + "." + file.extension;
            }
            Map<String, String> headers = new HashMap<>();
            headers.put("Content-Type", file.contentType);
            headers.put("x-upsert", "true");
            String path = "/storage/v1/object/anh-san-pham/" + image.objectPath;
            SupaHttp.requestWithHeaders("POST", path, file.bytes, headers, true);
            String url = SupaHttp.url() + "/storage/v1/object/public/anh-san-pham/" + image.objectPath;
            validatePublicProductImageUrl(url);
            image.uploadedUrl = url;
            urls.add(url);
        }
        return urls;
    }

    private ImageBytes readImage(Uri uri) throws Exception {
        ContentResolver resolver = getContentResolver();
        String mime = resolver.getType(uri);
        String extension = extensionForMime(mime);
        if (extension == null) {
            String fileName = queryDisplayName(uri);
            int dot = fileName.lastIndexOf('.');
            String suffix = dot >= 0 ? fileName.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
            extension = extensionForSuffix(suffix);
            if (extension != null) mime = contentTypeForExtension(extension);
        }
        if (extension == null || mime == null) {
            throw new IllegalArgumentException("Chỉ hỗ trợ ảnh JPEG, PNG, WebP hoặc AVIF.");
        }
        try (InputStream input = resolver.openInputStream(uri);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (input == null) throw new IllegalArgumentException("Không đọc được ảnh đã chọn.");
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
                if (output.size() > MAX_IMAGE_BYTES) {
                    throw new IllegalArgumentException("Mỗi ảnh không được vượt quá 10 MiB.");
                }
            }
            if (output.size() == 0) throw new IllegalArgumentException("Ảnh đã chọn không có dữ liệu.");
            return new ImageBytes(output.toByteArray(), mime, extension);
        }
    }

    private String extensionForMime(String mime) {
        if (mime == null) return null;
        switch (mime.toLowerCase(Locale.ROOT)) {
            case "image/jpeg":
            case "image/jpg": return "jpg";
            case "image/png": return "png";
            case "image/webp": return "webp";
            case "image/avif": return "avif";
            default: return null;
        }
    }

    private String extensionForSuffix(String suffix) {
        switch (suffix) {
            case "jpg":
            case "jpeg": return "jpg";
            case "png": return "png";
            case "webp": return "webp";
            case "avif": return "avif";
            default: return null;
        }
    }

    private String contentTypeForExtension(String extension) {
        switch (extension) {
            case "jpg": return "image/jpeg";
            case "png": return "image/png";
            case "webp": return "image/webp";
            case "avif": return "image/avif";
            default: return "application/octet-stream";
        }
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (column >= 0) return cursor.getString(column);
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private void validatePublicProductImageUrl(String url) {
        Uri actual = Uri.parse(url);
        Uri project = Uri.parse(SupaHttp.url());
        if (!"https".equalsIgnoreCase(actual.getScheme())
                || !project.getHost().equalsIgnoreCase(actual.getHost())
                || !actual.getPath().startsWith("/storage/v1/object/public/anh-san-pham/")) {
            throw new IllegalStateException("URL ảnh không thuộc bucket anh-san-pham của dự án.");
        }
    }

    private void onImagesPicked(List<Uri> selected) {
        if (selected == null || selected.isEmpty()) return;
        int added = 0;
        boolean skippedUnsupported = false;
        boolean limitReached = false;
        for (Uri uri : selected) {
            boolean duplicate = false;
            for (ProductImage image : images) {
                if (uri.equals(image.uri)) {
                    duplicate = true;
                    break;
                }
            }
            if (duplicate) continue;
            if (images.size() >= MAX_IMAGES) {
                limitReached = true;
                break;
            }
            String mime = getContentResolver().getType(uri);
            String displayName = queryDisplayName(uri);
            int dot = displayName.lastIndexOf('.');
            String suffix = dot >= 0 ? displayName.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
            if (extensionForMime(mime) == null && extensionForSuffix(suffix) == null) {
                skippedUnsupported = true;
                continue;
            }
            images.add(ProductImage.local(uri));
            added++;
        }
        if (limitReached) {
            Toast.makeText(this, "Đã đạt giới hạn 20 ảnh.", Toast.LENGTH_SHORT).show();
        }
        renderImages();
        if (skippedUnsupported) {
            showError("Đã bỏ qua ảnh không hỗ trợ. Chỉ nhận JPEG, PNG, WebP hoặc AVIF.");
        } else {
            hideError();
        }
    }

    private void renderImages() {
        imagesContainer.removeAllViews();
        if (images.isEmpty()) {
            TextView empty = adminText("Chưa chọn ảnh.", 13,
                    getColor(R.color.admin_text_secondary), false);
            empty.setPadding(0, dp(4), 0, dp(4));
            imagesContainer.addView(empty);
            return;
        }
        for (int index = 0; index < images.size(); index++) {
            final ProductImage image = images.get(index);
            final int itemIndex = index;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(6), dp(6), dp(6), dp(6));
            card.setBackground(adminCardBackground());
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(dp(112), -2);
            cardParams.setMargins(0, 0, dp(8), 0);
            imagesContainer.addView(card, cardParams);
            ImageView preview = new ImageView(this);
            preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(-1, dp(76));
            card.addView(preview, imageParams);
            if (image.uri != null) {
                Glide.with(this).load(image.uri).centerCrop()
                        .placeholder(R.drawable.ic_thoi_trang_placeholder)
                        .error(R.drawable.ic_thoi_trang_placeholder).into(preview);
            } else {
                Glide.with(this).load(image.url).centerCrop()
                        .placeholder(R.drawable.ic_thoi_trang_placeholder)
                        .error(R.drawable.ic_thoi_trang_placeholder).into(preview);
            }
            Button primary = smallButton(index == 0 ? "Ảnh chính" : "Đặt ảnh chính");
            primary.setTextColor(getColor(R.color.admin_accent));
            primary.setBackgroundResource(R.drawable.bg_admin_button_secondary);
            primary.setBackgroundTintList(null);
            primary.setOnClickListener(v -> {
                if (itemIndex > 0 && itemIndex < images.size()) {
                    ProductImage selectedImage = images.remove(itemIndex);
                    images.add(0, selectedImage);
                    renderImages();
                }
            });
            card.addView(primary, new LinearLayout.LayoutParams(-1, dp(40)));
            Button remove = smallButton("Xóa");
            remove.setTextColor(getColor(R.color.admin_danger));
            remove.setOnClickListener(v -> {
                images.remove(image);
                renderImages();
            });
            card.addView(remove, new LinearLayout.LayoutParams(-1, dp(40)));
        }
    }

    private void updatePromotionMode() {
        if (promotionFields == null) return;
        boolean enabled = promotionEnabledCheck.isChecked();
        promotionFields.setVisibility(enabled ? View.VISIBLE : View.GONE);
        PromotionType type = currentPromotionType();
        promotionValueInput.setHint("Giá trị giảm (" + type.unit + ")");
        boolean fixed = enabled && type == PromotionType.FIXED_PRICE;
        promotionBatchHeading.setVisibility(fixed ? View.VISIBLE : View.GONE);
        saleBatchContainer.setVisibility(fixed ? View.VISIBLE : View.GONE);
    }

    private PromotionType currentPromotionType() {
        return selectedPromotionType();
    }

    private PromotionType selectedPromotionType() {
        Object selected = promotionTypeSpinner == null ? null : promotionTypeSpinner.getSelectedItem();
        if (selected instanceof PromotionType) return (PromotionType) selected;
        if (activePromotionType != null) return activePromotionType;
        throw new IllegalStateException("Chưa chọn loại giảm giá.");
    }

    private boolean isFixedPricePromotion() {
        return currentPromotionType() == PromotionType.FIXED_PRICE;
    }

    private Double parsePromotionValue() {
        if (currentPromotionType() == PromotionType.PERCENT) {
            String value = promotionValueInput.getText().toString().trim().replace(',', '.');
            try {
                double parsed = Double.parseDouble(value);
                return Double.isFinite(parsed) ? parsed : null;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return parseCurrency(promotionValueInput.getText().toString());
    }

    private void setPromotionTypeSelection(PromotionType type) {
        for (int position = 0; position < promotionTypeSpinner.getCount(); position++) {
            if (promotionTypeSpinner.getItemAtPosition(position) == type) {
                settingPromotionSelection = true;
                try {
                    promotionTypeSpinner.setSelection(position);
                } finally {
                    settingPromotionSelection = false;
                }
                return;
            }
        }
        throw new IllegalArgumentException("Không thể chọn loại giảm giá: " + type.apiCode);
    }

    private Double parseApiPromotionValue(Object value) {
        if (value == null) return null;
        try {
            double parsed = Double.parseDouble(value.toString());
            return Double.isFinite(parsed) ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String formatPromotionPrice(double value) {
        return PromotionType.formatVnd(value);
    }

    private void pickScheduleTime(boolean start) {
        Calendar current = start ? promotionStart : promotionEnd;
        Calendar initial = current == null ? Calendar.getInstance(VIETNAM_TIME_ZONE) : current;
        DatePickerDialog datePicker = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar selected = current == null ? Calendar.getInstance(VIETNAM_TIME_ZONE)
                    : (Calendar) current.clone();
            selected.setTimeZone(VIETNAM_TIME_ZONE);
            selected.set(year, month, dayOfMonth);
            TimePickerDialog timePicker = new TimePickerDialog(this, (timeView, hour, minute) -> {
                selected.set(Calendar.HOUR_OF_DAY, hour);
                selected.set(Calendar.MINUTE, minute);
                selected.set(Calendar.SECOND, 0);
                selected.set(Calendar.MILLISECOND, 0);
                if (start) promotionStart = selected;
                else promotionEnd = selected;
                updateScheduleView(start);
            }, initial.get(Calendar.HOUR_OF_DAY), initial.get(Calendar.MINUTE), true);
            timePicker.show();
        }, initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH));
        datePicker.show();
    }

    private void updateScheduleView(boolean start) {
        Calendar value = start ? promotionStart : promotionEnd;
        (start ? scheduleStartView : scheduleEndView).setText(value == null
                ? (start ? "Chọn ngày giờ bắt đầu" : "Chọn ngày giờ kết thúc")
                : formatSchedule(value));
    }

    private String formatSchedule(Calendar calendar) {
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("vi-VN"));
        format.setTimeZone(VIETNAM_TIME_ZONE);
        return format.format(calendar.getTime());
    }

    private String formatIso(Calendar calendar) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);
        format.setTimeZone(VIETNAM_TIME_ZONE);
        return format.format(calendar.getTime());
    }

    private Calendar parseIso(String value) {
        if (TextUtils.isEmpty(value)) return null;
        String[] patterns = {"yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss.SSSXXX"};
        for (String pattern : patterns) {
            try {
                SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.US);
                Calendar calendar = Calendar.getInstance(VIETNAM_TIME_ZONE);
                calendar.setTime(format.parse(value));
                return calendar;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private Map<String, Object> mapValue(Object value) {
        if (!(value instanceof Map)) return new HashMap<>();
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> rowsFrom(Object value) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (value instanceof List) {
            for (Object row : (List<?>) value) {
                if (row instanceof Map) result.add((Map<String, Object>) row);
            }
        }
        return result;
    }

    private String joinValues(Object value, String fallback) {
        if (value instanceof List) {
            List<String> values = new ArrayList<>();
            for (Object item : (List<?>) value) if (item != null) values.add(item.toString());
            return TextUtils.join(",", values);
        }
        return value == null || value.toString().isEmpty() ? fallback : value.toString();
    }

    private List<String> parseCsv(String text) {
        LinkedHashSet<String> values = new LinkedHashSet<>();
        if (text != null) {
            for (String part : text.split(",")) {
                String value = part.trim();
                if (!value.isEmpty()) values.add(value);
            }
        }
        return new ArrayList<>(values);
    }

    private List<String> singleton(String value) {
        List<String> values = new ArrayList<>();
        values.add(value);
        return values;
    }

    private double firstNumber(Map<String, Object> values, String... keys) {
        for (String key : keys) {
            Object value = values.get(key);
            if (value instanceof Number && ((Number) value).doubleValue() > 0) {
                return ((Number) value).doubleValue();
            }
        }
        return 0;
    }

    private double numberValue(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0;
    }

    private String variantKey(String size, String color) {
        return size + "\u0000" + color;
    }

    private String[] splitVariantKey(String key) {
        return key.split("\u0000", 2);
    }

    private Double parseCurrency(String value) {
        if (TextUtils.isEmpty(value)) return null;
        String normalized = value.trim().replace("₫", "").replace("đ", "")
                .replace(".", "").replace(" ", "").replace(",", "");
        try { return Double.parseDouble(normalized); } catch (NumberFormatException e) { return null; }
    }

    private double parseOrZero(String value) {
        Double parsed = parseCurrency(value);
        return parsed == null ? 0 : parsed;
    }

    private String amountText(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private String displayPriceValue(double value) {
        return value > 0 ? amountText(value) : "";
    }

    private String displayPriceValue(Double value) {
        return value == null ? "" : displayPriceValue(value.doubleValue());
    }

    private void setFormEnabled(boolean enabled) {
        setChildrenEnabled(findViewById(R.id.product_editor_content), enabled);
        backButton.setEnabled(enabled);
        cancelButton.setEnabled(enabled);
        saveButton.setEnabled(enabled);
    }

    private void setChildrenEnabled(View view, boolean enabled) {
        view.setEnabled(enabled);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                setChildrenEnabled(group.getChildAt(i), enabled);
            }
        }
    }

    private void finishSaving() {
        isSaving = false;
        setFormEnabled(true);
        saveButton.setText("Lưu sản phẩm");
    }

    private void showError(String message) {
        errorView.setText(message);
        errorView.setOnClickListener(null);
        errorView.setTextColor(getColor(R.color.admin_danger));
        errorView.setBackgroundColor(0xFFFFF1F2);
        errorView.setVisibility(View.VISIBLE);
        scrollView.post(() -> scrollView.smoothScrollTo(0, 0));
    }

    private void showMessage(String message) {
        errorView.setText(message);
        errorView.setOnClickListener(null);
        errorView.setTextColor(getColor(R.color.admin_text_secondary));
        errorView.setBackgroundColor(0xFFF1F5F9);
        errorView.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        errorView.setVisibility(View.GONE);
        errorView.setOnClickListener(null);
        errorView.setTextColor(getColor(R.color.admin_danger));
        errorView.setBackgroundColor(0xFFFFF1F2);
    }

    private String extractSavedId(Map<String, Object> result) {
        String id = SupabaseStore.str(result, "id");
        if (!id.isEmpty()) return id;
        id = SupabaseStore.str(result, "productId");
        if (!id.isEmpty()) return id;
        Map<String, Object> data = mapValue(result.get("data"));
        Map<String, Object> nested = mapValue(result.get("product"));
        if (nested.isEmpty()) nested = mapValue(data.get("product"));
        id = SupabaseStore.str(nested, "id");
        if (id.isEmpty()) id = SupabaseStore.str(data, "id");
        return id;
    }

    private Button smallButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(11);
        button.setMinWidth(dp(56));
        button.setMinHeight(dp(48));
        button.setPadding(dp(8), 0, dp(8), 0);
        button.setBackgroundResource(R.drawable.bg_admin_button_secondary);
        button.setBackgroundTintList(null);
        button.setTextColor(getColor(R.color.admin_accent));
        return button;
    }

    private TextView adminText(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private GradientDrawable adminCardBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), getColor(R.color.admin_border));
        return background;
    }

    private GradientDrawable fieldBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), getColor(R.color.admin_border));
        return background;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCloudChanged() {
        if (!SupabaseStore.admin) finish();
    }

    @Override
    public void onBackPressed() {
        if (isSaving) return;
        super.onBackPressed();
    }

    private static final class BatchControls {
        final boolean salePrice;
        final Set<String> selectedSizes = new LinkedHashSet<>();
        Button sizeButton;
        Spinner colorSpinner;
        EditText priceInput;
        Button applyButton;
        Button resetButton;
        TextView currentPriceView;
        TextView countView;
        BatchControls(boolean salePrice) { this.salePrice = salePrice; }
    }

    private static final class ProductImage {
        final Uri uri;
        final String url;
        String uploadedUrl;
        String objectPath;
        private ProductImage(Uri uri, String url) {
            this.uri = uri;
            this.url = url;
        }
        static ProductImage existing(String url) { return new ProductImage(null, url); }
        static ProductImage local(Uri uri) { return new ProductImage(uri, null); }
    }

    private static final class ImageBytes {
        final byte[] bytes;
        final String contentType;
        final String extension;
        ImageBytes(byte[] bytes, String contentType, String extension) {
            this.bytes = bytes;
            this.contentType = contentType;
            this.extension = extension;
        }
    }
}
