package com.example.ungdungbanthoitrang.supabase;

import android.os.Handler;
import android.util.Log;

import com.example.ungdungbanthoitrang.repository.SupabaseStore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/** Realtime change notifications for support tables; REST snapshots remain the source of truth. */
public final class SupaRealtime {
    interface ErrorListener {
        void onError(Exception error);
    }

    private static final String TAG = "SupaRealtime";
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .build();

    private SupaRealtime() {
    }

    static SupaSubscription watch(String collection, Map<String, String> filters,
                                  Runnable onChange, ErrorListener onError) {
        String table;
        String filterColumn = null;
        String filterValue = null;
        if ("YeuCauHoTro".equals(collection)) {
            table = "yeu_cau_ho_tro";
            if (filters.containsKey("userId")) {
                filterColumn = "ma_tai_khoan";
                filterValue = filters.get("userId");
            }
        } else if ("TinNhan".equals(collection)) {
            table = "tin_nhan_ho_tro";
            if (filters.containsKey("ticketId")) {
                filterColumn = "ma_yeu_cau";
                filterValue = filters.get("ticketId");
            }
        } else {
            return () -> { };
        }

        RealtimeWatch watch = new RealtimeWatch(table, filterColumn, filterValue, onChange, onError);
        watch.start();
        return watch::stop;
    }

    static SupaSubscription watchDocument(String collection, String id,
                                          Runnable onChange, ErrorListener onError) {
        if (!"YeuCauHoTro".equals(collection)) return () -> { };
        RealtimeWatch watch = new RealtimeWatch("yeu_cau_ho_tro", "ma_yeu_cau", id,
                onChange, onError);
        watch.start();
        return watch::stop;
    }

    private static final class RealtimeWatch {
        private final String table;
        private final String filterColumn;
        private final String filterValue;
        private final Runnable onChange;
        private final ErrorListener onError;
        private final Handler main = new Handler(android.os.Looper.getMainLooper());
        private final String channel = "support-" + UUID.randomUUID();
        private final Runnable foregroundRefresh = this::connect;
        private final Runnable backgroundPause = this::pause;
        private volatile boolean stopped;
        private boolean errorReported;
        private volatile boolean connecting;
        private int retrySeconds = 1;
        private volatile WebSocket socket;
        private Runnable reconnect;
        private Runnable heartbeat;
        private long ref = 1;

        RealtimeWatch(String table, String filterColumn, String filterValue,
                      Runnable onChange, ErrorListener onError) {
            this.table = table;
            this.filterColumn = filterColumn;
            this.filterValue = filterValue;
            this.onChange = onChange;
            this.onError = onError;
        }

        void start() {
            SupaDb.register(foregroundRefresh);
            SupaDb.registerPause(backgroundPause);
            connect();
        }

        void stop() {
            stopped = true;
            SupaDb.unregister(foregroundRefresh);
            SupaDb.unregisterPause(backgroundPause);
            main.removeCallbacks(reconnect);
            main.removeCallbacks(heartbeat);
            if (socket != null) {
                socket.close(1000, "Subscription removed");
                socket = null;
            }
        }

        private void pause() {
            main.removeCallbacks(reconnect);
            main.removeCallbacks(heartbeat);
            WebSocket current = socket;
            socket = null;
            if (current != null) current.close(1000, "App backgrounded");
        }

        private void connect() {
            if (stopped || connecting || !SupaDb.isForeground() || socket != null) return;
            connecting = true;
            SupaHttp.async(() -> {
                String token = SupabaseStore.auth.accessToken();
                String wsUrl = SupaHttp.url().replaceFirst("^https://", "wss://")
                        + "/realtime/v1/websocket?apikey=" + SupaHttp.enc(SupaHttp.publicKey())
                        + "&vsn=1.0.0";
                Request request = new Request.Builder().url(wsUrl).build();
                return new Connection(request, token);
            }).addOnCompleteListener(task -> {
                connecting = false;
                if (stopped || !SupaDb.isForeground()) return;
                if (!task.isSuccessful()) {
                    reportError(task.getException());
                    scheduleReconnect();
                    return;
                }
                Connection connection = task.getResult();
                socket = CLIENT.newWebSocket(connection.request, new Listener(connection.token));
            });
        }

        private JSONObject joinPayload(String token) throws JSONException {
            JSONObject postgresChange = new JSONObject()
                    .put("event", "*")
                    .put("schema", "public")
                    .put("table", table);
            if (filterColumn != null && filterValue != null) {
                postgresChange.put("filter", filterColumn + "=eq." + filterValue);
            }
            JSONArray changes = new JSONArray().put(postgresChange);
            JSONObject config = new JSONObject()
                    .put("broadcast", new JSONObject().put("ack", false).put("self", false))
                    .put("presence", new JSONObject().put("enabled", false).put("key", ""))
                    .put("postgres_changes", changes);
            return new JSONObject().put("config", config).put("access_token", token);
        }

        private void sendHeartbeat() {
            if (stopped || socket == null || !SupaDb.isForeground()) return;
            JSONObject heartbeatMessage = new JSONObject();
            try {
                heartbeatMessage.put("topic", "phoenix");
                heartbeatMessage.put("event", "heartbeat");
                heartbeatMessage.put("payload", new JSONObject());
                heartbeatMessage.put("ref", Long.toString(ref++));
                socket.send(heartbeatMessage.toString());
            } catch (JSONException e) {
                reportError(e);
            }
            heartbeat = () -> sendHeartbeat();
            main.postDelayed(heartbeat, TimeUnit.SECONDS.toMillis(25));
        }

        private void scheduleReconnect() {
            if (stopped || reconnect != null) return;
            long delay = retrySeconds;
            retrySeconds = Math.min(retrySeconds * 2, 60);
            reconnect = () -> {
                reconnect = null;
                connect();
            };
            main.postDelayed(reconnect, TimeUnit.SECONDS.toMillis(delay));
        }

        private void reportError(Exception error) {
            Log.w(TAG, "Realtime subscription failed for " + table, error);
            if (!errorReported && onError != null) {
                errorReported = true;
                main.post(() -> onError.onError(error));
            }
        }

        private final class Listener extends WebSocketListener {
            private final String token;

            Listener(String token) {
                this.token = token;
            }

            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                if (stopped) {
                    webSocket.close(1000, "Subscription removed");
                    return;
                }
                socket = webSocket;
                retrySeconds = 1;
                try {
                    JSONObject join = new JSONObject()
                            .put("topic", "realtime:" + channel)
                            .put("event", "phx_join")
                            .put("payload", joinPayload(token))
                            .put("ref", Long.toString(ref++));
                    webSocket.send(join.toString());
                    sendHeartbeat();
                } catch (JSONException e) {
                    reportError(e);
                    webSocket.close(1002, "Invalid join payload");
                }
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                try {
                    JSONObject message = new JSONObject(text);
                    if ("postgres_changes".equals(message.optString("event"))) {
                        main.post(onChange);
                    } else if ("phx_reply".equals(message.optString("event"))) {
                        JSONObject payload = message.optJSONObject("payload");
                        if (payload != null && "error".equals(payload.optString("status"))) {
                            JSONObject response = payload.optJSONObject("response");
                            String details = response == null
                                    ? "Supabase Realtime từ chối đăng ký."
                                    : response.toString();
                            reportError(new IllegalStateException(details));
                            webSocket.close(1008, "Subscription rejected");
                        }
                    }
                } catch (JSONException e) {
                    reportError(e);
                }
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable error, Response response) {
                connecting = false;
                socket = null;
                main.removeCallbacks(heartbeat);
                reportError(error instanceof Exception ? (Exception) error : new Exception(error));
                if (SupaDb.isForeground()) scheduleReconnect();
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                connecting = false;
                if (socket == webSocket) socket = null;
                main.removeCallbacks(heartbeat);
                if (!stopped && SupaDb.isForeground()) scheduleReconnect();
            }
        }
    }

    private static final class Connection {
        final Request request;
        final String token;

        Connection(Request request, String token) {
            this.request = request;
            this.token = token;
        }
    }
}
