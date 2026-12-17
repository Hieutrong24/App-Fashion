package com.example.ungdungbanthoitrang.supabase;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import java.security.KeyStore;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

final class SecureSession {

    private static final String ALIAS = "banthoitrang_supabase_auth_v1";

    private final Context context;

    SecureSession(Context context) {
        this.context = context.getApplicationContext();
    }

    private SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);

        KeyStore.Entry entry = store.getEntry(ALIAS, null);

        if (entry instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }

        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");

        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build();

        generator.init(spec);

        return generator.generateKey();
    }

    synchronized void put(String json) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key());

            byte[] iv = cipher.getIV();
            byte[] data = cipher.doFinal(json.getBytes(StandardCharsets.UTF_8));

            byte[] packed = new byte[iv.length + data.length];
            System.arraycopy(iv, 0, packed, 0, iv.length);
            System.arraycopy(data, 0, packed, iv.length, data.length);

            context.getSharedPreferences("supabase_secure", Context.MODE_PRIVATE)
                    .edit()
                    .putString("session", Base64.encodeToString(packed, Base64.NO_WRAP))
                    .apply();
        } catch (Exception e) {
            throw new IllegalStateException("Không thể lưu phiên đăng nhập an toàn.", e);
        }
    }

    synchronized String get() {
        String raw = context.getSharedPreferences("supabase_secure", Context.MODE_PRIVATE)
                .getString("session", null);

        if (raw == null) {
            return null;
        }

        try {
            byte[] packed = Base64.decode(raw, Base64.NO_WRAP);

            if (packed.length < 29) {
                return null;
            }

            byte[] iv = Arrays.copyOfRange(packed, 0, 12);
            GCMParameterSpec spec = new GCMParameterSpec(128, iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), spec);

            byte[] decrypted = cipher.doFinal(packed, 12, packed.length - 12);

            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            clear();
            return null;
        }
    }

    synchronized void clear() {
        context.getSharedPreferences("supabase_secure", Context.MODE_PRIVATE)
                .edit()
                .remove("session")
                .apply();
    }
}