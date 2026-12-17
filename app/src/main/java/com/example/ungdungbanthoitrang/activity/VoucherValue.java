package com.example.ungdungbanthoitrang.activity;

import java.util.LinkedHashMap;
import java.util.Map;

final class VoucherValue {
    private VoucherValue() {}

    static double toDisplayValue(double apiValue, boolean percent) {
        return percent ? apiValue * 100d : apiValue;
    }

    static double toApiValue(double displayValue, boolean percent) {
        return percent ? displayValue / 100d : displayValue;
    }

    static Map<String, Object> toSavePayload(String code, String name, double displayValue,
                                             boolean percent, double minimum, int limit,
                                             long startAt, long endAt, boolean active) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("code", code);
        payload.put("name", name);
        payload.put("value", toApiValue(displayValue, percent));
        payload.put("minimum", minimum);
        payload.put("limit", limit);
        payload.put("startAt", startAt);
        payload.put("endAt", endAt);
        payload.put("percent", percent);
        payload.put("active", active);
        return payload;
    }
}
