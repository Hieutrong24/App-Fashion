package com.example.ungdungbanthoitrang.activity;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public enum PromotionType {
    FIXED_PRICE("FIXED_PRICE", "Nhập giá sau giảm", "₫"),
    AMOUNT("AMOUNT", "Giảm số tiền cố định", "₫"),
    PERCENT("PERCENT", "Giảm theo phần trăm", "%");

    public final String apiCode;
    public final String label;
    public final String unit;

    PromotionType(String apiCode, String label, String unit) {
        this.apiCode = apiCode;
        this.label = label;
        this.unit = unit;
    }

    public static PromotionType fromApiCode(String apiCode) {
        for (PromotionType type : values()) {
            if (type.apiCode.equals(apiCode)) return type;
        }
        throw new IllegalArgumentException("Loại giảm giá không được hỗ trợ: "
                + (apiCode == null || apiCode.isEmpty() ? "(trống)" : apiCode));
    }

    public static PromotionType fromApiPromotion(Object promotion) {
        if (promotion == null) return null;
        if (!(promotion instanceof Map)) {
            throw new IllegalArgumentException("Cấu hình giảm giá trả về không đúng định dạng.");
        }
        Object apiCode = ((Map<?, ?>) promotion).get("type");
        return fromApiCode(apiCode == null ? null : apiCode.toString());
    }

    public static Map<String, Object> toApiPromotion(PromotionType type, Double value,
                                                      String startAt, String endAt) {
        if (type == null) return null;
        if (value == null) {
            throw new IllegalArgumentException("Cấu hình giảm giá thiếu giá trị.");
        }
        Map<String, Object> promotion = new LinkedHashMap<>();
        promotion.put("type", type.apiCode);
        promotion.put("value", value);
        if (startAt != null || endAt != null) {
            if (startAt == null || endAt == null) {
                throw new IllegalArgumentException("Lịch giảm giá cần đủ thời điểm bắt đầu và kết thúc.");
            }
            promotion.put("startAt", startAt);
            promotion.put("endAt", endAt);
        }
        return promotion;
    }

    public static String formatVnd(double value) {
        return String.format(Locale.ROOT, "%,d ₫", (long) value).replace(',', '.');
    }

    public double salePrice(double regularPrice, double value) {
        switch (this) {
            case FIXED_PRICE:
                return value;
            case AMOUNT:
                return regularPrice - value;
            case PERCENT:
                return regularPrice * (1d - value / 100d);
            default:
                throw new IllegalStateException("Loại giảm giá không hợp lệ.");
        }
    }

    @Override
    public String toString() {
        return label;
    }
}
