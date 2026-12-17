package com.example.ungdungbanthoitrang.activity;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

public class PromotionTypeTest {
    @Test
    public void mapsApiCodesIndependentlyOfLabels() {
        assertEquals(PromotionType.FIXED_PRICE, PromotionType.fromApiCode("FIXED_PRICE"));
        assertEquals(PromotionType.AMOUNT, PromotionType.fromApiCode("AMOUNT"));
        assertEquals(PromotionType.PERCENT, PromotionType.fromApiCode("PERCENT"));
        assertEquals("FIXED_PRICE", PromotionType.FIXED_PRICE.apiCode);
        assertEquals("AMOUNT", PromotionType.AMOUNT.apiCode);
        assertEquals("PERCENT", PromotionType.PERCENT.apiCode);
        assertEquals("Nhập giá sau giảm", PromotionType.FIXED_PRICE.label);
        assertEquals("Giảm số tiền cố định", PromotionType.AMOUNT.label);
        assertEquals("Giảm theo phần trăm", PromotionType.PERCENT.label);
        assertEquals("₫", PromotionType.fromApiCode("FIXED_PRICE").unit);
        assertEquals("₫", PromotionType.fromApiCode("AMOUNT").unit);
        assertEquals("%", PromotionType.fromApiCode("PERCENT").unit);
    }

    @Test
    public void calculatesSalePriceForEachApiType() {
        assertEquals(96773d, PromotionType.fromApiCode("FIXED_PRICE")
                .salePrice(113850d, 96773d), 0d);
        assertEquals("96.773 ₫", PromotionType.formatVnd(96773d));
        assertEquals(249990d, PromotionType.fromApiCode("AMOUNT")
                .salePrice(250000d, 10d), 0d);
        assertEquals(225000d, PromotionType.fromApiCode("PERCENT")
                .salePrice(250000d, 10d), 0d);
        assertEquals(252000d, PromotionType.fromApiCode("PERCENT")
                .salePrice(280000d, 10d), 0d);
    }

    @Test
    public void preservesPromotionCodeValueAndScheduleAcrossReadAndWrite() {
        Map<String, Object> apiPromotion = new LinkedHashMap<>();
        apiPromotion.put("type", "FIXED_PRICE");
        apiPromotion.put("value", 96773);
        apiPromotion.put("startAt", "2026-12-01T00:00:00+07:00");
        apiPromotion.put("endAt", "2026-12-31T23:59:00+07:00");

        PromotionType type = PromotionType.fromApiPromotion(apiPromotion);
        Map<String, Object> saved = PromotionType.toApiPromotion(type, 96773d,
                (String) apiPromotion.get("startAt"), (String) apiPromotion.get("endAt"));

        assertEquals("FIXED_PRICE", saved.get("type"));
        assertEquals(96773d, ((Number) saved.get("value")).doubleValue(), 0d);
        assertEquals(apiPromotion.get("startAt"), saved.get("startAt"));
        assertEquals(apiPromotion.get("endAt"), saved.get("endAt"));
    }

    @Test
    public void nullPromotionMeansNoDiscount() {
        assertNull(PromotionType.fromApiPromotion(null));
        assertNull(PromotionType.toApiPromotion(null, null, null, null));
    }

    @Test
    public void rejectsUnknownApiCode() {
        try {
            PromotionType.fromApiCode("UNRECOGNIZED");
            fail("Unknown API promotion codes must not fall back to another type.");
        } catch (IllegalArgumentException expected) {
            assertEquals("Loại giảm giá không được hỗ trợ: UNRECOGNIZED",
                    expected.getMessage());
        }
    }
}
