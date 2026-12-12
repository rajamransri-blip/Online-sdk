package com.universalsdk.platform.backend;

import org.json.JSONObject;

/** Provider-neutral CRUD contract. Implementations must never expose provider secrets to logs. */
public interface BackendAdapter {
    String name();
    String get(String path);
    String set(String path, String jsonBody);
    String patch(String path, String jsonBody);
    String remove(String path);
    default String health() { return "{\"provider\":\"" + name() + "\",\"ok\":true}"; }

    static String error(String provider, String message) {
        JSONObject out = new JSONObject();
        try {
            out.put("provider", provider);
            out.put("ok", false);
            out.put("status", 0);
            out.put("error", message == null ? "Unknown error" : message);
        } catch (Exception ignored) {}
        return out.toString();
    }
}
