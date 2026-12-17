package com.example.ungdungbanthoitrang.activity;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VoucherValueTest {
    @Test
    public void percentageUsesWholeNumberInFormAndFractionInApi() {
        assertEquals(10d, VoucherValue.toDisplayValue(0.1d, true), 0.000001d);
        assertEquals(0.1d, VoucherValue.toApiValue(10d, true), 0.000001d);
    }

    @Test
    public void fixedAmountIsUnchangedBetweenFormAndApi() {
        assertEquals(50000d, VoucherValue.toDisplayValue(50000d, false), 0.000001d);
        assertEquals(50000d, VoucherValue.toApiValue(50000d, false), 0.000001d);
    }

    @Test
    public void percentVoucherPayloadUsesFractionForTenPercent() {
        Map<String, Object> payload = VoucherValue.toSavePayload(
                "SAVE10", "Giảm 10%", 10d, true, 100000d, 25, 1000L, 2000L, true);

        assertEquals(0.1d, (Double) payload.get("value"), 0.000001d);
        assertEquals(Boolean.TRUE, payload.get("percent"));
    }

    @Test
    public void fixedVoucherPayloadKeepsDongAmount() {
        Map<String, Object> payload = VoucherValue.toSavePayload(
                "SAVE50K", "Giảm 50.000 đồng", 50000d, false, 100000d, 25, 1000L, 2000L, true);

        assertEquals(50000d, (Double) payload.get("value"), 0.000001d);
        assertEquals(Boolean.FALSE, payload.get("percent"));
        assertTrue(payload.containsKey("startAt"));
        assertTrue(payload.containsKey("endAt"));
    }
}
