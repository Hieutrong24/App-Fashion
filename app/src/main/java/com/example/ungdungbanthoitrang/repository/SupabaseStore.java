package com.example.ungdungbanthoitrang.repository;

import android.app.Application;
import android.widget.Toast;
import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.*;
import com.google.android.gms.tasks.*;
import com.example.ungdungbanthoitrang.supabase.*;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.util.*;
import java.text.SimpleDateFormat;

public final class SupabaseStore {
    public static SupaAuth auth;
    public static final SupaDb db = new SupaDb();
    public static final Map<String, String> categories = new TreeMap<>();
    public static final List<DanhMuc> categoryItems = new ArrayList<>();
    private static final Map<String, Map<String, Object>> productData = new LinkedHashMap<>();
    private static int stateRevision = 0;
    private static volatile boolean stateConflict;
    private static int orderVersion = 0;
    private static Task<Void> stateQueue = Tasks.forResult(null);
    public static final List<SanPham> products = new ArrayList<>();
    public static final List<DonHang> orders = new ArrayList<>();
    public static final List<VoucherItem> vouchers = new ArrayList<>();
    private static final Set<Runnable> observers = new HashSet<>();
    private static final List<SupaSubscription> sessionListeners = new ArrayList<>();
    private static Application app;
    private static String loadedUid = "";
    public static boolean admin = false;
    public static boolean ready = false;
    public static boolean productsLoaded = false;
    public static String productsLoadError;
    private static boolean categoriesLoaded = false;
    private static boolean productSnapshotLoaded = false;
    public static String role = "customer";

    public static void init(Application application) {
        app = application;
        SupaHttp.init(application);
        auth = SupaAuth.init(application);
        db.collection("DanhMuc").whereEqualTo("active", true).addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                productsLoaded = false;
                productsLoadError = error.getLocalizedMessage();
                error(error);
                changed();
                return;
            }

            categories.clear();
            categoryItems.clear();
            categoriesLoaded = true;
            productsLoaded = productSnapshotLoaded;
            if (productsLoaded) {
                productsLoadError = null;
            }
            if (snapshot != null) {
                for (SupaDocument d : snapshot) {
                    Map<String, Object> data = d.getData();
                    String name = str(data, "name");
                    categories.put(d.getId(), name);
                    DanhMuc category = new DanhMuc(name, R.drawable.ic_thoi_trang_placeholder);
                    category.setMaDanhMuc(d.getId());
                    category.setImageUrl(str(data, "imageUrl"));
                    categoryItems.add(category);
                }
            }
            refreshProducts();
        });
        db.collection("SanPham").whereEqualTo("active", true).addSnapshotListener((s, e) -> {
            if (e != null) {
                productsLoaded = false;
                productsLoadError = e.getLocalizedMessage();
                error(e);
                changed();
                return;
            }
            productData.clear();
            if (s != null) {
                for (SupaDocument d : s) {
                    productData.put(d.getId(), d.getData());
                }
            }
            productSnapshotLoaded = true;
            productsLoaded = categoriesLoaded;
            if (productsLoaded) {
                productsLoadError = null;
            }
            refreshProducts();
        });
        db.collection("MaGiamGia").whereEqualTo("active", true).addSnapshotListener((s, e) -> {
            if (e != null) {
                error(e);
                return;
            }
            vouchers.clear();
            vouchers.addAll(availableVouchers(s, System.currentTimeMillis()));
            changed();
        });
    }

    public static Task<List<VoucherItem>> loadAvailableVouchers() {
        return db.collection("MaGiamGia").whereEqualTo("active", true).get(SupaSource.SERVER)
                .onSuccessTask(snapshot -> Tasks.forResult(
                        availableVouchers(snapshot, System.currentTimeMillis())));
    }

    private static List<VoucherItem> availableVouchers(Iterable<SupaDocument> documents, long now) {
        List<VoucherItem> available = new ArrayList<>();
        if (documents == null) return available;

        SimpleDateFormat expiryFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        expiryFormat.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        for (SupaDocument document : documents) {
            Map<String, Object> voucher = document.getData();
            if (voucher == null) continue;
            long end = (long) num(voucher, "endAt");
            boolean hasUsesLeft = voucher.get("limit") == null || num(voucher, "used") < num(voucher, "limit");
            if (bool(voucher, "active") && num(voucher, "startAt") <= now && now < end && hasUsesLeft) {
                available.add(new VoucherItem(document.getId(), str(voucher, "name"),
                        num(voucher, "value"), bool(voucher, "percent"), num(voucher, "minimum"),
                        expiryFormat.format(new Date(end))));
            }
        }
        available.sort(Comparator.comparing(VoucherItem::getMaGiamGia));
        return available;
    }

    public static Map<String, Object> map(Object... args) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            m.put((String)args[i], args[i + 1]);
        }
        return m;
    }

    public static String str(Map<String, Object> m, String k) {
        Object v = m == null ? null : m.get(k);
        return v == null ? "" : v.toString();
    }

    public static double num(Map<String, Object> m, String k) {
        Object v = m == null ? null : m.get(k);
        return v instanceof Number ? ((Number)v).doubleValue() : 0;
    }

    public static boolean bool(Map<String, Object> m, String k) {
        return m != null && Boolean.TRUE.equals(m.get(k));
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> rows(Map<String, Object> m, String key) {
        Object v = m == null ? null : m.get(key);
        return v instanceof List ? (List<Map<String, Object>>)v : new ArrayList<>();
    }

    public static SanPham product(String id, Map<String, Object> m) {
        SanPham s = new SanPham(id, categories.getOrDefault(str(m, "categoryId"), str(m, "category")), str(m, "name"), num(m, "price"), R.drawable.ic_thoi_trang_placeholder, str(m, "description"));
        s.setMaDanhMucId(str(m, "categoryId"));
        s.setGiaNiemYetSo(num(m, "originalPrice"));
        s.setDiemDanhGiaTrungBinh(num(m, "ratingAverage"));
        s.setSoLuotDanhGia((int) num(m, "reviewCount"));
        s.setSoLuongDaBan((int) num(m, "soldCount"));
        s.setVariantPricing(rows(m, "variantPricing"));
        if (m != null && m.get("variantStocks") instanceof List) {
            s.setTonKhoBienThe(rows(m, "variantStocks"));
        }
        s.setSoLuongTon((int) num(m, "stock"));
        if (m != null && m.get("sizes") instanceof List) {
            s.setKichCoChoPhep(strings(m.get("sizes")));
        }
        if (m != null && m.get("colors") instanceof List) {
            s.setMauSacChoPhep(strings(m.get("colors")));
        }
        s.setNguongCanhBaoTon((int) num(m, "lowStockThreshold"));
        String img = str(m, "imageUrl");
        if (img.isEmpty()) {
            img = str(m, "image_url");
        }
        if (img.isEmpty()) {
            img = str(m, "hinhAnh");
        }
        if (img.isEmpty()) {
            img = str(m, "hinh_anh");
        }
        if (img.isEmpty() && id != null) {
            for (SanPham p : products) {
                if (id.equalsIgnoreCase(p.getId()) && p.getHinhAnh() != null && !p.getHinhAnh().isEmpty()) {
                    img = p.getHinhAnh();
                    break;
                }
            }
        }
        s.setHinhAnh(img);
        return s;
    }

    public static Task<Map<String, Object>> variantPrice(String productId, String size, String color) {
        return SupaHttp.async(() -> {
            JSONObject response = SupaHttp.object(SupaHttp.request("POST", "/rest/v1/rpc/gia_ban_bien_the", new JSONObject().put("p_san_pham", productId).put("p_kich_co", size).put("p_mau_sac", color), false));
            Map<String, Object> result = SupaHttp.asMap(response);
            if (result.containsKey("error")) {
                throw new IllegalStateException(str(result, "error"));
            }
            return result;
        });
    }

    public static Task<Map<String, Object>> storeCapabilities() {
        return call("storeCapabilities", map());
    }

    public static List<MucGioHang> items(List<Map<String, Object>> rows) {
        List<MucGioHang> list = new ArrayList<>();
        for (Map<String, Object> m : rows) {
            SanPham s = product(str(m, "productId"), m);
            String size = str(m, "size");
            String color = str(m, "color");
            Map<String, Object> variant = s.getVariantPrice(size, color);
            double price = num(m, "price");
            double originalPrice = num(m, "originalPrice");
            if (price <= 0 && variant != null) {
                price = num(variant, "price");
            }
            if (price <= 0) {
                price = s.getGiaSo();
            }
            if (originalPrice <= 0 && variant != null) {
                originalPrice = num(variant, "originalPrice");
            }
            if (originalPrice <= 0) {
                originalPrice = s.getGiaNiemYetSo();
            }
            MucGioHang item = new MucGioHang(s, size, color, (int) num(m, "quantity"));
            item.setPrices(price, originalPrice);
            list.add(item);
        }
        return list;
    }

    public static List<Map<String, Object>> packItems(List<MucGioHang> items) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (MucGioHang i : items) {
            result.add(map("productId", i.getSanPham().getId(), "name", i.getSanPham().getTenSanPham(), "price", i.getGiaDonVi(), "originalPrice", i.getGiaNiemYetDonVi(), "imageUrl", i.getSanPham().getHinhAnh(), "size", i.getKichCo(), "color", i.getMauSac(), "quantity", i.getSoLuong()));
        }
        return result;
    }

    public static DonHang order(SupaDocument d) {
        Map<String, Object> m = d.getData();
        DonHang o = new DonHang(d.getId(), new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date((long) num(m, "createdAt"))), str(m, "status"), items(rows(m, "items")), num(m, "subtotal"), num(m, "shipping"), num(m, "total"), str(m, "recipient"), str(m, "phone"), str(m, "address"), str(m, "paymentMethod"), str(m, "shippingMethod"));
        o.setCreatedAt((long) num(m, "createdAt"));
        o.setGiamGia(num(m, "discount"));
        o.setTrangThaiThanhToan(str(m, "paymentStatus"));
        o.setLichSu(rows(m, "history"));
        return o;
    }

    public static Task<Void> loadSession() {
        SupaUser u = auth.getCurrentUser();
        if (u == null || !u.isEmailVerified()) {
            return Tasks.forException(new IllegalStateException("Vui lòng xác minh email và đăng nhập."));
        }
        clearSession();
        String uid = u.getUid();
        loadedUid = uid;
        return call("ensureProfile", map()).continueWithTask(t -> {
            if (!t.isSuccessful()) {
                throw Objects.requireNonNull(t.getException());
            }
            return db.collection("TaiKhoan").document(uid).get(SupaSource.SERVER);
        }).continueWithTask(t -> {
            if (!t.isSuccessful()) {
                throw Objects.requireNonNull(t.getException());
            }
            if (!uid.equals(auth.getUid())) {
                throw new IllegalStateException("Phiên đăng nhập thay đổi.");
            }
            readProfile(t.getResult());
            return fetchState(uid);
        }).continueWithTask(t -> {
            if (!t.isSuccessful()) {
                clearSession();
                throw Objects.requireNonNull(t.getException());
            }
            if (!uid.equals(auth.getUid())) {
                throw new IllegalStateException("Phiên đăng nhập thay đổi.");
            }
            ready = true;
            sessionListeners.add(db.collection("DonHang").whereEqualTo("userId", uid).addSnapshotListener((snapshot, error) -> {
                if (error != null) {
                    error(error);
                    return;
                }
                if (!uid.equals(loadedUid) || snapshot == null) {
                    return;
                }
                int version = ++orderVersion;
                List<Task<Map<String, Object>>> tasks = new ArrayList<>();
                List<SupaDocument> headers = new ArrayList<>(snapshot.getDocuments());
                for (SupaDocument d : headers) {
                    tasks.add(hydrateOrder(d.getId()));
                }
                Tasks.whenAllSuccess(tasks).addOnSuccessListener(results -> {
                    if (!uid.equals(loadedUid) || version != orderVersion) {
                        return;
                    }
                    orders.clear();
                    for (Object result : results) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> m = (Map<String, Object>)result;
                        orders.add(orderMap(str(m, "id"), m));
                    }
                    orders.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                    changed();
                }).addOnFailureListener(SupabaseStore::error);
            }));
            sessionListeners.add(db.collection("TaiKhoan").document(uid).addSnapshotListener((d, e) -> {
                if (!uid.equals(loadedUid)) {
                    return;
                }
                if (e != null) {
                    error(e);
                    return;
                }
                if (d == null || !d.exists() || !Boolean.TRUE.equals(d.getBoolean("active"))) {
                    signOut();
                    message("Tài khoản không còn hoạt động.");
                    return;
                }
                role = d.getString("roleId");
                admin = "admin".equals(role);
                changed();
            }));
            changed();
            return Tasks.forResult(null);
        });
    }

    private static void readProfile(SupaDocument d) {
        Map<String, Object> m = d.getData();
        role = str(m, "roleId");
        admin = "admin".equals(role);
        QuanLyTaiKhoanTam.setHoTen(str(m, "name"));
        QuanLyTaiKhoanTam.setEmail(str(m, "email"));
        QuanLyTaiKhoanTam.setSoDienThoai(str(m, "phone"));
        QuanLyTaiKhoanTam.setNgaySinh(str(m, "birthday"));
        QuanLyTaiKhoanTam.setGioiTinh(str(m, "gender"));
        QuanLyTaiKhoanTam.setNhanThongBao(!m.containsKey("notifications") || bool(m, "notifications"));
        String avatar = str(m, "avatar");
        if (!avatar.isEmpty()) {
            QuanLyTaiKhoanTam.setAnhDaiDien(app, avatar);
        } else {
            QuanLyTaiKhoanTam.restoreAvatar(app);
        }
    }

    private static void readState(SupaDocument d) {
    }

    public static Task<Void> saveState() {
        if (!ready || auth.getUid() == null || !auth.getUid().equals(loadedUid)) {
            return Tasks.forException(new IllegalStateException("Vui lòng đăng nhập."));
        }
        String uid = loadedUid;
        stateQueue = stateQueue.continueWithTask(previous -> {
            if (!ready || !uid.equals(loadedUid)) {
                return Tasks.forException(new IllegalStateException("Phiên đăng nhập đã thay đổi."));
            }
            if (stateConflict) {
                return Tasks.forException(new IllegalStateException(
                        "Giỏ hàng đã thay đổi trên thiết bị khác. Hãy tải lại giỏ hàng."));
            }
            List<Map<String, Object>> favorites = new ArrayList<>();
            for (SanPham a : QuanLyYeuThich.getDanhSachYeuThich()) {
                favorites.add(map("productId", a.getId()));
            }
            Map<String, Object> data = map("cart", packItems(QuanLyGioHang.getDanhSachGioHang()),
                    "favorites", favorites);
            data.put("revision", stateRevision);
            return call("saveState", data).continueWith(result -> {
                if (!result.isSuccessful()) {
                    Exception error = Objects.requireNonNull(result.getException());
                    if (error.getMessage() != null
                            && error.getMessage().contains("Giỏ hàng đã thay đổi trên thiết bị khác")) {
                        stateConflict = true;
                        changed();
                    }
                    throw error;
                }
                @SuppressWarnings("unchecked")
                Map<String, Object> response = result.getResult();
                if (uid.equals(loadedUid)) {
                    stateRevision = (int) num(response, "revision");
                    stateConflict = false;
                }
                return (Void)null;
            });
        });
        return stateQueue.addOnFailureListener(SupabaseStore::error);
    }

    public static boolean hasStateConflict() {
        return stateConflict;
    }

    public static Task<Void> setCartQuantity(MucGioHang item, int quantity) {
        String uid = loadedUid;
        stateQueue = stateQueue.continueWithTask(previous -> {
            if (!ready || uid.isEmpty() || !uid.equals(loadedUid) || !uid.equals(auth.getUid())) {
                return Tasks.forException(new IllegalStateException("Phiên đăng nhập đã thay đổi."));
            }
            if (stateConflict) {
                return Tasks.forException(new IllegalStateException("Giỏ hàng đã thay đổi. Hãy tải lại giỏ hàng."));
            }
            if (!QuanLyGioHang.getDanhSachGioHang().contains(item)) {
                return Tasks.forException(new IllegalStateException("Sản phẩm này đã thay đổi trong giỏ hàng."));
            }
            return call("setCartQuantity", map("productId", item.getSanPham().getId(), "size", item.getKichCo(),
                    "color", item.getMauSac(), "quantity", quantity, "revision", stateRevision))
                    .continueWith(task -> {
                        if (!uid.equals(loadedUid) || !uid.equals(auth.getUid())) {
                            throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                        }
                        if (!task.isSuccessful()) {
                            Exception error = Objects.requireNonNull(task.getException());
                            if (error.getMessage() != null
                                    && error.getMessage().contains("Giỏ hàng đã thay đổi trên thiết bị khác")) {
                                stateConflict = true;
                                changed();
                            }
                            throw error;
                        }
                        stateRevision = (int) num(task.getResult(), "revision");
                        if (quantity == 0) QuanLyGioHang.getDanhSachGioHang().remove(item);
                        else item.setSoLuong(quantity);
                        return (Void) null;
                    });
        });
        return stateQueue.addOnFailureListener(SupabaseStore::error);
    }

    public static int cartRevision() {
        return stateRevision;
    }

    public static Task<Map<String, Object>> commitCartOrder(Map<String, Object> payload) {
        String uid = loadedUid;
        Task<Map<String, Object>> order = stateQueue.continueWithTask(previous -> {
            if (!ready || uid.isEmpty() || !uid.equals(loadedUid) || !uid.equals(auth.getUid())) {
                return Tasks.forException(new IllegalStateException("Phiên đăng nhập đã thay đổi."));
            }
            return call("commitCartOrder", payload).continueWith(task -> {
                if (!task.isSuccessful()) throw Objects.requireNonNull(task.getException());
                if (!uid.equals(loadedUid) || !uid.equals(auth.getUid())) {
                    throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                }
                Map<String, Object> response = task.getResult();
                if (bool(response, "cartConflict")) {
                    stateConflict = true;
                    changed();
                }
                if (str(response, "orderId").isEmpty()) return response;
                if (!(response.get("cartRevision") instanceof Number) || !(response.get("cartItems") instanceof List)) {
                    throw new IllegalStateException("Chưa nhận được trạng thái giỏ hàng từ máy chủ.");
                }
                List<MucGioHang> cart = QuanLyGioHang.getDanhSachGioHang();
                List<MucGioHang> current = items(rows(response, "cartItems"));
                for (MucGioHang item : current) {
                    for (MucGioHang old : cart) {
                        if (item.getSanPham().getId().equals(old.getSanPham().getId())
                                && item.getKichCo().equals(old.getKichCo())
                                && item.getMauSac().equals(old.getMauSac())) {
                            item.setSelectedForCheckout(old.isSelectedForCheckout());
                            break;
                        }
                    }
                }
                cart.clear();
                cart.addAll(current);
                stateRevision = ((Number) response.get("cartRevision")).intValue();
                stateConflict = false;
                changed();
                return response;
            });
        });
        stateQueue = order.continueWith(finished -> null);
        return order;
    }

    public static Task<Void> reloadStateAfterConflict() {
        if (!ready || auth.getUid() == null || !auth.getUid().equals(loadedUid)) {
            return Tasks.forException(new IllegalStateException("Vui lòng đăng nhập."));
        }
        String uid = loadedUid;
        stateQueue = stateQueue.continueWithTask(previous -> {
            if (!ready || !uid.equals(loadedUid)) {
                return Tasks.forException(new IllegalStateException("Phiên đăng nhập đã thay đổi."));
            }
            return fetchState(uid).continueWith(task -> {
                if (!task.isSuccessful()) throw Objects.requireNonNull(task.getException());
                stateConflict = false;
                changed();
                return null;
            });
        });
        return stateQueue;
    }

    public static Task<Map<String, Object>> addCartItem(String productId, String size,
                                                         String color, int quantity) {
        if (!ready || auth.getUid() == null || !auth.getUid().equals(loadedUid)) {
            return Tasks.forException(new IllegalStateException("Vui lòng đăng nhập."));
        }
        String uid = loadedUid;
        TaskCompletionSource<Map<String, Object>> result = new TaskCompletionSource<>();
        stateQueue = stateQueue.continueWithTask(previous -> {
            if (!ready || !uid.equals(loadedUid)) {
                return Tasks.forException(new IllegalStateException("Phiên đăng nhập đã thay đổi."));
            }
            if (stateConflict) {
                return Tasks.forException(new IllegalStateException(
                        "Giỏ hàng đã thay đổi trên thiết bị khác. Hãy tải lại giỏ hàng."));
            }
            Map<String, Object> payload = map("productId", productId, "size", size,
                    "color", color, "quantity", quantity, "revision", stateRevision);
            return call("addCartItem", payload).continueWith(task -> {
                if (!task.isSuccessful()) {
                    Exception error = Objects.requireNonNull(task.getException());
                    if (error.getMessage() != null
                            && error.getMessage().contains("Giỏ hàng đã thay đổi trên thiết bị khác")) {
                        stateConflict = true;
                        changed();
                    }
                    throw error;
                }
                Map<String, Object> response = task.getResult();
                if (!uid.equals(loadedUid) || !uid.equals(auth.getUid())) {
                    throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                }
                stateRevision = (int) num(response, "revision");
                result.setResult(response);
                return null;
            });
        });
        stateQueue.addOnFailureListener(error -> {
            result.setException(error);
            SupabaseStore.error(error);
        });
        return result.getTask();
    }

    public static Task<Void> saveProfile() {
        return saveProfile(
                QuanLyTaiKhoanTam.getHoTen(),
                QuanLyTaiKhoanTam.getSoDienThoai(),
                QuanLyTaiKhoanTam.getNgaySinh(),
                QuanLyTaiKhoanTam.getGioiTinh(),
                "")
                .addOnFailureListener(SupabaseStore::error);
    }

    public static Task<Void> saveProfile(String name, String phone, String birthday,
                                         String gender, String avatarUrl) {
        if (!ready || auth.getUid() == null) {
            return Tasks.forException(new IllegalStateException("Vui lòng đăng nhập."));
        }
        String uid = loadedUid;
        if (!uid.equals(auth.getUid())) {
            return Tasks.forException(new IllegalStateException("Phiên đăng nhập đã thay đổi."));
        }
        Map<String, Object> payload = map(
                "name", name,
                "phone", phone,
                "birthday", birthday,
                "gender", gender,
                "notifications", QuanLyTaiKhoanTam.isNhanThongBao());
        String expectedAvatar = avatarUrl == null || avatarUrl.startsWith("/") ? "" : avatarUrl;
        if (!expectedAvatar.isEmpty()) {
            payload.put("avatar", expectedAvatar);
        }

        return call("saveProfile", payload).continueWithTask(t -> {
            if (!t.isSuccessful()) {
                return Tasks.forException(Objects.requireNonNull(t.getException()));
            }
            Map<String, Object> response = t.getResult();
            if (response == null || !Boolean.TRUE.equals(response.get("ok"))) {
                return Tasks.forException(new IllegalStateException("Supabase chưa xác nhận lưu hồ sơ."));
            }
            if (expectedAvatar.isEmpty()) {
                return Tasks.forResult(null);
            }
            return db.collection("TaiKhoan").document(uid).get(SupaSource.SERVER)
                    .continueWith(profileTask -> {
                        if (!profileTask.isSuccessful()) {
                            throw Objects.requireNonNull(profileTask.getException());
                        }
                        if (!uid.equals(auth.getUid())) {
                            throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                        }
                        SupaDocument profile = profileTask.getResult();
                        if (profile == null || !profile.exists()
                                || !expectedAvatar.equals(str(profile.getData(), "avatar"))) {
                            throw new IllegalStateException("Supabase chưa xác nhận ảnh đại diện mới.");
                        }
                        return (Void) null;
                    });
        });
    }

    public static Task<String> uploadAvatar(File image, String contentType) {
        if (!ready || auth.getUid() == null || !auth.getUid().equals(loadedUid)) {
            return Tasks.forException(new IllegalStateException("Vui lòng đăng nhập lại."));
        }
        if (image == null || !image.isFile() || image.length() == 0) {
            return Tasks.forException(new IllegalArgumentException("Không tìm thấy ảnh đã chọn."));
        }
        if (image.length() > 5L * 1024L * 1024L) {
            return Tasks.forException(new IllegalArgumentException("Ảnh đại diện không được vượt quá 5 MB."));
        }

        String extension;
        if ("image/jpeg".equals(contentType)) {
            extension = ".jpg";
        } else if ("image/png".equals(contentType)) {
            extension = ".png";
        } else if ("image/webp".equals(contentType)) {
            extension = ".webp";
        } else {
            return Tasks.forException(new IllegalArgumentException("Chỉ hỗ trợ ảnh JPG, PNG hoặc WebP."));
        }

        String uid = loadedUid;
        String fileName = UUID.randomUUID().toString() + extension;
        return SupaHttp.async(() -> {
            if (!uid.equals(auth.getUid())) {
                throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
            }
            byte[] imageBytes;
            try (FileInputStream input = new FileInputStream(image);
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }
                imageBytes = output.toByteArray();
            }
            Map<String, String> headers = new HashMap<>();
            headers.put("Content-Type", contentType);
            headers.put("Cache-Control", "3600");
            headers.put("x-upsert", "false");
            String objectPath = "/storage/v1/object/avatars/"
                    + SupaHttp.enc(uid) + "/" + SupaHttp.enc(fileName);
            SupaHttp.requestWithHeaders("POST", objectPath, imageBytes, headers, true);
            if (!uid.equals(auth.getUid())) {
                throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
            }
            return SupaHttp.url() + "/storage/v1/object/public/avatars/"
                    + SupaHttp.enc(uid) + "/" + SupaHttp.enc(fileName);
        });
    }

    public static Task<Map<String, Object>> call(String name, Map<String, Object> data) {
        return SupaHttp.async(() -> {
            JSONObject response = SupaHttp.object(SupaHttp.request("POST", "/functions/v1/store", new JSONObject().put("action", name).put("data", new JSONObject(data)), true));
            return SupaHttp.asMap(response);
        }).addOnSuccessListener(result -> SupaDb.refreshAll());
    }

    public static Task<List<DiaChiItem>> refreshAddresses() {
        if (!ready || auth.getUid() == null || !auth.getUid().equals(loadedUid)) {
            return Tasks.forException(new IllegalStateException("Vui lòng đăng nhập."));
        }
        String uid = loadedUid;
        return db.collection("DiaChiGiaoHang")
                .whereEqualTo("userId", uid)
                .whereEqualTo("archived", false)
                .get(SupaSource.SERVER)
                .continueWith(task -> {
                    if (!task.isSuccessful()) {
                        throw Objects.requireNonNull(task.getException());
                    }
                    if (!uid.equals(loadedUid)) {
                        throw new IllegalStateException("Phiên đăng nhập đã thay đổi.");
                    }
                    List<DiaChiItem> addresses = new ArrayList<>();
                    for (SupaDocument document : task.getResult()) {
                        Map<String, Object> row = document.getData();
                        addresses.add(new DiaChiItem(document.getId(), str(row, "name"), str(row, "phone"),
                                str(row, "address"), str(row, "type"), bool(row, "default")));
                    }
                    QuanLyTaiKhoanTam.getDanhSachDiaChi().clear();
                    QuanLyTaiKhoanTam.getDanhSachDiaChi().addAll(addresses);
                    return addresses;
                });
    }

    public static Task<Map<String, Object>> saveAddress(DiaChiItem address) {
        Map<String, Object> payload = map(
                "id", address.getMaDiaChi(),
                "name", address.getTenNguoiNhan(),
                "phone", address.getSoDienThoai(),
                "address", address.getDiaChiChiTiet(),
                "type", address.getLoaiDiaChi(),
                "default", address.isMacDinh());
        return addressMutation("saveAddress", payload);
    }

    public static Task<Map<String, Object>> deleteAddress(String addressId) {
        return addressMutation("deleteAddress", map("id", addressId));
    }

    public static Task<Map<String, Object>> setDefaultAddress(String addressId) {
        return addressMutation("setDefaultAddress", map("id", addressId));
    }

    private static Task<Map<String, Object>> addressMutation(String action, Map<String, Object> payload) {
        return call(action, payload).continueWith(task -> {
            if (!task.isSuccessful()) {
                throw Objects.requireNonNull(task.getException());
            }
            Map<String, Object> response = task.getResult();
            if (response == null || !(response.get("addresses") instanceof List)) {
                throw new IllegalStateException("Supabase không trả về danh sách địa chỉ đã cập nhật.");
            }
            List<DiaChiItem> addresses = new ArrayList<>();
            for (Map<String, Object> row : rows(response, "addresses")) {
                addresses.add(new DiaChiItem(str(row, "id"), str(row, "name"), str(row, "phone"),
                        str(row, "address"), str(row, "type"), bool(row, "default")));
            }
            QuanLyTaiKhoanTam.getDanhSachDiaChi().clear();
            QuanLyTaiKhoanTam.getDanhSachDiaChi().addAll(addresses);
            return response;
        });
    }

    public static void observe(Runnable r) {
        observers.add(r);
    }

    public static void unobserve(Runnable r) {
        observers.remove(r);
    }

    public static void changed() {
        for (Runnable r : new ArrayList<>(observers)) {
            r.run();
        }
    }

    public static void error(Exception e) {
        message(e == null ? "Không thể kết nối. Vui lòng thử lại." : e.getLocalizedMessage());
    }

    public static void message(String s) {
        if (app != null) {
            Toast.makeText(app, s, Toast.LENGTH_LONG).show();
        }
    }

    public static void clearSession() {
        for (SupaSubscription l : sessionListeners) {
            l.remove();
        }
        sessionListeners.clear();
        ready = false;
        admin = false;
        role = "customer";
        loadedUid = "";
        orders.clear();
        stateRevision = 0;
        stateConflict = false;
        orderVersion++;
        stateQueue = Tasks.forResult(null);
        QuanLyGioHang.getDanhSachGioHang().clear();
        QuanLyYeuThich.getDanhSachYeuThich().clear();
        QuanLyTaiKhoanTam.getDanhSachDiaChi().clear();
        QuanLyTaiKhoanTam.setHoTen("");
        QuanLyTaiKhoanTam.setSoDienThoai("");
        QuanLyTaiKhoanTam.setEmail("");
        QuanLyTaiKhoanTam.setNgaySinh("");
        QuanLyTaiKhoanTam.setGioiTinh("");
        QuanLyTaiKhoanTam.clearAvatar(app);
        QuanLyDatHangTam.setTenNguoiNhan("");
        QuanLyDatHangTam.setSoDienThoaiNhan("");
        QuanLyDatHangTam.setDiaChiChiTiet("");
        QuanLyDatHangTam.setMaDiaChi("");
        QuanLyDatHangTam.setMaDonHengDaDat("");
        QuanLyDatHangTam.setPhiVanChuyen(15000);
        QuanLyDatHangTam.setTenVanChuyen("Giao hàng tiêu chuẩn");
        QuanLyDatHangTam.setTenThanhToan("Thanh toán khi nhận hàng (COD)");
        QuanLyVoucher.setVoucherDangChon(null);
    }

    public static void signOut() {
        clearSession();
        auth.signOut();
        changed();
    }

    private static Task<Void> fetchState(String uid) {
        Task<SupaDocument> header = db.collection("GioHang").document(uid).get(SupaSource.SERVER);
        Task<SupaQueryResult> cart = db.collection("ChiTietGioHang").whereEqualTo("userId", uid).get(SupaSource.SERVER);
        Task<SupaQueryResult> addresses = db.collection("DiaChiGiaoHang").whereEqualTo("userId", uid).whereEqualTo("archived", false).get(SupaSource.SERVER);
        Task<SupaQueryResult> favorites = db.collection("YeuThich").whereEqualTo("userId", uid).get(SupaSource.SERVER);
        return Tasks.whenAll(header, cart, addresses, favorites).continueWith(t -> {
            if (!t.isSuccessful()) {
                throw Objects.requireNonNull(t.getException());
            }
            if (!uid.equals(loadedUid)) {
                throw new IllegalStateException("Phiên đăng nhập thay đổi.");
            }
            stateRevision = (int) num(header.getResult().getData(), "revision");
            QuanLyGioHang.getDanhSachGioHang().clear();
            QuanLyYeuThich.getDanhSachYeuThich().clear();
            QuanLyTaiKhoanTam.getDanhSachDiaChi().clear();
            QuanLyGioHang.getDanhSachGioHang().addAll(items(docRows(cart.getResult())));
            for (SupaDocument d : addresses.getResult()) {
                Map<String, Object> r = d.getData();
                QuanLyTaiKhoanTam.getDanhSachDiaChi().add(new DiaChiItem(d.getId(), str(r, "name"), str(r, "phone"), str(r, "address"), str(r, "type"), bool(r, "default")));
            }
            for (SupaDocument d : favorites.getResult()) {
                QuanLyYeuThich.getDanhSachYeuThich().add(product(str(d.getData(), "productId"), d.getData()));
            }
            return (Void)null;
        });
    }

    public static List<Map<String, Object>> docRows(SupaQueryResult snapshot) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (SupaDocument d : snapshot) {
            Map<String, Object> m = new HashMap<>(Objects.requireNonNull(d.getData()));
            m.put("id", d.getId());
            list.add(m);
        }
        return list;
    }

    public static Task<Map<String, Object>> hydrateOrder(String id) {
        return hydrate("DonHang", "ChiTietDonHang", "orderId", id, true);
    }

    public static Task<Map<String, Object>> hydrateInvoice(String id) {
        return hydrate("HoaDon", "ChiTietHoaDon", "invoiceId", id, false);
    }

    private static Task<Map<String, Object>> hydrate(String header, String detail, String key, String id, boolean history) {
        Task<SupaDocument> h = db.collection(header).document(id).get();
        SupaQuery lineQuery = db.collection(detail).whereEqualTo(key, id);
        if (!admin) {
            lineQuery = lineQuery.whereEqualTo("userId", auth.getUid());
        }
        Task<SupaQueryResult> lines = lineQuery.get();
        SupaQuery stateQuery = db.collection("LichSuTrangThai").whereEqualTo("orderId", id);
        if (!admin) {
            stateQuery = stateQuery.whereEqualTo("userId", auth.getUid());
        }
        Task<SupaQueryResult> states = stateQuery.get();
        return Tasks.whenAll(h, lines, states).continueWith(t -> {
            if (!t.isSuccessful()) {
                throw Objects.requireNonNull(t.getException());
            }
            if (!h.getResult().exists()) {
                throw new IllegalStateException("Không tìm thấy dữ liệu.");
            }
            Map<String, Object> m = new HashMap<>(Objects.requireNonNull(h.getResult().getData()));
            m.put("id", id);
            m.put("items", docRows(lines.getResult()));
            List<Map<String, Object>> rows = docRows(states.getResult());
            rows.sort((a, b) -> Double.compare(num(a, "at"), num(b, "at")));
            m.put("history", rows);
            return m;
        });
    }

    public static DonHang orderMap(String id, Map<String, Object> m) {
        DonHang o = new DonHang(id, new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date((long) num(m, "createdAt"))), str(m, "status"), items(rows(m, "items")), num(m, "subtotal"), num(m, "shipping"), num(m, "total"), str(m, "recipient"), str(m, "phone"), str(m, "address"), str(m, "paymentMethod"), str(m, "shippingMethod"));
        o.setCreatedAt((long) num(m, "createdAt"));
        o.setGiamGia(num(m, "discount"));
        o.setTrangThaiThanhToan(str(m, "paymentStatus"));
        o.setLichSu(rows(m, "history"));
        return o;
    }

    private static void refreshProducts() {
        products.clear();
        for (Map.Entry<String, Map<String, Object>> e : productData.entrySet()) {
            if (categories.containsKey(str(e.getValue(), "categoryId"))) {
                products.add(product(e.getKey(), e.getValue()));
            }
        }
        changed();
    }

    public static List<String> strings(Object value) {
        List<String> result = new ArrayList<>();
        if (value instanceof List) {
            for (Object item : (List<?>) value) {
                if (item instanceof String) {
                    result.add((String)item);
                }
            }
        }
        return result;
    }
}
