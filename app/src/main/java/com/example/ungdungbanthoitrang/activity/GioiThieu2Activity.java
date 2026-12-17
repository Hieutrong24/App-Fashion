package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import com.example.ungdungbanthoitrang.R;

public class GioiThieu2Activity extends DataActivity {

    private Button btnTiepTuc;
    private ImageButton btnQuayLai;
    private TextView tvBoQua;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gioi_thieu_2);

        btnTiepTuc = findViewById(R.id.btn_tiep_tuc);
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        tvBoQua = findViewById(R.id.tv_bo_qua);

        btnTiepTuc.setOnClickListener(v -> {
            Intent intent = new Intent(GioiThieu2Activity.this, GioiThieu3Activity.class);
            startActivity(intent);
        });

        btnQuayLai.setOnClickListener(v -> finish());

        tvBoQua.setOnClickListener(v -> {
            getSharedPreferences("app_settings", MODE_PRIVATE)
                    .edit()
                    .putBoolean("onboarding_seen", true)
                    .apply();

            Intent intent = new Intent(GioiThieu2Activity.this, DangNhapActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override protected boolean requiresLogin(){return false;}
}
