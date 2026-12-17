package com.example.ungdungbanthoitrang.supabase;

import android.content.Context;
import android.text.TextUtils;
import android.util.Log;

import com.google.android.gms.tasks.Task;

import org.json.JSONObject;

import java.util.List;
import java.util.Map;

/** Supabase GoTrue /auth/v1 using HTTPS. No Firebase Auth dependency. */
public final class SupaAuth {

    public enum SignupResult {
        CHECK_EMAIL,
        ALREADY_REGISTERED
    }

    private static SupaAuth instance;

    private final SecureSession storage;
    private JSONObject session;
    private JSONObject user;
    private long expiresAt;

    private SupaAuth(Context context) {
        storage = new SecureSession(context);

        try {
            String saved = storage.get();

            if (saved != null) {
                session = new JSONObject(saved);
                user = session.optJSONObject("user");
                expiresAt = session.optLong("local_expires_at", 0);
            }
        } catch (Exception e) {
            storage.clear();
            session = null;
            user = null;
        }
    }

    public static synchronized SupaAuth init(Context context) {
        if (instance == null) {
            instance = new SupaAuth(context);
        }

        return instance;
    }

    public static synchronized SupaAuth get() {
        if (instance == null) {
            throw new IllegalStateException("SupabaseAuth chưa được khởi tạo.");
        }

        return instance;
    }

    public synchronized SupaUser getCurrentUser() {
        return session != null && user != null ? new SupaUser(this) : null;
    }

    public synchronized String getUid() {
        return user == null ? null : user.optString("id", null);
    }

    public synchronized String getEmail() {
        return user == null ? null : user.optString("email", null);
    }

    synchronized boolean emailVerified() {
        return user != null
                && !user.isNull("email_confirmed_at")
                && !user.optString("email_confirmed_at", "").isEmpty();
    }

    private synchronized void save(JSONObject fresh) throws Exception {
        JSONObject next = new JSONObject(fresh.toString());
        long localExpiry = System.currentTimeMillis()
                + 1000L * Math.max(60, next.optLong("expires_in", 3600) - 30);

        next.put("local_expires_at", localExpiry);

        if (next.optJSONObject("user") == null && user != null) {
            next.put("user", user);
        }

        session = next;
        user = next.optJSONObject("user");
        expiresAt = localExpiry;

        storage.put(next.toString());
    }

    public synchronized String accessToken() throws Exception {
        if (session == null) {
            return null;
        }

        if (System.currentTimeMillis() > expiresAt) {
            String refresh = session.optString("refresh_token", "");

            if (refresh.isEmpty()) {
                throw new IllegalStateException("Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại.");
            }

            try {
                JSONObject data = new JSONObject().put("refresh_token", refresh);
                JSONObject next = SupaHttp.object(SupaHttp.request("POST", "/auth/v1/token?grant_type=refresh_token", data, false));

                save(next);
            } catch (Exception e) {
                signOutLocal();
                throw e;
            }
        }

        return session.optString("access_token", null);
    }

    public Task<SupaUser> signInWithEmailAndPassword(String email, String password) {
        return SupaHttp.async(() -> {
            JSONObject data = new JSONObject()
                    .put("email", email.trim())
                    .put("password", password);

            JSONObject next = SupaHttp.object(SupaHttp.request("POST", "/auth/v1/token?grant_type=password", data, false));

            synchronized (this) {
                save(next);
            }

            if (!emailVerified()) {
                throw new IllegalStateException("Email chưa xác minh.");
            }

            return getCurrentUser();
        });
    }

    public Task<SignupResult> signUp(String email, String password, String name, String phone) {
        return SupaHttp.async(() -> {
            JSONObject data = new JSONObject()
                    .put("email", email.trim())
                    .put("password", password)
                    .put("data", new JSONObject()
                            .put("name", name.trim())
                            .put("ho_ten", name.trim())
                            .put("phone", phone.trim()));

            try {
                SupaHttp.HttpResult response = SupaHttp.requestWithTokenResult(
                        "POST", "/auth/v1/signup", data, null);
                Log.i("SupaAuth", "signup status=" + response.statusCode
                        + " error_code=" + safeErrorCode(response.errorCode));
                return classifySignupResponse(SupaHttp.asMap(SupaHttp.object(response.body)));
            } catch (SupaHttp.ApiException error) {
                Log.i("SupaAuth", "signup status=" + error.getStatusCode()
                        + " error_code=" + safeErrorCode(error.getErrorCode()));
                throw error;
            } catch (Exception error) {
                Log.i("SupaAuth", "signup status=unavailable error_code=none");
                throw error;
            }
        });
    }

    static SignupResult classifySignupResponse(Map<String, Object> response) {
        Object nestedUser = response.get("user");
        Map<?, ?> user = nestedUser instanceof Map ? (Map<?, ?>) nestedUser : response;
        Object identities = user.get("identities");
        // GoTrue can return a successful signup response with no identities for an existing user.
        if (identities instanceof List && ((List<?>) identities).isEmpty()) {
            return SignupResult.ALREADY_REGISTERED;
        }
        return SignupResult.CHECK_EMAIL;
    }

    private static String safeErrorCode(String errorCode) {
        return errorCode != null && errorCode.matches("[a-zA-Z][a-zA-Z0-9_]*")
                ? errorCode : "none";
    }

    public static boolean isAlreadyRegistered(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SupaHttp.ApiException) {
                String code = ((SupaHttp.ApiException) cause).getErrorCode();
                if ("user_already_exists".equals(code) || "email_exists".equals(code)) return true;
            }
        }
        return false;
    }

    public Task<Void> resendSignUp(String email) {
        return SupaHttp.async(() -> {
            JSONObject data = new JSONObject()
                    .put("type", "signup")
                    .put("email", email.trim());

            SupaHttp.request("POST", "/auth/v1/resend", data, false);

            return null;
        });
    }

    public Task<Void> sendPasswordResetEmail(String email) {
        return SupaHttp.async(() -> {
            String path = "/auth/v1/recover?redirect_to="
                    + SupaHttp.enc("banthoitrang://auth/reset");

            JSONObject data = new JSONObject().put("email", email.trim());

            SupaHttp.request("POST", path, data, false);

            return null;
        });
    }

    /** Consume a Supabase recovery redirect and verify the access token via /auth/v1/user. */
    public Task<Void> acceptRecovery(String access, String refresh) {
        return SupaHttp.async(() -> {
            if (access == null || access.isEmpty() || refresh == null || refresh.isEmpty()) {
                throw new IllegalArgumentException("Liên kết khôi phục không hợp lệ hoặc đã hết hạn.");
            }

            synchronized (this) {
                JSONObject recoverySession = new JSONObject()
                        .put("access_token", access)
                        .put("refresh_token", refresh)
                        .put("expires_in", 3000);

                save(recoverySession);
            }

            try {
                JSONObject verified = SupaHttp.object(SupaHttp.request("GET", "/auth/v1/user", null, true));

                synchronized (this) {
                    user = verified;
                    session.put("user", verified);
                    storage.put(session.toString());
                }
            } catch (Exception e) {
                signOutLocal();
                throw e;
            }

            return null;
        });
    }

    public Task<Void> reload() {
        return SupaHttp.async(() -> {
            JSONObject response = SupaHttp.object(SupaHttp.request("GET", "/auth/v1/user", null, true));

            synchronized (this) {
                if (session != null) {
                    user = response;
                    session.put("user", response);
                    storage.put(session.toString());
                }
            }

            return null;
        });
    }

    public Task<String> getAccessTokenTask(boolean refresh) {
        return SupaHttp.async(() -> {
            if (refresh) {
                synchronized (this) {
                    if (session != null) {
                        expiresAt = 0;
                    }
                }
            }

            return accessToken();
        });
    }

    public Task<Void> updatePassword(String password) {
        return SupaHttp.async(() -> {
            if (password == null || password.length() < 8) {
                throw new IllegalArgumentException("Mật khẩu cần ít nhất 8 ký tự.");
            }

            JSONObject data = new JSONObject().put("password", password);
            JSONObject result = SupaHttp.object(SupaHttp.request("PUT", "/auth/v1/user", data, true));

            synchronized (this) {
                if (session != null) {
                    user = result;
                    session.put("user", result);
                    storage.put(session.toString());
                }
            }

            return null;
        });
    }

    /** Re-authenticate with current email/password before sensitive password update. */
    public Task<Void> reauthenticate(String oldPassword) {
        return SupaHttp.async(() -> {
            String email = getEmail();

            if (TextUtils.isEmpty(email)) {
                throw new IllegalStateException("Chưa đăng nhập.");
            }

            JSONObject data = new JSONObject()
                    .put("email", email)
                    .put("password", oldPassword);

            JSONObject next = SupaHttp.object(SupaHttp.request("POST", "/auth/v1/token?grant_type=password", data, false));

            synchronized (this) {
                save(next);
            }

            return null;
        });
    }

    public synchronized void signOutLocal() {
        session = null;
        user = null;
        expiresAt = 0;

        storage.clear();
    }

    public void signOut() {
        // Revoke old server session in background; clear local credentials immediately.
        final String previous;

        synchronized (this) {
            previous = session == null ? null : session.optString("access_token", null);
        }

        signOutLocal();

        if (previous != null && !previous.isEmpty()) {
            SupaHttp.IO.execute(() -> {
                try {
                    SupaHttp.requestWithToken("POST", "/auth/v1/logout", new JSONObject(), previous);
                } catch (Exception ignored) {
                }
            });
        }
    }
}
