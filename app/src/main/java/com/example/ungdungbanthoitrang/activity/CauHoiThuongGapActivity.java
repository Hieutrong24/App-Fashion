package com.example.ungdungbanthoitrang.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.FaqAdapter;
import com.example.ungdungbanthoitrang.model.CauHoi;

import java.util.ArrayList;
import java.util.List;

public class CauHoiThuongGapActivity extends DataActivity {

    private ImageButton btnQuayLaiCauHoi;
    private EditText edtTimKiemCauHoi;
    private RecyclerView dsCauHoi;
    private LinearLayout khungFaqTrong;

    private TextView faqTatCa, faqTaiKhoan, faqDatHang, faqThanhToan, faqVanChuyen, faqDoiTra;

    private FaqAdapter adapter;
    private List<CauHoi> listTatCa;
    private List<CauHoi> listHienTai;
    private String danhMucChon = "Tất cả";
    private String tuKhoaTimKiem = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cau_hoi_thuong_gap);
        layDuLieuIntent();
        anhXaViews();
        khoiTaoDuLieu();
        caiDatDanhSach();
        caiDatSuKien();
    }

    private void layDuLieuIntent() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("DANH_MUC_FAQ")) {
            String ma = intent.getStringExtra("DANH_MUC_FAQ");
            if ("TAI_KHOAN".equals(ma)) danhMucChon = "Tài khoản";
            else if ("DAT_HANG".equals(ma)) danhMucChon = "Đặt hàng";
            else if ("THANH_TOAN".equals(ma)) danhMucChon = "Thanh toán";
            else if ("VAN_CHUYEN".equals(ma)) danhMucChon = "Vận chuyển";
            else if ("DOI_TRA".equals(ma)) danhMucChon = "Đổi trả";
        }
    }

    private void anhXaViews() {
        btnQuayLaiCauHoi = findViewById(R.id.btn_quay_lai_cau_hoi);
        edtTimKiemCauHoi = findViewById(R.id.edt_tim_kiem_cau_hoi);
        dsCauHoi = findViewById(R.id.ds_cau_hoi);
        khungFaqTrong = findViewById(R.id.khung_faq_trong);

        faqTatCa = findViewById(R.id.faq_tat_ca);
        faqTaiKhoan = findViewById(R.id.faq_tai_khoan);
        faqDatHang = findViewById(R.id.faq_dat_hang);
        faqThanhToan = findViewById(R.id.faq_thanh_toan);
        faqVanChuyen = findViewById(R.id.faq_van_chuyen);
        faqDoiTra = findViewById(R.id.faq_doi_tra);
    }

    private void khoiTaoDuLieu() {
        listTatCa = new ArrayList<>();
        listTatCa.add(new CauHoi("Tài khoản", "Làm thế nào để đăng ký tài khoản?", "Bạn có thể nhấn vào biểu tượng tài khoản ở thanh điều hướng dưới hoặc vào mục Tài khoản cá nhân để tiến hành đăng ký tài khoản mới bằng email hoặc số điện thoại."));
        listTatCa.add(new CauHoi("Tài khoản", "Tôi quên mật khẩu thì phải làm sao?", "Tại màn hình Đăng nhập, bạn nhấn vào liên kết 'Quên mật khẩu?', sau đó nhập email đã đăng ký để nhận mã OTP khôi phục mật khẩu."));
        listTatCa.add(new CauHoi("Đặt hàng", "Làm thế nào để đặt hàng?", "Bạn chọn sản phẩm yêu thích, chọn kích cỡ và màu sắc, nhấn 'Thêm vào giỏ hàng' rồi tiến hành các bước thanh toán và xác nhận đơn hàng."));
        listTatCa.add(new CauHoi("Đặt hàng", "Tôi có thể kiểm tra trạng thái đơn hàng ở đâu?", "Bạn có thể vào mục 'Tài khoản cá nhân' -> 'Đơn hàng của tôi' để theo dõi chi tiết trạng thái từng đơn hàng."));
        listTatCa.add(new CauHoi("Thanh toán", "Ứng dụng hỗ trợ những phương thức thanh toán nào?", "Ứng dụng hỗ trợ thanh toán khi nhận hàng (COD), chuyển khoản ngân hàng, ví điện tử (MoMo, ZaloPay) và thẻ quốc tế."));
        listTatCa.add(new CauHoi("Vận chuyển", "Làm thế nào để theo dõi đơn hàng?", "Trong chi tiết đơn hàng, bạn nhấn nút 'Theo dõi đơn hàng' để xem chi tiết timeline các mốc vận chuyển."));
        listTatCa.add(new CauHoi("Đổi trả", "Làm thế nào để yêu cầu đổi hoặc trả hàng?", "Bạn có thể liên hệ với bộ phận CSKH qua mục 'Hỗ trợ khách hàng' (Chat) trong vòng 7 ngày kể từ khi nhận hàng để được hướng dẫn đổi trả."));
    }

    private void caiDatDanhSach() {
        listHienTai = new ArrayList<>();
        locDuLieu();

        adapter = new FaqAdapter(listHienTai);
        dsCauHoi.setLayoutManager(new LinearLayoutManager(this));
        dsCauHoi.setAdapter(adapter);

        
        TextView[] chips = {faqTatCa, faqTaiKhoan, faqDatHang, faqThanhToan, faqVanChuyen, faqDoiTra};
        String[] danhMucs = {"Tất cả", "Tài khoản", "Đặt hàng", "Thanh toán", "Vận chuyển", "Đổi trả"};
        for (int i = 0; i < danhMucs.length; i++) {
            if (danhMucs[i].equals(danhMucChon)) {
                highlightChip(chips, i);
                break;
            }
        }
    }

    private void caiDatSuKien() {
        btnQuayLaiCauHoi.setOnClickListener(v -> finish());

        TextView[] chips = {faqTatCa, faqTaiKhoan, faqDatHang, faqThanhToan, faqVanChuyen, faqDoiTra};
        String[] danhMucs = {"Tất cả", "Tài khoản", "Đặt hàng", "Thanh toán", "Vận chuyển", "Đổi trả"};

        for (int i = 0; i < chips.length; i++) {
            final int index = i;
            chips[i].setOnClickListener(v -> {
                danhMucChon = danhMucs[index];
                highlightChip(chips, index);
                locDuLieu();
            });
        }

        edtTimKiemCauHoi.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tuKhoaTimKiem = s.toString().trim().toLowerCase();
                locDuLieu();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    private void highlightChip(TextView[] chips, int selectedIndex) {
        for (int i = 0; i < chips.length; i++) {
            if (i == selectedIndex) {
                chips[i].setBackgroundResource(R.drawable.bg_chip_chon);
                chips[i].setTextColor(Color.WHITE);
            } else {
                chips[i].setBackgroundResource(R.drawable.bg_chip_khong_chon);
                chips[i].setTextColor(ContextCompat.getColor(this, R.color.mau_chu_chinh));
            }
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private void locDuLieu() {
        listHienTai.clear();
        for (CauHoi ch : listTatCa) {
            boolean khopDanhMuc = "Tất cả".equals(danhMucChon) || ch.getDanhMuc().equalsIgnoreCase(danhMucChon);
            boolean khopTuKhoa = tuKhoaTimKiem.isEmpty() || ch.getCauHoi().toLowerCase().contains(tuKhoaTimKiem) || ch.getCauTraLoi().toLowerCase().contains(tuKhoaTimKiem);

            if (khopDanhMuc && khopTuKhoa) {
                listHienTai.add(ch);
            }
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        if (listHienTai.isEmpty()) {
            dsCauHoi.setVisibility(View.GONE);
            khungFaqTrong.setVisibility(View.VISIBLE);
        } else {
            dsCauHoi.setVisibility(View.VISIBLE);
            khungFaqTrong.setVisibility(View.GONE);
        }
    }
}
