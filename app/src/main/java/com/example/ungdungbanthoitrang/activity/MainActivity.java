package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

public class MainActivity extends DataActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        kiemTraPhienVaDieuHuong();
    }

    private void kiemTraPhienVaDieuHuong() {
        // 1. If user is already logged in with verified email, automatically restore session and go to Home/Admin
        if (SupabaseStore.auth != null && SupabaseStore.auth.getCurrentUser() != null && SupabaseStore.auth.getCurrentUser().isEmailVerified()) {
            if (SupabaseStore.ready) {
                chuyenManHinh(SupabaseStore.admin ? AdminActivity.class : TrangChuActivity.class);
                return;
            }

            SupabaseStore.auth.getCurrentUser().reload().continueWithTask(t -> {
                if (!t.isSuccessful()) throw java.util.Objects.requireNonNull(t.getException());
                return SupabaseStore.loadSession();
            }).addOnCompleteListener(this, task -> {
                if (task.isSuccessful() && SupabaseStore.ready) {
                    chuyenManHinh(SupabaseStore.admin ? AdminActivity.class : TrangChuActivity.class);
                } else {
                    SupabaseStore.signOut();
                    chuyenDenWelcomeHoacDangNhap();
                }
            });
            return;
        }

        // 2. If no active session, check onboarding
        chuyenDenWelcomeHoacDangNhap();
    }

    private void chuyenDenWelcomeHoacDangNhap() {
        SharedPreferences prefs = getSharedPreferences("app_settings", MODE_PRIVATE);
        boolean daXemGioiThieu = prefs.getBoolean("onboarding_seen", false);

        if (!daXemGioiThieu) {
            chuyenManHinh(GioiThieu1Activity.class);
        } else {
            chuyenManHinh(DangNhapActivity.class);
        }
    }

    private void chuyenManHinh(Class<?> target) {
        Intent intent = new Intent(this, target);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected boolean requiresLogin() {
        return false;
    }
}
