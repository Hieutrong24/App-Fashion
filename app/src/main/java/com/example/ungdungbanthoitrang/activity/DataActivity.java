package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

public class DataActivity extends AppCompatActivity {
    private final Runnable observer = () -> {
        if (!isFinishing() && !isDestroyed()) {
            if (requiresLogin() && !SupabaseStore.ready) {
                startActivity(new Intent(this, DangNhapActivity.class));
                finish();
                return;
            }
            onCloudChanged();
        }
    };

    private final Runnable themeObserver = () -> {
        if (!isFinishing() && !isDestroyed()) {
            runOnUiThread(this::apDungMauGiaoDien);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        QuanLyGiaoDien.khoiTaoGiaoDien(this);
    }

    protected boolean requiresLogin() {
        return true;
    }

    protected void onCloudChanged() {
    }

    protected boolean usesCustomerTheme() {
        return true;
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        CanLeHeThong.apDung(this, findViewById(android.R.id.content));
        apDungMauGiaoDien();
    }

    @Override
    public void setContentView(View view) {
        super.setContentView(view);
        CanLeHeThong.apDung(this, findViewById(android.R.id.content));
        apDungMauGiaoDien();
    }

    @Override
    public void setContentView(View view, ViewGroup.LayoutParams params) {
        super.setContentView(view, params);
        CanLeHeThong.apDung(this, findViewById(android.R.id.content));
        apDungMauGiaoDien();
    }

    protected void apDungMauGiaoDien() {
        if (!usesCustomerTheme()) return;
        int colorNen = QuanLyGiaoDien.getMauNenInt();

        View root = findViewById(android.R.id.content);
        if (root != null) {
            root.setBackgroundColor(colorNen);
            QuanLyGiaoDien.apDungMauChoViewTree(root);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        QuanLyGiaoDien.dangKyLangNghe(themeObserver);
        apDungMauGiaoDien();
        if (requiresLogin() && !SupabaseStore.ready) {
            startActivity(new Intent(this, DangNhapActivity.class));
            finish();
            return;
        }
        SupabaseStore.observe(observer);
    }

    @Override
    protected void onStop() {
        QuanLyGiaoDien.huyLangNghe(themeObserver);
        SupabaseStore.unobserve(observer);
        super.onStop();
    }
}
