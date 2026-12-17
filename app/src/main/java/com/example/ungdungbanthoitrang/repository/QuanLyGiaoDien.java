package com.example.ungdungbanthoitrang.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.ColorUtils;
import androidx.core.widget.CompoundButtonCompat;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.supabase.SupaDb;
import com.example.ungdungbanthoitrang.supabase.SupaHttp;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class QuanLyGiaoDien {
    private static final int CHECKOUT_ACCENT = Color.rgb(0, 106, 100);
    private static final String PREF_NAME = "UngDungBanThoiTrang_Prefs";
    private static final String KEY_THEME_MODE = "theme_mode";

    private static final String KEY_MAU_NEN = "dynamic_mau_nen";
    private static final String KEY_MAU_CHU_DAO = "dynamic_mau_chu_dao";
    private static final String KEY_MAU_CHU = "dynamic_mau_chu";
    private static final String KEY_TEN_CHU_DE = "dynamic_ten_chu_de";
    private static final String KEY_NGAY_CAP_NHAT = "dynamic_ngay_cap_nhat";

    public static final int THEME_LIGHT = 0;
    public static final int THEME_DARK = 1;
    public static final int THEME_SYSTEM = 2;

    public static final String DEFAULT_MAU_NEN = "#FFFFFF";
    public static final String DEFAULT_MAU_CHU_DAO = "#006D68";
    public static final String DEFAULT_MAU_CHU = "#1F2937";

    private static String mauNen = DEFAULT_MAU_NEN;
    private static String mauChuDao = DEFAULT_MAU_CHU_DAO;
    private static String mauChu = DEFAULT_MAU_CHU;
    private static String tenChuDe = "Mặc định";
    private static String ngayCapNhat = "";

    private static final Handler UI_HANDLER = new Handler(Looper.getMainLooper());
    private static final List<Runnable> themeObservers = new ArrayList<>();

    private static boolean isListening = false;

    public static void khoiTaoGiaoDien(Context context) {
        int mode = layGiaoDien(context);
        switch (mode) {
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case THEME_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case THEME_SYSTEM:
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }

        taiMauTuCache(context);
        batDauTheoDoiRealtime(context);
    }

    public static void taiMauTuCache(Context context) {
        if (context == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        mauNen = chuAnHoaMau(prefs.getString(KEY_MAU_NEN, DEFAULT_MAU_NEN), DEFAULT_MAU_NEN);
        mauChuDao = chuAnHoaMau(prefs.getString(KEY_MAU_CHU_DAO, DEFAULT_MAU_CHU_DAO), DEFAULT_MAU_CHU_DAO);
        mauChu = chuAnHoaMau(prefs.getString(KEY_MAU_CHU, DEFAULT_MAU_CHU), DEFAULT_MAU_CHU);
        tenChuDe = prefs.getString(KEY_TEN_CHU_DE, "Mặc định");
        ngayCapNhat = prefs.getString(KEY_NGAY_CAP_NHAT, "");
    }

    public static void luuMauVaoCache(Context context, String nen, String chuDao, String chu, String ten, String ngayCapNhatMoi) {
        mauNen = chuAnHoaMau(nen, DEFAULT_MAU_NEN);
        mauChuDao = chuAnHoaMau(chuDao, DEFAULT_MAU_CHU_DAO);
        mauChu = chuAnHoaMau(chu, DEFAULT_MAU_CHU);
        if (ten != null) tenChuDe = ten;
        if (ngayCapNhatMoi != null) ngayCapNhat = ngayCapNhatMoi;

        if (context != null) {
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            prefs.edit()
                    .putString(KEY_MAU_NEN, mauNen)
                    .putString(KEY_MAU_CHU_DAO, mauChuDao)
                    .putString(KEY_MAU_CHU, mauChu)
                    .putString(KEY_TEN_CHU_DE, tenChuDe)
                    .putString(KEY_NGAY_CAP_NHAT, ngayCapNhat)
                    .apply();
        }

        thongBaoThayDoiGiaoDien();
    }

    public static synchronized void batDauTheoDoiRealtime(Context context) {
        if (isListening) return;
        isListening = true;

        final Runnable refreshTask = () -> dongBoTuMayChu(context);

        Runnable pollRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isListening) return;
                refreshTask.run();
                UI_HANDLER.postDelayed(this, 3000);
            }
        };

        SupaDb.register(refreshTask);
        UI_HANDLER.post(pollRunnable);
    }

    public static void dongBoTuMayChu(Context context) {
        SupaHttp.async(() -> {
            String path = "/rest/v1/cau_hinh_giao_dien?select=ma_cau_hinh,ten_chu_de,mau_nen,mau_chu_dao,mau_chu,ngay_cap_nhat&ma_cau_hinh=eq.1";
            return SupaHttp.request("GET", path, null, false);
        }).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) return;
            try {
                Object res = task.getResult();
                if (res instanceof JSONArray) {
                    JSONArray array = (JSONArray) res;
                    if (array.length() > 0) {
                        JSONObject row = array.getJSONObject(0);
                        String serverTen = row.optString("ten_chu_de", "Mặc định");
                        String serverNen = row.optString("mau_nen", DEFAULT_MAU_NEN);
                        String serverChuDao = row.optString("mau_chu_dao", DEFAULT_MAU_CHU_DAO);
                        String serverChu = row.optString("mau_chu", DEFAULT_MAU_CHU);
                        String serverNgayCapNhat = row.optString("ngay_cap_nhat", "");

                        boolean isChanged = !serverNen.equalsIgnoreCase(mauNen)
                                || !serverChuDao.equalsIgnoreCase(mauChuDao)
                                || !serverChu.equalsIgnoreCase(mauChu)
                                || !serverTen.equals(tenChuDe);

                        if (isChanged) {
                            luuMauVaoCache(context, serverNen, serverChuDao, serverChu, serverTen, serverNgayCapNhat);
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        });
    }

    public static String chuAnHoaMau(String hex, String defaultHex) {
        if (hex == null) return defaultHex;
        String s = hex.trim();
        if (!s.startsWith("#")) s = "#" + s;
        s = s.toUpperCase(Locale.ROOT);
        if (s.matches("^#([0-9A-F]{6})$")) {
            return s;
        }
        return defaultHex;
    }

    public static boolean isDarkColor(int color) {
        double luminance = ColorUtils.calculateLuminance(color);
        return luminance < 0.5;
    }

    public static void apDungMauChoViewTree(View view) {
        if (view == null) return;

        int colorNen = getMauNenInt();
        int colorChuDao = getMauChuDaoInt();
        int colorChu = getMauChuInt();

        boolean isDarkNen = isDarkColor(colorNen);
        boolean isDarkChuDao = isDarkColor(colorChuDao);
        int buttonTextColor = isDarkChuDao ? Color.WHITE : Color.parseColor("#1F2937");

        apDungMauViewRec(view, colorNen, colorChuDao, colorChu, isDarkNen, buttonTextColor);
    }

    private static void apDungMauViewRec(View view, int colorNen, int colorChuDao, int colorChu, boolean isDarkNen, int buttonTextColor) {
        if (view == null) return;

        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                apDungMauViewRec(vg.getChildAt(i), colorNen, colorChuDao, colorChu, isDarkNen, buttonTextColor);
            }
        }

        int id = view.getId();

        if ((id == R.id.btn_loc_san_pham || id == R.id.btn_sap_xep_san_pham)
                && view instanceof TextView) {
            ((TextView) view).setTextColor(Color.WHITE);
        }

        // 1. Text color application
        if (view instanceof TextView && !(view instanceof Button) && !(view instanceof android.widget.Button)) {
            TextView tv = (TextView) view;
            if (id == R.id.tv_banner_tieu_de) {
                tv.setTextColor(Color.WHITE);
            } else if (id == R.id.tv_banner_mo_ta) {
                tv.setTextColor(Color.parseColor("#F5F5F5"));
            } else if (id == R.id.txt_dia_chi_mac_dinh) {
                tv.setTextColor(Color.WHITE);
            } else if (id == R.id.btn_sua_dia_chi) {
                tv.setTextColor(CHECKOUT_ACCENT);
            } else if (id == R.id.tv_gia_san_pham || id == R.id.tv_gia_san_pham_yeu_thich || id == R.id.tv_gia_san_pham_gio_hang
                    || id == R.id.tv_tong_thanh_toan || id == R.id.tv_tong_tien_don || id == R.id.tv_tong_thanh_toan_hoa_don
                    || id == R.id.btn_xem_them_danh_muc || id == R.id.btn_danh_dau_da_doc) {
                tv.setTextColor(colorChuDao);
            } else if (id != R.id.tv_giam_gia_don || id != R.id.tv_giam_gia_hoa_don || id != R.id.tv_loi_nhap_lieu) {
                int currentTextColor = tv.getCurrentTextColor();
                if (currentTextColor != Color.RED && currentTextColor != Color.parseColor("#D9383A") && currentTextColor != Color.parseColor("#D32F2F")) {
                    tv.setTextColor(colorChu);
                }
            }
        }

        // 2. Primary Button background tinting
        if (id == R.id.btn_rebuild_product_variants) {
            if (view instanceof TextView) {
                ((TextView) view).setTextColor(Color.WHITE);
            }
        }

        if (id == R.id.btn_xac_nhan_dat_hang || id == R.id.btn_tro_ve_mua_sam
                || id == R.id.btn_in_hoa_don || id == R.id.btn_tiep_tuc_dia_chi || id == R.id.btn_ap_dung_voucher
                || id == R.id.btn_banner_action) {
            boolean checkoutPrimaryButton = id == R.id.btn_xac_nhan_dat_hang
                    || id == R.id.btn_tiep_tuc_dia_chi
                    || id == R.id.btn_ap_dung_voucher;
            Drawable bg = view.getBackground();
            if (bg != null) {
                bg.mutate().setTint(checkoutPrimaryButton ? CHECKOUT_ACCENT : colorChuDao);
            }
            if (view instanceof TextView) {
                ((TextView) view).setTextColor(
                        checkoutPrimaryButton ? Color.WHITE : buttonTextColor);
            }
        }

        // 3. Outlined / Bordered button tinting
        if (id == R.id.btn_them_dia_chi || id == R.id.btn_chon_anh_tu_thiet_bi) {
            if (view instanceof TextView) {
                boolean saveAddressOnCheckout =
                        id == R.id.btn_them_dia_chi
                                && view.getRootView().findViewById(
                                R.id.man_hinh_dia_chi_giao_hang) != null;
                ((TextView) view).setTextColor(
                        saveAddressOnCheckout ? CHECKOUT_ACCENT : colorChuDao);
            }
        }

        if (view instanceof CheckBox
                && (id == R.id.checkbox_chon_tat_ca_gio_hang
                || id == R.id.checkbox_chon_gio_hang)) {
            apDungCheckboxGioHang((CheckBox) view);
        }

        // 4. RadioButton tinting
        if (view instanceof RadioButton) {
            int radioTint = id == R.id.rb_giao_hang_tieu_chuan
                    || id == R.id.rb_giao_hang_nhanh
                    || id == R.id.rb_thanh_toan_cod
                    || id == R.id.rb_thanh_toan_vnpay
                    ? CHECKOUT_ACCENT : colorChuDao;
            ((RadioButton) view).setButtonTintList(
                    android.content.res.ColorStateList.valueOf(radioTint));
            ((RadioButton) view).setTextColor(colorChu);
        }
    }

    public static void apDungCheckboxGioHang(CheckBox checkbox) {
        if (checkbox == null) return;
        checkbox.setButtonDrawable(R.drawable.checkbox_gio_hang_button);
        CompoundButtonCompat.setButtonTintList(checkbox, null);
    }

    public static String getMauNen() { return mauNen; }
    public static String getMauChuDao() { return mauChuDao; }
    public static String getMauChu() { return mauChu; }
    public static String getTenChuDe() { return tenChuDe; }

    public static int getMauNenInt() {
        try { return Color.parseColor(mauNen); }
        catch (Exception e) { return Color.parseColor(DEFAULT_MAU_NEN); }
    }

    public static int getMauChuDaoInt() {
        try { return Color.parseColor(mauChuDao); }
        catch (Exception e) { return Color.parseColor(DEFAULT_MAU_CHU_DAO); }
    }

    public static int getMauChuInt() {
        try { return Color.parseColor(mauChu); }
        catch (Exception e) { return Color.parseColor(DEFAULT_MAU_CHU); }
    }

    public static synchronized void dangKyLangNghe(Runnable observer) {
        if (observer != null && !themeObservers.contains(observer)) {
            themeObservers.add(observer);
        }
    }

    public static synchronized void huyLangNghe(Runnable observer) {
        if (observer != null) {
            themeObservers.remove(observer);
        }
    }

    public static synchronized void thongBaoThayDoiGiaoDien() {
        UI_HANDLER.post(() -> {
            for (Runnable r : new ArrayList<>(themeObservers)) {
                try { r.run(); } catch (Exception ignored) {}
            }
        });
    }

    public static void luuVaApDungGiaoDien(Context context, int mode) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply();

        switch (mode) {
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case THEME_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case THEME_SYSTEM:
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }

    public static int layGiaoDien(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_THEME_MODE, THEME_SYSTEM);
    }
}
