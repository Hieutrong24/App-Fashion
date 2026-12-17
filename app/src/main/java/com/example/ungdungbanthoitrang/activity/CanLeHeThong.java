package com.example.ungdungbanthoitrang.activity;

import android.app.Activity;
import android.view.View;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class CanLeHeThong {
    public static void apDung(Activity manHinh, View giaoDien) {
        WindowCompat.setDecorFitsSystemWindows(manHinh.getWindow(), false);
        int trai = giaoDien.getPaddingLeft();
        int tren = giaoDien.getPaddingTop();
        int phai = giaoDien.getPaddingRight();
        int duoi = giaoDien.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(giaoDien, (view, insets) -> {
            Insets thanhHeThong = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() |
                    WindowInsetsCompat.Type.displayCutout() |
                    WindowInsetsCompat.Type.ime()
            );
            view.setPadding(
                    trai + thanhHeThong.left,
                    tren + thanhHeThong.top,
                    phai + thanhHeThong.right,
                    duoi + thanhHeThong.bottom
            );
            return insets;
        });
        ViewCompat.requestApplyInsets(giaoDien);
    }
}