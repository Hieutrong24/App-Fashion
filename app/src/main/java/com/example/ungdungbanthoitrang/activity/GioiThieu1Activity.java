package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import com.example.ungdungbanthoitrang.R;

public class GioiThieu1Activity extends DataActivity {

    private Button btnTiepTuc;
    private TextView tvBoQua;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gioi_thieu_1);

        btnTiepTuc = findViewById(R.id.btn_tiep_tuc);
        tvBoQua = findViewById(R.id.tv_bo_qua);

        btnTiepTuc.setOnClickListener(v -> {
            Intent intent = new Intent(GioiThieu1Activity.this, GioiThieu2Activity.class);
            startActivity(intent);
        });

        tvBoQua.setOnClickListener(v -> {
            getSharedPreferences("app_settings", MODE_PRIVATE)
                    .edit()
                    .putBoolean("onboarding_seen", true)
                    .apply();

            Intent intent = new Intent(GioiThieu1Activity.this, DangNhapActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override protected boolean requiresLogin(){return false;}
}
