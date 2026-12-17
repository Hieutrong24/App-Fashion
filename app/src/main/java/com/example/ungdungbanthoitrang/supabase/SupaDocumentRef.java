package com.example.ungdungbanthoitrang.supabase;

import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import com.google.android.gms.tasks.Task;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Map;

public final class SupaDocumentRef {

    public interface Listener {
        void onSnapshot(SupaDocument doc, Exception error);
    }

    private final String collection;
    private final String id;

    SupaDocumentRef(String collection, String id) {
        this.collection = collection;
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public Task<SupaDocument> get() {
        return get(SupaSource.SERVER);
    }

    public Task<SupaDocument> get(SupaSource source) {
        return SupaHttp.async(() -> {
            String viewName = SupaTables.view(collection);
            String encodedId = SupaHttp.enc(id);
            String path = "/rest/v1/" + viewName + "?select=id,data&id=eq." + encodedId + "&limit=1";

            JSONArray array = (JSONArray) SupaHttp.request("GET", path, null, true);

            if (array.length() == 0) {
                return new SupaDocument(collection, id, null);
            }

            JSONObject row = array.getJSONObject(0);
            Map<String, Object> data = SupaHttp.asMap(row.getJSONObject("data"));

            return new SupaDocument(collection, id, data);
        });
    }

    public SupaSubscription addSnapshotListener(Listener listener) {
        final boolean[] stopped = {false};
        final boolean[] running = {false};
        final String[] previous = {null};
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

                if (!task.isSuccessful()) {
                    listener.onSnapshot(null, task.getException());
                    return;
                }

                SupaDocument current = task.getResult();
                String signature = current.exists() ? current.getData().toString() : "<missing>";

                if (!signature.equals(previous[0])) {
                    previous[0] = signature;
                    listener.onSnapshot(current, null);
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
                SupaDb.UI.postDelayed(this, 15000);
            }
        };

        SupaDb.register(refresh);
        SupaDb.UI.post(poll[0]);

        SupaSubscription realtime = SupaRealtime.watchDocument(collection, id, refresh,
                listenerError -> listener.onSnapshot(null, listenerError));

        return () -> {
            stopped[0] = true;
            SupaDb.UI.removeCallbacks(poll[0]);
            SupaDb.unregister(refresh);
            realtime.remove();
        };
    }

    public Task<Void> update(Map<String, Object> fields) {
        if (!"ThongBao".equals(collection)) {
            return SupaHttp.async(() -> {
                throw new IllegalStateException("Chỉ backend Edge Function được thay đổi dữ liệu.");
            });
        }

        return SupabaseStore.call("markNotification", SupabaseStore.map("id", id))
                .continueWith(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }

                    return (Void) null;
                });
    }
}