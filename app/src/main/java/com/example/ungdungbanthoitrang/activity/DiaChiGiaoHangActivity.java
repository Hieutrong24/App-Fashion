package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.adapter.DiaChiAdapter;
import com.example.ungdungbanthoitrang.model.DiaChiItem;
import com.example.ungdungbanthoitrang.repository.QuanLyDatHangTam;
import com.example.ungdungbanthoitrang.repository.QuanLyTaiKhoanTam;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

import java.util.List;

public class DiaChiGiaoHangActivity extends DataActivity {

    private ImageButton btnQuayLaiDiaChi;
    private RecyclerView rvDanhSachDiaChi;
    private EditText edtTenNguoiNhan;
    private EditText edtSoDienThoaiNhan;
    private EditText edtTinhThanh;
    private EditText edtQuanHuyen;
    private EditText edtPhuongXa;
    private EditText edtDiaChiChiTiet;
    private Button btnThemDiaChi;
    private Button btnTiepTucDiaChi;
    private DiaChiAdapter adapter;
    private List<DiaChiItem> danhSachDiaChi;
    private String editingAddressId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dia_chi_giao_hang);
        anhXaViews();
        danhSachDiaChi = QuanLyTaiKhoanTam.getDanhSachDiaChi();
        adapter = new DiaChiAdapter(danhSachDiaChi, new DiaChiAdapter.OnDiaChiListener() {
            @Override
            public void onChinhSua(DiaChiItem item, int position) {
                chonDiaChi(item);
            }

            @Override
            public void onXoa(DiaChiItem item, int position) {
                xacNhanXoa(item);
            }

            @Override
            public void onDatMacDinh(DiaChiItem item, int position) {
                datMacDinh(item);
            }

            @Override
            public void onChon(DiaChiItem item, int position) {
                chonDiaChi(item);
            }
        });
        rvDanhSachDiaChi.setLayoutManager(new LinearLayoutManager(this));
        rvDanhSachDiaChi.setAdapter(adapter);
        caiDatSuKien();
        SupabaseStore.refreshAddresses().addOnCompleteListener(this, task -> {
            if (isFinishing() || isDestroyed()) return;
            if (!task.isSuccessful()) {
                SupabaseStore.error(task.getException());
                return;
            }
            adapter.notifyDataSetChanged();
            hienThiDuLieuTam();
        });
    }

    private void anhXaViews() {
        btnQuayLaiDiaChi = findViewById(R.id.btn_quay_lai_dia_chi);
        rvDanhSachDiaChi = findViewById(R.id.ds_dia_chi);
        edtTenNguoiNhan = findViewById(R.id.edt_ten_nguoi_nhan);
        edtSoDienThoaiNhan = findViewById(R.id.edt_so_dien_thoai_nhan);
        edtTinhThanh = findViewById(R.id.edt_tinh_thanh);
        edtQuanHuyen = findViewById(R.id.edt_quan_huyen);
        edtPhuongXa = findViewById(R.id.edt_phuong_xa);
        edtDiaChiChiTiet = findViewById(R.id.edt_dia_chi_chi_tiet);
        btnThemDiaChi = findViewById(R.id.btn_them_dia_chi);
        btnTiepTucDiaChi = findViewById(R.id.btn_tiep_tuc_dia_chi);
    }

    private void caiDatSuKien() {
        btnQuayLaiDiaChi.setOnClickListener(v -> finish());
        btnThemDiaChi.setOnClickListener(v -> luuDiaChi());
        btnTiepTucDiaChi.setOnClickListener(v -> tiepTuc());
    }

    private void hienThiDuLieuTam() {
        String selectedId = QuanLyDatHangTam.isDiaChiDuocChonTuongMinh()
                ? QuanLyDatHangTam.getMaDiaChi() : "";
        DiaChiItem selected = timDiaChi(selectedId);
        if (selected == null) {
            selected = diaChiMacDinh();
            if (selected != null) {
                QuanLyDatHangTam.setMaDiaChiMacDinh(selected.getMaDiaChi());
                editingAddressId = selected.getMaDiaChi();
                hienThiTrongForm(selected);
            } else {
                QuanLyDatHangTam.setMaDiaChi("");
                QuanLyDatHangTam.setTenNguoiNhan("");
                QuanLyDatHangTam.setSoDienThoaiNhan("");
                QuanLyDatHangTam.setDiaChiChiTiet("");
                editingAddressId = "";
            }
        } else {
            editingAddressId = selected.getMaDiaChi();
            hienThiTrongForm(selected);
        }
        capNhatDanhSach();
    }

    private void chonDiaChi(DiaChiItem item) {
        if (item == null || item.getMaDiaChi().isEmpty()) return;
        editingAddressId = item.getMaDiaChi();
        QuanLyDatHangTam.setMaDiaChi(item.getMaDiaChi());
        QuanLyDatHangTam.setTenNguoiNhan(item.getTenNguoiNhan());
        QuanLyDatHangTam.setSoDienThoaiNhan(item.getSoDienThoai());
        QuanLyDatHangTam.setDiaChiChiTiet(item.getDiaChiChiTiet());
        hienThiTrongForm(item);
        Toast.makeText(this, "Đã chọn địa chỉ: " + item.getTenNguoiNhan(), Toast.LENGTH_SHORT).show();
    }

    private void hienThiTrongForm(DiaChiItem item) {
        edtTenNguoiNhan.setText(item.getTenNguoiNhan());
        edtSoDienThoaiNhan.setText(item.getSoDienThoai());
        edtDiaChiChiTiet.setText(item.getDiaChiChiTiet());
        edtTinhThanh.setText("");
        edtQuanHuyen.setText("");
        edtPhuongXa.setText("");
    }

    private void luuDiaChi() {
        String ten = edtTenNguoiNhan.getText().toString().trim();
        String sdt = edtSoDienThoaiNhan.getText().toString().trim();
        String tinh = edtTinhThanh.getText().toString().trim();
        String quan = edtQuanHuyen.getText().toString().trim();
        String phuong = edtPhuongXa.getText().toString().trim();
        String chiTiet = edtDiaChiChiTiet.getText().toString().trim();
        if (ten.length() < 2) {
            edtTenNguoiNhan.setError("Tên người nhận phải có ít nhất 2 ký tự.");
            edtTenNguoiNhan.requestFocus();
            return;
        }
        if (!sdt.matches("[+]?[0-9]{9,15}")) {
            edtSoDienThoaiNhan.setError("Số điện thoại không hợp lệ");
            edtSoDienThoaiNhan.requestFocus();
            return;
        }
        String fullAddress = chiTiet;
        if (!phuong.isEmpty()) fullAddress += ", " + phuong;
        if (!quan.isEmpty()) fullAddress += ", " + quan;
        if (!tinh.isEmpty()) fullAddress += ", " + tinh;
        if (fullAddress.trim().length() < 5) {
            edtDiaChiChiTiet.setError("Địa chỉ phải có ít nhất 5 ký tự.");
            edtDiaChiChiTiet.requestFocus();
            return;
        }

        DiaChiItem existing = timDiaChi(editingAddressId);
        boolean isDefault = existing != null ? existing.isMacDinh() : diaChiMacDinh() == null;
        DiaChiItem address = new DiaChiItem(editingAddressId, ten, sdt, fullAddress,
                existing == null ? "Nhà riêng" : existing.getLoaiDiaChi(), isDefault);
        btnThemDiaChi.setEnabled(false);
        SupabaseStore.saveAddress(address).addOnCompleteListener(this, task -> {
            btnThemDiaChi.setEnabled(true);
            if (!task.isSuccessful()) {
                SupabaseStore.error(task.getException());
                return;
            }
            String savedId = SupabaseStore.str(task.getResult(), "id");
            if (savedId.isEmpty()) savedId = editingAddressId;
            DiaChiItem saved = timDiaChi(savedId);
            if (saved != null) chonDiaChi(saved);
            editingAddressId = savedId;
            adapter.notifyDataSetChanged();
            capNhatDanhSach();
            Toast.makeText(this, "Đã lưu địa chỉ thành công", Toast.LENGTH_SHORT).show();
        });
    }

    private void tiepTuc() {
        DiaChiItem selected = QuanLyDatHangTam.isDiaChiDuocChonTuongMinh()
                ? timDiaChi(QuanLyDatHangTam.getMaDiaChi()) : diaChiMacDinh();
        if (selected == null) {
            Toast.makeText(this, "Vui lòng chọn một địa chỉ đã lưu.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (formKhac(selected)) {
            Toast.makeText(this, "Bạn có thay đổi chưa lưu. Hãy lưu địa chỉ trước khi tiếp tục.", Toast.LENGTH_LONG).show();
            return;
        }
        capNhatDonHang(selected);
        startActivity(new Intent(this, XacNhanDonHangActivity.class));
        finish();
    }

    private boolean formKhac(DiaChiItem selected) {
        String address = edtDiaChiChiTiet.getText().toString().trim();
        String phuong = edtPhuongXa.getText().toString().trim();
        String quan = edtQuanHuyen.getText().toString().trim();
        String tinh = edtTinhThanh.getText().toString().trim();
        if (!phuong.isEmpty()) address += ", " + phuong;
        if (!quan.isEmpty()) address += ", " + quan;
        if (!tinh.isEmpty()) address += ", " + tinh;
        return !selected.getTenNguoiNhan().equals(edtTenNguoiNhan.getText().toString().trim())
                || !selected.getSoDienThoai().equals(edtSoDienThoaiNhan.getText().toString().trim())
                || !selected.getDiaChiChiTiet().equals(address);
    }

    private void capNhatDonHang(DiaChiItem address) {
        QuanLyDatHangTam.setMaDiaChi(address.getMaDiaChi());
        QuanLyDatHangTam.setTenNguoiNhan(address.getTenNguoiNhan());
        QuanLyDatHangTam.setSoDienThoaiNhan(address.getSoDienThoai());
        QuanLyDatHangTam.setDiaChiChiTiet(address.getDiaChiChiTiet());
    }

    private void datMacDinh(DiaChiItem item) {
        if (item == null || item.getMaDiaChi().isEmpty()) return;
        SupabaseStore.setDefaultAddress(item.getMaDiaChi()).addOnCompleteListener(this, task -> {
            if (!task.isSuccessful()) {
                SupabaseStore.error(task.getException());
                return;
            }
            if (!QuanLyDatHangTam.isDiaChiDuocChonTuongMinh()) {
                QuanLyDatHangTam.setMaDiaChiMacDinh(item.getMaDiaChi());
                editingAddressId = item.getMaDiaChi();
                hienThiTrongForm(item);
            }
            adapter.notifyDataSetChanged();
            Toast.makeText(this, "Đã đặt làm địa chỉ mặc định", Toast.LENGTH_SHORT).show();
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
                            if (item.getMaDiaChi().equals(QuanLyDatHangTam.getMaDiaChi())) {
                                QuanLyDatHangTam.setMaDiaChi("");
                                QuanLyDatHangTam.setTenNguoiNhan("");
                                QuanLyDatHangTam.setSoDienThoaiNhan("");
                                QuanLyDatHangTam.setDiaChiChiTiet("");
                            }
                            if (item.getMaDiaChi().equals(editingAddressId)) editingAddressId = "";
                            adapter.notifyDataSetChanged();
                            capNhatDanhSach();
                            Toast.makeText(this, "Đã xóa địa chỉ", Toast.LENGTH_SHORT).show();
                        }))
                .show();
    }

    private DiaChiItem timDiaChi(String id) {
        if (id == null || id.isEmpty()) return null;
        for (DiaChiItem item : danhSachDiaChi) {
            if (id.equals(item.getMaDiaChi())) return item;
        }
        return null;
    }

    private DiaChiItem diaChiMacDinh() {
        for (DiaChiItem item : danhSachDiaChi) {
            if (item.isMacDinh()) return item;
        }
        return null;
    }

    private void capNhatDanhSach() {
        rvDanhSachDiaChi.setVisibility(danhSachDiaChi.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }
}
