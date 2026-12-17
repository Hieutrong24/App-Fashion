package com.example.ungdungbanthoitrang.model;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SanPhamTonKhoTest {

    @Test
    public void showsAvailabilityForEachSizeColorCombination() {
        SanPham product = new SanPham("Áo", "100000", 0, false);
        product.setTonKhoBienThe(Arrays.asList(
                bienThe("S", "Đen", 0), bienThe("S", "Trắng", 4), bienThe("M", "Đen", 3)));

        assertTrue(product.coTheChonBienThe("S", ""));
        assertTrue(product.coTheChonBienThe("", "Đen"));
        assertTrue(product.coTheChonBienThe("S", "Trắng"));
        assertFalse(product.coTheChonBienThe("S", "Đen"));
        assertFalse(product.coTheChonBienThe("M", "Trắng"));
        assertFalse(product.coTheChonBienThe("L", ""));
    }

    @Test
    public void updatesOptionsWhenTheSelectedVariantSellsOutOrRestocks() {
        SanPham product = new SanPham("Áo", "100000", 0, false);
        product.setTonKhoBienThe(Collections.singletonList(bienThe("S", "Đen", 1)));
        product.capNhatTonKhoBienThe("S", "Đen", 0);
        assertFalse(product.coTheChonBienThe("", ""));
        assertFalse(product.coTheChonBienThe("S", "Đen"));

        product.capNhatTonKhoBienThe("S", "Đen", 2);
        assertTrue(product.coTheChonBienThe("S", "Đen"));
    }

    @Test
    public void unknownInventoryKeepsOptionsSelectableUntilVerified() {
        SanPham product = new SanPham("Áo", "100000", 0, false);
        assertTrue(product.coTheChonBienThe("S", "Đen"));
        product.capNhatTonKhoBienThe("S", "Đen", 0);
        assertFalse(product.coTheChonBienThe("S", "Đen"));
        assertTrue(product.coTheChonBienThe("S", "Trắng"));
    }

    @Test
    public void subtractsCartQuantityFromStockAndRespectsCartLimit() {
        assertEquals(1, SanPham.soLuongCoTheThem(3, 2));
        assertEquals(0, SanPham.soLuongCoTheThem(3, 3));
        assertEquals(0, SanPham.soLuongCoTheThem(2, 4));
        assertEquals(1, SanPham.soLuongCoTheThem(120, 98));
    }

    private static Map<String, Object> bienThe(String size, String color, int stock) {
        Map<String, Object> row = new HashMap<>();
        row.put("size", size);
        row.put("color", color);
        row.put("stock", stock);
        return row;
    }
}
