package com.example.ungdungbanthoitrang.supabase;

import com.google.android.gms.tasks.Task;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Safe read-only document query over Supabase REST/PostgREST. */
public final class SupaQuery {

    public interface Listener {
        void onSnapshot(SupaQueryResult snapshot, Exception error);
    }

    private final String collection;
    private final Map<String, String> equalFilters;

    SupaQuery(String name) {
        this(name, new LinkedHashMap<>());
    }

    private SupaQuery(String name, Map<String, String> filters) {
        collection = name;
        equalFilters = filters;
    }

    public SupaQuery whereEqualTo(String key, Object value) {
        if (!key.matches("[A-Za-z][A-Za-z0-9_]{0,50}")) {
            throw new IllegalArgumentException("Tên cột không hợp lệ.");
        }

        Map<String, String> next = new LinkedHashMap<>(equalFilters);
        next.put(key, value == null ? "null" : String.valueOf(value));

        return new SupaQuery(collection, next);
    }

    private String uri(int limit, int offset) {
        StringBuilder url = new StringBuilder("/rest/v1/")
                .append(SupaTables.view(collection))
                .append("?select=id,data&order=id.asc&limit=")
                .append(limit)
                .append("&offset=")
                .append(offset);

        for (Map.Entry<String, String> entry : equalFilters.entrySet()) {
            // Backwards compatible JSONB read projection over relational SQL views.
            url.append('&')
                    .append(SupaHttp.enc("data->>" + entry.getKey()))
                    .append("=eq.")
                    .append(SupaHttp.enc(entry.getValue()));
        }

        return url.toString();
    }

    public Task<SupaQueryResult> get() {
        return get(SupaSource.SERVER);
    }

    public Task<SupaQueryResult> get(SupaSource source) {
        return SupaHttp.async(() -> {
            List<SupaDocument> rows = new ArrayList<>();

            for (int offset = 0; offset < 5000; offset += 500) {
                Object raw = SupaHttp.request("GET", uri(500, offset), null, true);

                if (!(raw instanceof JSONArray)) {
                    throw new IllegalStateException("Supabase trả về danh sách không hợp lệ.");
                }

                JSONArray array = (JSONArray) raw;

                for (int i = 0; i < array.length(); i++) {
                    JSONObject row = array.getJSONObject(i);
                    JSONObject data = row.optJSONObject("data");

                    String id = row.getString("id");
                    Map<String, Object> documentData = data == null ? null : SupaHttp.asMap(data);

                    rows.add(new SupaDocument(collection, id, documentData));
                }

                if (array.length() < 500) {
                    break;
                }
            }

            return new SupaQueryResult(rows);
        });
    }

    public SupaDocumentRef document(String id) {
        return new SupaDocumentRef(collection, id);
    }

    public SupaSubscription addSnapshotListener(Listener listener) {
        int delay;

        if (collection.equals("TinNhan") || collection.equals("YeuCauHoTro")) {
            delay = 8000;
        } else if (collection.equals("DonHang") || collection.equals("ThongBao")) {
            delay = 15000;
        } else if (collection.equals("SanPham")
                || collection.equals("DanhMuc")
                || collection.equals("MaGiamGia")) {
            delay = 60000;
        } else {
            delay = 30000;
        }

        final boolean[] stopped = {false};
        final boolean[] running = {false};
        final String[] fingerprint = {null};
        final Runnable[] poll = {null};

        Runnable refresh = () -> {
            if (stopped[0] || running[0] || !SupaDb.isForeground()) {
                return;
            }

            running[0] = true;

            get().addOnCompleteListener(task -> {
                running[0] = false;

                if (stopped[0]) {
                    return;
                }

                if (task.isSuccessful()) {
                    SupaQueryResult result = task.getResult();

                    // Snapshot equality by data, not by Java object identity.
                    StringBuilder signature = new StringBuilder();

                    for (SupaDocument doc : result) {
                        signature.append(doc.getId())
                                .append(':')
                                .append(doc.getData())
                                .append('|');
                    }

                    String value = signature.toString();

                    if (!value.equals(fingerprint[0])) {
                        fingerprint[0] = value;
                        listener.onSnapshot(result, null);
                    }
                } else {
                    listener.onSnapshot(null, task.getException());
                }
            });
        };

        poll[0] = new Runnable() {
            @Override
            public void run() {
                if (stopped[0]) {
                    return;
                }

                refresh.run();
                SupaDb.UI.postDelayed(this, delay);
            }
        };

        SupaDb.register(refresh);
        SupaDb.UI.post(poll[0]);

        SupaSubscription realtime = SupaRealtime.watch(collection, equalFilters, refresh,
                error -> listener.onSnapshot(null, error));

        return () -> {
            stopped[0] = true;
            SupaDb.UI.removeCallbacks(poll[0]);
            SupaDb.unregister(refresh);
            realtime.remove();
        };
    }
}