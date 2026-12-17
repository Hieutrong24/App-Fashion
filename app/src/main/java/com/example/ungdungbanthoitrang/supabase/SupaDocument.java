package com.example.ungdungbanthoitrang.supabase;

import java.util.LinkedHashMap;
import java.util.Map;

/** A Supabase relational view row converted to Firestore-era model data. */
public final class SupaDocument {

    private final String collection;
    private final String id;
    private final Map<String, Object> data;

    SupaDocument(String collection, String id, Map<String, Object> data) {
        this.collection = collection;
        this.id = id;
        this.data = data;
    }

    public String getId() {
        return id;
    }

    public boolean exists() {
        return data != null;
    }

    public Map<String, Object> getData() {
        if (data == null) {
            return null;
        }

        return new LinkedHashMap<>(data);
    }

    public Object get(String key) {
        if (data == null) {
            return null;
        }

        return data.get(key);
    }

    public String getString(String key) {
        Object value = get(key);

        if (value == null) {
            return null;
        }

        return value.toString();
    }

    public Boolean getBoolean(String key) {
        Object value = get(key);

        if (value instanceof Boolean) {
            return (Boolean) value;
        }

        return null;
    }

    public SupaDocumentRef getReference() {
        return new SupaDocumentRef(collection, id);
    }
}