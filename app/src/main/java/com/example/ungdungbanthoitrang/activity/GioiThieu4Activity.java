package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;

import com.example.ungdungbanthoitrang.R;

public class GioiThieu4Activity extends DataActivity {

    private Button btnBatDau;
    private ImageButton btnQuayLai;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gioi_thieu_4);

        btnBatDau = findViewById(R.id.btn_bat_dau);
        btnQuayLai = findViewById(R.id.btn_quay_lai);

        btnBatDau.setOnClickListener(v -> {
            getSharedPreferences("app_settings", MODE_PRIVATE)
                    .edit()
                    .putBoolean("onboarding_seen", true)
                    .apply();

            Intent intent = new Intent(GioiThieu4Activity.this, DangNhapActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        btnQuayLai.setOnClickListener(v -> finish());
    }

    @Override protected boolean requiresLogin(){return false;}
}
