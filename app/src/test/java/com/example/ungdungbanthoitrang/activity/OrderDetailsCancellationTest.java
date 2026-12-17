package com.example.ungdungbanthoitrang.activity;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OrderDetailsCancellationTest {

    @Test
    public void paidVnpayOrdersBeforeShippingOpenReconciliation() {
        assertTrue(OrderDetailsActivity.requiresVnpayRefund("Chờ xác nhận", "VNPAY", "success"));
        assertTrue(OrderDetailsActivity.requiresVnpayRefund("Đang xử lý", "VNPAY", "DA_THANH_TOAN"));
    }

    @Test
    public void unpaidOrdersAndOtherPaymentMethodsUseRegularCancellation() {
        assertFalse(OrderDetailsActivity.requiresVnpayRefund("Chờ xác nhận", "VNPAY", "pending"));
        assertFalse(OrderDetailsActivity.requiresVnpayRefund("Đang xử lý", "COD", "success"));
    }

    @Test
    public void shippedOrRefundedOrdersDoNotStartVnpayCancellation() {
        assertFalse(OrderDetailsActivity.requiresVnpayRefund("Đang giao", "VNPAY", "success"));
        assertFalse(OrderDetailsActivity.requiresVnpayRefund("Đã giao", "VNPAY", "success"));
        assertFalse(OrderDetailsActivity.requiresVnpayRefund("Chờ xác nhận", "VNPAY", "refunded"));
    }
}
