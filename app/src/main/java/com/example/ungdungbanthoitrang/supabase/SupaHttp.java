package com.example.ungdungbanthoitrang.supabase;

import android.content.Context;
import com.example.ungdungbanthoitrang.BuildConfig;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.TimeUnit;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;

/** Supabase REST/Auth/Edge transport. Only project URL + PUBLIC publishable key in app. */
public final class SupaHttp {
    private SupaHttp() {}

    public static final class ApiException extends IOException {
        private final String errorCode;
        private final int statusCode;

        ApiException(String message, String errorCode, int statusCode) {
            super(message);
            this.errorCode = errorCode;
            this.statusCode = statusCode;
        }

        public String getErrorCode() {
            return errorCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }

    public static final class HttpResult {
        public final Object body;
        public final int statusCode;
        public final String errorCode;

        HttpResult(Object body, int statusCode, String errorCode) {
            this.body = body;
            this.statusCode = statusCode;
            this.errorCode = errorCode;
        }
    }

    public static final ExecutorService IO = Executors.newFixedThreadPool(5);
    private static final OkHttpClient HEADER_REQUEST_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build();
    private static Context app;
    public static void init(Context context){app=context.getApplicationContext();}
    public static Context context(){return app;}
    public static <T> Task<T> async(Callable<T> work){
        TaskCompletionSource<T> result = new TaskCompletionSource<>();
        IO.execute(() -> {
            try {
                result.setResult(work.call());
            } catch (Exception error) {
                result.setException(error);
            }
        });
        return result.getTask();
    }
    public static String url(){return BuildConfig.SUPABASE_URL.trim().replaceAll("/$","");}
    public static String publicKey(){return BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim();}
    static ApiException authError(String responseBody, int status) {
        String message = "Lỗi kết nối Supabase (HTTP " + status + ").";
        String errorCode = null;
        try {
            JSONObject response = new JSONObject(responseBody);
            message = response.optString("message", response.optString("msg",
                    response.optString("error_description", response.optString("error", message))));
            errorCode = responseErrorCode(response);
            if ("Invalid login credentials".equals(message)) {
                message = "Email hoặc mật khẩu không chính xác.";
            }
            if ("Email not confirmed".equals(message)) {
                message = "Email chưa được xác minh. Hãy kiểm tra hộp thư.";
            }
        } catch (JSONException ignored) {
        }
        return new ApiException(message, errorCode, status);
    }

    private static String responseErrorCode(JSONObject response) {
        String code = response.optString("code", "");
        if (code.isEmpty()) code = response.optString("error_code", "");
        if (code.isEmpty()) {
            String error = response.optString("error", "");
            if (error.matches("[a-zA-Z][a-zA-Z0-9_]*")) code = error;
        }
        return code;
    }

    private static String responseErrorCode(String responseBody) {
        try {
            return responseErrorCode(new JSONObject(responseBody));
        } catch (JSONException ignored) {
            return "";
        }
    }

    public static void checkConfig(){
        if(!url().matches("https://[A-Za-z0-9-]+\\.supabase\\.co") || publicKey().length()<20)
            throw new IllegalStateException("Chưa cấu hình SUPABASE_URL và SUPABASE_PUBLISHABLE_KEY trong local.properties. Xem README_SUPABASE.md.");
    }
    public static String enc(String value){try{return java.net.URLEncoder.encode(value,"UTF-8");}catch(Exception e){throw new IllegalStateException(e);}}
    /** JSON response can be JSONArray or JSONObject. Must call on background thread. */
    public static Object request(String method,String path,Object data,boolean withSession) throws Exception {
        String token=withSession?SupaAuth.get().accessToken():null;
        return requestWithToken(method,path,data,token);
    }
    public static Object requestWithHeaders(String method, String path, Object data, Map<String, String> headers, boolean withSession) throws Exception {
        String token = withSession ? SupaAuth.get().accessToken() : null;
        checkConfig();
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper())
            throw new IllegalStateException("Không thực hiện HTTP trên UI thread.");
        MediaType requestMediaType = null;
        Request.Builder requestBuilder = new Request.Builder()
                .url(url() + path)
                .header("apikey", publicKey())
                .header("Accept", "application/json");
        if (token != null && !token.isEmpty()) {
            requestBuilder.header("Authorization", "Bearer " + token);
        }
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                if ("Content-Type".equalsIgnoreCase(entry.getKey())) {
                    requestMediaType = MediaType.parse(entry.getValue());
                } else {
                    requestBuilder.header(entry.getKey(), entry.getValue());
                }
            }
        }

        RequestBody requestBody = null;
        if (data instanceof byte[]) {
            MediaType mediaType = requestMediaType == null
                    ? MediaType.parse("application/octet-stream") : requestMediaType;
            requestBody = RequestBody.create((byte[]) data, mediaType);
        } else if (data != null) {
            MediaType mediaType = requestMediaType == null
                    ? MediaType.parse("application/json; charset=utf-8") : requestMediaType;
            requestBody = RequestBody.create(data.toString().getBytes(StandardCharsets.UTF_8),
                    mediaType);
        } else if ("POST".equalsIgnoreCase(method)
                || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method)) {
            MediaType mediaType = requestMediaType == null
                    ? MediaType.parse("application/json; charset=utf-8") : requestMediaType;
            requestBody = RequestBody.create(new byte[0], mediaType);
        } else if (requestMediaType != null) {
            requestBuilder.header("Content-Type", requestMediaType.toString());
        }

        Request request = requestBuilder.method(method, requestBody).build();
        try (Response response = HEADER_REQUEST_CLIENT.newCall(request).execute()) {
            int status = response.code();
            String raw = "";
            if (response.body() != null) {
                try (InputStream in = response.body().byteStream();
                     ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        bytes.write(buf, 0, n);
                        if (bytes.size() > 3_000_000) {
                            throw new IOException("Phản hồi máy chủ quá lớn.");
                        }
                    }
                    raw = bytes.toString("UTF-8");
                }
            }
            if (!response.isSuccessful()) {
                String error = "Lỗi kết nối Supabase";
                try {
                    JSONObject j = new JSONObject(raw);
                    error = j.optString("message", j.optString("msg",
                            j.optString("error_description", j.optString("error", error))));
                } catch (Exception ignored) {
                }
                throw new IOException(error + " (HTTP " + status + ").");
            }
            if (raw.isEmpty()) return new JSONObject();
            String trimmed = raw.trim();
            return trimmed.startsWith("[") ? new JSONArray(trimmed) : new JSONObject(trimmed);
        }
    }
    public static Object requestWithToken(String method,String path,Object data,String token) throws Exception {
        return requestWithTokenResult(method, path, data, token).body;
    }

    public static HttpResult requestWithTokenResult(String method, String path, Object data,
                                                     String token) throws Exception {
        checkConfig();
        if(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())
            throw new IllegalStateException("Không thực hiện HTTP trên UI thread.");
        URL target=new URL(url()+path);
        HttpURLConnection c=(HttpURLConnection)target.openConnection();
        try {
            c.setRequestMethod(method);c.setConnectTimeout(12000);c.setReadTimeout(20000);
            c.setRequestProperty("apikey",publicKey());
            c.setRequestProperty("Accept","application/json");
            if(token!=null&&!token.isEmpty()) c.setRequestProperty("Authorization","Bearer "+token);
            if(data!=null){
                c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");
                byte[] bytes=data.toString().getBytes(StandardCharsets.UTF_8);
                try(OutputStream out=c.getOutputStream()){out.write(bytes);}
            }
            int status=c.getResponseCode();
            InputStream stream=status>=200&&status<300?c.getInputStream():c.getErrorStream();
            String raw="";
            if(stream!=null)try(InputStream in=stream;ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                byte[] buf=new byte[4096];int n;
                while((n=in.read(buf))!=-1){bytes.write(buf,0,n);if(bytes.size()>3_000_000)throw new IOException("Phản hồi máy chủ quá lớn.");}
                raw=bytes.toString("UTF-8");
            }
            if(status<200||status>=300){
                throw authError(raw, status);
            }
            if(raw.isEmpty())return new HttpResult(new JSONObject(), status, "");
            String trimmed=raw.trim();
            Object body = trimmed.startsWith("[") ? new JSONArray(trimmed) : new JSONObject(trimmed);
            return new HttpResult(body, status, responseErrorCode(raw));
        }finally{c.disconnect();}
    }
    public static JSONObject object(Object response) throws JSONException {
        if(response instanceof JSONObject)return (JSONObject)response;
        throw new JSONException("Phản hồi JSON không hợp lệ.");
    }
    public static Map<String,Object> asMap(JSONObject object) throws JSONException {
        Map<String,Object> value=new LinkedHashMap<>();
        Iterator<String> keys=object.keys();
        while(keys.hasNext()){String key=keys.next();value.put(key,fromJson(object.opt(key)));}
        return value;
    }
    public static Object fromJson(Object value) throws JSONException {
        if(value==null||value==JSONObject.NULL)return null;
        if(value instanceof JSONObject)return asMap((JSONObject)value);
        if(value instanceof JSONArray){List<Object> a=new ArrayList<>();JSONArray source=(JSONArray)value;
            for(int i=0;i<source.length();i++)a.add(fromJson(source.opt(i)));return a;}
        return value;
    }
}
