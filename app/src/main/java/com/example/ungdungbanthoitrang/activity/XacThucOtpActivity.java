package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

public class XacThucOtpActivity extends DataActivity {
    private static final long RESEND_COOLDOWN_MILLIS = 60_000L;
    private static final String STATE_RESEND_AVAILABLE_AT = "resend_available_at";

    private String email;
    private long resendAvailableAt;
    private CountDownTimer resendCooldown;
    private TextView tvCountdown;
    private TextView tvResend;

    @Override
    protected boolean requiresLogin() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_xac_thuc_otp);

        email = getSharedPreferences("supabase_signup", MODE_PRIVATE)
                .getString("pending_email", "").trim();
        if (savedInstanceState != null) {
            resendAvailableAt = savedInstanceState.getLong(STATE_RESEND_AVAILABLE_AT);
        }

        ImageButton btnBack = findViewById(R.id.btn_quay_lai_xac_thuc);
        TextView tvEmail = findViewById(R.id.tv_thong_tin_nhan_ma);
        tvCountdown = findViewById(R.id.tv_dem_nguoc);
        tvResend = findViewById(R.id.tv_gui_lai_ma);
        Button btnVerified = findViewById(R.id.btn_xac_thuc);

        findViewById(R.id.nhom_o_nhap_otp).setVisibility(View.GONE);
        TextView tvDescription = findViewById(R.id.tv_mo_ta_xac_thuc);
        tvDescription.setText(R.string.mo_ta_xac_thuc_otp);
        tvEmail.setText(email.isEmpty() ? "Không tìm thấy email đăng ký"
                : email);
        tvCountdown.setText("Có thể gửi lại email xác minh");
        tvResend.setText("Gửi lại email xác minh");

        btnBack.setOnClickListener(v -> backToLogin());
        btnVerified.setOnClickListener(v -> backToLogin());
        tvResend.setOnClickListener(v -> resendVerificationEmail());
        updateResendAvailability();
    }

    private void resendVerificationEmail() {
        if (email.isEmpty()) {
            SupabaseStore.message("Không tìm thấy email đăng ký. Hãy đăng ký lại.");
            return;
        }
        if (SystemClock.elapsedRealtime() < resendAvailableAt) {
            updateResendAvailability();
            return;
        }

        tvResend.setEnabled(false);
        tvResend.setText("Đang gửi...");
        SupabaseStore.auth.resendSignUp(email).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                resendAvailableAt = SystemClock.elapsedRealtime() + RESEND_COOLDOWN_MILLIS;
                SupabaseStore.message("Đã gửi lại email xác minh.");
                updateResendAvailability();
            } else {
                tvResend.setEnabled(true);
                tvResend.setText("Gửi lại email xác minh");
                SupabaseStore.error(task.getException());
            }
        });
    }

    private void updateResendAvailability() {
        long remaining = resendAvailableAt - SystemClock.elapsedRealtime();
        if (remaining <= 0) {
            if (resendCooldown != null) {
                resendCooldown.cancel();
                resendCooldown = null;
            }
            tvCountdown.setVisibility(View.GONE);
            tvResend.setVisibility(View.VISIBLE);
            tvResend.setEnabled(true);
            tvResend.setText("Gửi lại email xác minh");
            return;
        }

        tvCountdown.setVisibility(View.VISIBLE);
        tvResend.setVisibility(View.GONE);
        if (resendCooldown != null) resendCooldown.cancel();
        resendCooldown = new CountDownTimer(remaining, 1_000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = (millisUntilFinished + 999L) / 1_000L;
                tvCountdown.setText("Gửi lại email sau " + seconds + " giây");
            }

            @Override
            public void onFinish() {
                resendCooldown = null;
                updateResendAvailability();
            }
        }.start();
    }

    private void backToLogin() {
        startActivity(new Intent(this, DangNhapActivity.class));
        finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putLong(STATE_RESEND_AVAILABLE_AT, resendAvailableAt);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (resendCooldown != null) {
            resendCooldown.cancel();
            resendCooldown = null;
        }
        super.onDestroy();
    }
}
