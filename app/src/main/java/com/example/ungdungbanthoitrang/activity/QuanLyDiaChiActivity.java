package com.example.ungdungbanthoitrang.activity;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.DiaChiAdapter;
import com.example.ungdungbanthoitrang.model.DiaChiItem;
import com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

import java.util.List;

public class QuanLyDiaChiActivity extends DataActivity {

    private ImageButton btnQuayLai;
    private RecyclerView rvDanhSachDiaChi;
    private android.widget.Button btnThemDiaChi;
    private TextView txtDanhSachTrong;
    private LinearLayout khungDiaChiTrong;
    private DiaChiAdapter adapter;
    private List<DiaChiItem> danhSachDiaChi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quan_ly_dia_chi);
        btnQuayLai = findViewById(R.id.btn_quay_lai);
        rvDanhSachDiaChi = findViewById(R.id.rv_danh_sach_dia_chi);
        btnThemDiaChi = findViewById(R.id.btn_them_dia_chi);
        txtDanhSachTrong = findViewById(R.id.txt_danh_sach_trong);
        khungDiaChiTrong = findViewById(R.id.khung_dia_chi_trong);
        danhSachDiaChi = QuanLyTaiKhoanTam.getDanhSachDiaChi();
        adapter = new DiaChiAdapter(danhSachDiaChi, new DiaChiAdapter.OnDiaChiListener() {
            @Override
            public void onChinhSua(DiaChiItem item, int position) {
                hienThiDialogThemSua(item);
            }

            @Override
            public void onXoa(DiaChiItem item, int position) {
                xacNhanXoa(item);
            }

            @Override
            public void onDatMacDinh(DiaChiItem item, int position) {
                datMacDinh(item);
            }
        });
        rvDanhSachDiaChi.setLayoutManager(new LinearLayoutManager(this));
        rvDanhSachDiaChi.setAdapter(adapter);
        btnQuayLai.setOnClickListener(v -> finish());
        btnThemDiaChi.setOnClickListener(v -> hienThiDialogThemSua(null));
        kiemTraTrangThaiTrong();
        SupabaseStore.refreshAddresses().addOnCompleteListener(this, task -> {
            if (!task.isSuccessful()) {
                SupabaseStore.error(task.getException());
                return;
            }
            capNhatDanhSach();
        });
    }

    private void xacNhanXoa(DiaChiItem item) {
        new AlertDialog.Builder(this)
                .setTitle("Xóa địa chỉ")
                .setMessage("Bạn có chắc chắn muốn xóa địa chỉ này?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) ->
                        SupabaseStore.deleteAddress(item.getMaDiaChi()).addOnCompleteListener(this, task -> {
                            if (!task.isSuccessful()) {
                                SupabaseStore.error(task.getException());
                                return;
                            }
                            capNhatDanhSach();
                            Toast.makeText(this, "Đã xóa địa chỉ", Toast.LENGTH_SHORT).show();
                        }))
                .show();
    }

    private void datMacDinh(DiaChiItem item) {
        SupabaseStore.setDefaultAddress(item.getMaDiaChi()).addOnCompleteListener(this, task -> {
            if (!task.isSuccessful()) {
                SupabaseStore.error(task.getException());
                return;
            }
            capNhatDanhSach();
            Toast.makeText(this, "Đã đặt làm địa chỉ mặc định", Toast.LENGTH_SHORT).show();
        });
    }

    private void hienThiDialogThemSua(DiaChiItem itemSua) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(itemSua == null ? "Thêm địa chỉ mới" : "Chỉnh sửa địa chỉ");
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding / 2, padding, 0);

        EditText edtTen = field("Họ và tên người nhận", itemSua == null ? "" : itemSua.getTenNguoiNhan());
        EditText edtSdt = field("Số điện thoại", itemSua == null ? "" : itemSua.getSoDienThoai());
        edtSdt.setInputType(InputType.TYPE_CLASS_PHONE);
        EditText edtChiTiet = field("Địa chỉ chi tiết", itemSua == null ? "" : itemSua.getDiaChiChiTiet());
        EditText edtLoai = field("Loại địa chỉ (Nhà riêng / Văn phòng)",
                itemSua == null ? "Nhà riêng" : itemSua.getLoaiDiaChi());
        layout.addView(edtTen);
        layout.addView(edtSdt);
        layout.addView(edtChiTiet);
        layout.addView(edtLoai);

        builder.setView(layout).setNegativeButton("Hủy", null).setPositiveButton("Lưu", null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = edtTen.getText().toString().trim();
            String phone = edtSdt.getText().toString().trim();
            String detail = edtChiTiet.getText().toString().trim();
            String type = edtLoai.getText().toString().trim();
            if (name.length() < 2) {
                edtTen.setError("Tên người nhận phải có ít nhất 2 ký tự.");
                return;
            }
            if (!phone.matches("[+]?[0-9]{9,15}")) {
                edtSdt.setError("Số điện thoại không hợp lệ");
                return;
            }
            if (detail.length() < 5) {
                edtChiTiet.setError("Địa chỉ phải có ít nhất 5 ký tự.");
                return;
            }
            if (type.isEmpty()) type = "Nhà riêng";
            boolean hasDefault = false;
            for (DiaChiItem addressItem : danhSachDiaChi) {
                if (addressItem.isMacDinh()) {
                    hasDefault = true;
                    break;
                }
            }
            boolean isDefault = itemSua != null ? itemSua.isMacDinh() : !hasDefault;
            DiaChiItem address = new DiaChiItem(itemSua == null ? "" : itemSua.getMaDiaChi(),
                    name, phone, detail, type, isDefault);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            SupabaseStore.saveAddress(address).addOnCompleteListener(this, task -> {
                if (!task.isSuccessful()) {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    SupabaseStore.error(task.getException());
                    return;
                }
                dialog.dismiss();
                capNhatDanhSach();
                Toast.makeText(this, itemSua == null ? "Đã thêm địa chỉ mới" : "Đã cập nhật địa chỉ",
                        Toast.LENGTH_SHORT).show();
            });
        }));
        dialog.show();
    }

    private EditText field(String hint, String value) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setText(value);
        editText.setSingleLine(false);
        return editText;
    }

    private void capNhatDanhSach() {
        adapter.notifyDataSetChanged();
        kiemTraTrangThaiTrong();
    }

    private void kiemTraTrangThaiTrong() {
        boolean empty = danhSachDiaChi == null || danhSachDiaChi.isEmpty();
        rvDanhSachDiaChi.setVisibility(empty ? View.GONE : View.VISIBLE);
        khungDiaChiTrong.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (txtDanhSachTrong != null) {
            txtDanhSachTrong.setText("Chưa có địa chỉ nào được lưu");
        }
    }
}
