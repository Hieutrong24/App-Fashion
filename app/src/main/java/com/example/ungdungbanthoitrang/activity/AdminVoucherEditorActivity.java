package com.example.ungdungbanthoitrang.activity;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.core.widget.CompoundButtonCompat;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.example.ungdungbanthoitrang.supabase.SupaDocument;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class AdminVoucherEditorActivity extends DataActivity {
    public static final String EXTRA_VOUCHER_CODE =
            "com.example.ungdungbanthoitrang.EXTRA_VOUCHER_CODE";

    private static final TimeZone VIETNAM_TIME_ZONE = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private ImageButton backButton;
    private TextView titleView;
    private TextView errorView;
    private EditText codeInput;
    private EditText nameInput;
    private EditText valueInput;
    private EditText minimumInput;
    private EditText limitInput;
    private TextView valueLabel;
    private TextView valueUnit;
    private TextView startDateView;
    private TextView startDateError;
    private TextView endDateView;
    private TextView endDateError;
    private RadioGroup typeGroup;
    private CheckBox activeCheck;
    private Button saveButton;
    private Button cancelButton;

    private String voucherCode;
    private Calendar startDate;
    private Calendar endDate;
    private boolean formReady;
    private boolean bindingValues;
    private boolean saving;

    @Override
    protected boolean usesCustomerTheme() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_UngDungBanThoiTrang_Admin);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_voucher_editor);

        if (!SupabaseStore.admin) {
            SupabaseStore.message("Bạn không có quyền quản trị.");
            finish();
            return;
        }

        voucherCode = getIntent().getStringExtra(EXTRA_VOUCHER_CODE);
        bindViews();
        setupListeners();
        titleView.setText(TextUtils.isEmpty(voucherCode) ? "Thêm mã giảm giá" : "Sửa mã giảm giá");
        codeInput.setEnabled(TextUtils.isEmpty(voucherCode));
        if (TextUtils.isEmpty(voucherCode)) {
            initializeNewVoucher();
        } else {
            loadVoucher();
        }
    }

    private void bindViews() {
        backButton = findViewById(R.id.btn_voucher_editor_back);
        titleView = findViewById(R.id.tv_voucher_editor_title);
        errorView = findViewById(R.id.tv_voucher_editor_error);
        codeInput = findViewById(R.id.edt_voucher_code);
        nameInput = findViewById(R.id.edt_voucher_name);
        valueInput = findViewById(R.id.edt_voucher_value);
        minimumInput = findViewById(R.id.edt_voucher_minimum);
        limitInput = findViewById(R.id.edt_voucher_limit);
        valueLabel = findViewById(R.id.tv_voucher_value_label);
        valueUnit = findViewById(R.id.tv_voucher_value_unit);
        startDateView = findViewById(R.id.tv_voucher_start_date);
        startDateError = findViewById(R.id.tv_voucher_start_error);
        endDateView = findViewById(R.id.tv_voucher_end_date);
        endDateError = findViewById(R.id.tv_voucher_end_error);
        typeGroup = findViewById(R.id.group_voucher_type);
        activeCheck = findViewById(R.id.check_voucher_active);
        saveButton = findViewById(R.id.btn_voucher_editor_save);
        cancelButton = findViewById(R.id.btn_voucher_editor_cancel);

        activeCheck.setButtonDrawable(R.drawable.admin_checkbox_button_spaced);
        CompoundButtonCompat.setButtonTintList(activeCheck, null);
    }

    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());
        cancelButton.setOnClickListener(v -> finish());
        saveButton.setOnClickListener(v -> saveVoucher());
        startDateView.setOnClickListener(v -> showDatePicker(true));
        endDateView.setOnClickListener(v -> showDatePicker(false));
        typeGroup.setOnCheckedChangeListener((group, checkedId) -> {
            updateValueMode();
            hideError();
            if (!bindingValues) {
                valueInput.setText("");
                valueInput.setError(null);
            }
        });
        addErrorClearWatcher(codeInput);
        addErrorClearWatcher(nameInput);
        addErrorClearWatcher(valueInput);
        addErrorClearWatcher(minimumInput);
        addErrorClearWatcher(limitInput);
    }

    private void initializeNewVoucher() {
        Calendar now = Calendar.getInstance(VIETNAM_TIME_ZONE);
        startDate = dayAtMidnight(now);
        endDate = (Calendar) startDate.clone();
        endDate.add(Calendar.DAY_OF_MONTH, 30);
        codeInput.setText("");
        nameInput.setText("");
        valueInput.setText("");
        minimumInput.setText("0");
        limitInput.setText("100");
        activeCheck.setChecked(true);
        typeGroup.check(R.id.radio_voucher_amount);
        updateDateLabels();
        updateValueMode();
        formReady = true;
    }

    private void loadVoucher() {
        setFormEnabled(false);
        showError("Đang tải thông tin mã giảm giá...");
        SupabaseStore.db.collection("MaGiamGia").document(voucherCode).get()
                .addOnCompleteListener(this, task -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (!task.isSuccessful()) {
                        showError("Không thể tải mã giảm giá. Vui lòng thử lại.");
                        SupabaseStore.error(task.getException());
                        return;
                    }

                    SupaDocument document = task.getResult();
                    if (document == null || !document.exists()) {
                        showError("Không tìm thấy mã giảm giá này.");
                        return;
                    }

                    try {
                        populateVoucher(document);
                        formReady = true;
                        hideError();
                        setFormEnabled(true);
                        codeInput.setEnabled(false);
                    } catch (IllegalArgumentException exception) {
                        showError(exception.getMessage());
                        SupabaseStore.message(exception.getMessage());
                    }
                });
    }

    private void populateVoucher(SupaDocument document) {
        Map<String, Object> data = document.getData();
        bindingValues = true;
        codeInput.setText(document.getId());
        nameInput.setText(SupabaseStore.str(data, "name"));

        boolean percent = SupabaseStore.bool(data, "percent");
        typeGroup.check(percent ? R.id.radio_voucher_percent : R.id.radio_voucher_amount);
        double apiValue = SupabaseStore.num(data, "value");
        long startMillis = (long) SupabaseStore.num(data, "startAt");
        long endMillis = (long) SupabaseStore.num(data, "endAt");
        if (!data.containsKey("value") || !data.containsKey("minimum")
                || !data.containsKey("limit") || startMillis <= 0L || endMillis <= 0L) {
            bindingValues = false;
            throw new IllegalArgumentException("Dữ liệu mã giảm giá thiếu giá trị hoặc thời gian áp dụng.");
        }
        valueInput.setText(formatNumber(VoucherValue.toDisplayValue(apiValue, percent)));
        minimumInput.setText(formatNumber(SupabaseStore.num(data, "minimum")));
        limitInput.setText(formatNumber(SupabaseStore.num(data, "limit")));
        activeCheck.setChecked(SupabaseStore.bool(data, "active"));
        startDate = calendarFromMillis(startMillis);
        endDate = calendarFromMillis(endMillis);
        updateDateLabels();
        updateValueMode();
        bindingValues = false;
    }

    private void showDatePicker(boolean pickStart) {
        Calendar current = pickStart ? startDate : endDate;
        if (current == null) current = Calendar.getInstance(VIETNAM_TIME_ZONE);
        DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar selected = Calendar.getInstance(VIETNAM_TIME_ZONE);
            selected.set(year, month, dayOfMonth, 0, 0, 0);
            selected.set(Calendar.MILLISECOND, 0);
            if (pickStart) {
                startDate = selected;
                clearDateError(startDateError);
            } else {
                endDate = selected;
                clearDateError(endDateError);
            }
            updateDateLabels();
            hideError();
        }, current.get(Calendar.YEAR), current.get(Calendar.MONTH), current.get(Calendar.DAY_OF_MONTH));
        picker.show();
    }

    private void updateDateLabels() {
        startDateView.setText(formatDate(startDate));
        endDateView.setText(formatDate(endDate));
    }

    private void updateValueMode() {
        boolean percent = typeGroup.getCheckedRadioButtonId() == R.id.radio_voucher_percent;
        valueLabel.setText(percent ? "Tỷ lệ giảm" : "Số tiền giảm");
        valueUnit.setText(percent ? "%" : "₫");
        valueInput.setHint(percent ? "Nhập phần trăm, ví dụ 10" : "Nhập số tiền giảm");
    }

    private void saveVoucher() {
        if (!formReady || saving) return;
        clearFieldErrors();

        String code = codeInput.getText().toString().trim();
        if (TextUtils.isEmpty(code)) {
            failField(codeInput, "Vui lòng nhập mã giảm giá.");
            return;
        }
        String name = nameInput.getText().toString().trim();
        if (TextUtils.isEmpty(name)) {
            failField(nameInput, "Vui lòng nhập tên ưu đãi.");
            return;
        }

        double enteredValue;
        try {
            enteredValue = parseNumber(valueInput);
        } catch (NumberFormatException exception) {
            failField(valueInput, "Nhập giá trị giảm hợp lệ.");
            return;
        }
        boolean percent = typeGroup.getCheckedRadioButtonId() == R.id.radio_voucher_percent;
        if (!isFinite(enteredValue)) {
            failField(valueInput, "Nhập giá trị giảm hợp lệ.");
            return;
        }
        if (percent && (enteredValue <= 0d || enteredValue > 100d)) {
            failField(valueInput, "Phần trăm giảm phải lớn hơn 0 và không quá 100.");
            return;
        }
        if (!percent && enteredValue <= 0d) {
            failField(valueInput, "Số tiền giảm phải lớn hơn 0.");
            return;
        }

        double minimum;
        try {
            minimum = parseNumber(minimumInput);
        } catch (NumberFormatException exception) {
            failField(minimumInput, "Nhập đơn tối thiểu hợp lệ.");
            return;
        }
        if (!isFinite(minimum) || minimum < 0d) {
            failField(minimumInput, "Đơn tối thiểu không được nhỏ hơn 0.");
            return;
        }

        int limit;
        try {
            limit = Integer.parseInt(limitInput.getText().toString().trim());
        } catch (NumberFormatException exception) {
            failField(limitInput, "Nhập số lượt tối đa hợp lệ.");
            return;
        }
        if (limit <= 0) {
            failField(limitInput, "Số lượt tối đa phải lớn hơn 0.");
            return;
        }
        if (startDate == null || endDate == null) {
            if (startDate == null) showDateError(startDateError, "Chọn ngày bắt đầu.");
            if (endDate == null) showDateError(endDateError, "Chọn ngày hết hạn.");
            return;
        }
        if (!isAfterDay(endDate, startDate)) {
            showDateError(endDateError, "Ngày hết hạn phải sau ngày bắt đầu.");
            endDateView.requestFocus();
            return;
        }

        Map<String, Object> payload = VoucherValue.toSavePayload(
                TextUtils.isEmpty(voucherCode) ? code : voucherCode,
                name,
                enteredValue,
                percent,
                minimum,
                limit,
                dayStartMillis(startDate),
                dayEndMillis(endDate),
                activeCheck.isChecked()
        );
        payload.put("operation", TextUtils.isEmpty(voucherCode) ? "create" : "update");
        setSaving(true);
        SupabaseStore.call("manageVoucher", payload).addOnCompleteListener(this, task -> {
            setSaving(false);
            if (!task.isSuccessful()) {
                String error = task.getException() == null ? "" : task.getException().getMessage();
                if (error != null && error.contains("Mã giảm giá đã tồn tại")) {
                    failField(codeInput, "Mã giảm giá đã tồn tại. Vui lòng chọn mã khác.");
                } else {
                    showError("Không thể lưu mã giảm giá. Dữ liệu đã nhập được giữ lại.");
                }
                SupabaseStore.error(task.getException());
                return;
            }

            setResult(RESULT_OK);
            SupabaseStore.message("Đã lưu mã giảm giá.");
            finish();
        });
    }

    private void setFormEnabled(boolean enabled) {
        codeInput.setEnabled(enabled && TextUtils.isEmpty(voucherCode));
        nameInput.setEnabled(enabled);
        valueInput.setEnabled(enabled);
        minimumInput.setEnabled(enabled);
        limitInput.setEnabled(enabled);
        typeGroup.setEnabled(enabled);
        for (int i = 0; i < typeGroup.getChildCount(); i++) {
            typeGroup.getChildAt(i).setEnabled(enabled);
        }
        activeCheck.setEnabled(enabled);
        startDateView.setEnabled(enabled);
        endDateView.setEnabled(enabled);
        saveButton.setEnabled(enabled);
    }

    private void setSaving(boolean isSaving) {
        saving = isSaving;
        saveButton.setEnabled(!isSaving);
        saveButton.setText(isSaving ? "Đang lưu..." : "Lưu mã giảm giá");
    }

    private void clearFieldErrors() {
        codeInput.setError(null);
        nameInput.setError(null);
        valueInput.setError(null);
        minimumInput.setError(null);
        limitInput.setError(null);
        clearDateError(startDateError);
        clearDateError(endDateError);
    }

    private void failField(EditText field, String message) {
        field.setError(message);
        field.requestFocus();
    }

    private void showDateError(TextView errorView, String message) {
        errorView.setText(message);
        errorView.setVisibility(View.VISIBLE);
    }

    private void clearDateError(TextView errorView) {
        errorView.setText("");
        errorView.setVisibility(View.GONE);
    }

    private double parseNumber(EditText field) {
        String value = field.getText().toString().trim().replace(',', '.');
        if (TextUtils.isEmpty(value)) throw new NumberFormatException("Empty number");
        return Double.parseDouble(value);
    }

    private boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    private void addErrorClearWatcher(EditText field) {
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                field.setError(null);
                hideError();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private Calendar calendarFromMillis(long millis) {
        Calendar calendar = Calendar.getInstance(VIETNAM_TIME_ZONE);
        calendar.setTimeInMillis(millis);
        return dayAtMidnight(calendar);
    }

    private Calendar dayAtMidnight(Calendar source) {
        Calendar day = Calendar.getInstance(VIETNAM_TIME_ZONE);
        day.setTimeInMillis(source.getTimeInMillis());
        day.set(Calendar.HOUR_OF_DAY, 0);
        day.set(Calendar.MINUTE, 0);
        day.set(Calendar.SECOND, 0);
        day.set(Calendar.MILLISECOND, 0);
        return day;
    }

    private boolean isAfterDay(Calendar candidate, Calendar reference) {
        Calendar candidateDay = dayAtMidnight(candidate);
        Calendar referenceDay = dayAtMidnight(reference);
        return candidateDay.after(referenceDay);
    }

    private long dayStartMillis(Calendar day) {
        return dayAtMidnight(day).getTimeInMillis();
    }

    private long dayEndMillis(Calendar day) {
        Calendar end = dayAtMidnight(day);
        end.add(Calendar.DAY_OF_MONTH, 1);
        end.add(Calendar.MILLISECOND, -1);
        return end.getTimeInMillis();
    }

    private String formatDate(Calendar date) {
        SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy", Locale.ROOT);
        formatter.setTimeZone(VIETNAM_TIME_ZONE);
        return formatter.format(date.getTime());
    }

    private String formatNumber(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private void showError(String message) {
        errorView.setText(message);
        errorView.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        errorView.setText("");
        errorView.setVisibility(View.GONE);
    }
}
