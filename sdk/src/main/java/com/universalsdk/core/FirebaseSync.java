package com.universalsdk.core;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import com.universalsdk.platform.diagnostics.CrashLog;

public class FirebaseSync {

    public interface SyncCallback {
        void onConfigUpdated(JSONObject latestConfig);
    }

    private static final String CACHE_KEY = "__universalsdk_live_config__";

    private final String databaseUrl;
    private final String nodeId;
    private final String authToken;
    private final StorageHub storage;
    private final NetworkHub network;
    private volatile boolean running = false;
    private volatile JSONObject liveConfig = new JSONObject();

    public FirebaseSync(String dbUrl, String nodeId, String authToken, StorageHub storage, NetworkHub network) {
        String clean = dbUrl != null ? dbUrl.trim() : "";
        this.databaseUrl = clean.endsWith("/") ? clean.substring(0, clean.length() - 1) : clean;
        this.nodeId = (nodeId != null && !nodeId.trim().isEmpty()) ? nodeId.trim() : "default_app";
        this.authToken = authToken;
        this.storage = storage;
        this.network = network;

        // Load offline cache immediately on boot
        String cached = storage.get(CACHE_KEY, null);
        if (cached != null) {
            try {
                this.liveConfig = new JSONObject(cached);
            } catch (Exception ignored) {}
        }
    }

    public synchronized JSONObject getLiveConfig() {
        try {
            return new JSONObject(liveConfig.toString());
        } catch (Exception e) {
            CrashLog.record("Firebase config snapshot failed", e);
            return new JSONObject();
        }
    }

    public void start(ExecutorService pool, SyncCallback callback) {
        if (running || databaseUrl.isEmpty()) return;
        if (!(databaseUrl.startsWith("https://") || databaseUrl.startsWith("http://"))) {
            CrashLog.breadcrumb("Firebase sync skipped: invalid database URL");
            return;
        }
        running = true;

        // Deliver cached config immediately
        if (callback != null && liveConfig.length() > 0) {
            try { callback.onConfigUpdated(getLiveConfig()); }
            catch (Exception callbackError) { CrashLog.record("Cached Firebase listener failed", callbackError); }
        }

        pool.execute(() -> {
            while (running) {
                HttpURLConnection conn = null;
                try {
                    String endpoint = buildUrl("/sdk/" + nodeId);
                    conn = (HttpURLConnection) new URL(endpoint).openConnection();
                    conn.setRequestMethod("GET");
                    conn.setRequestProperty("Accept", "text/event-stream");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(0);

                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        String currentEvent = "";
                        while (running && (line = reader.readLine()) != null) {
                            if (line.startsWith("event:")) {
                                currentEvent = line.substring(6).trim();
                            } else if (line.startsWith("data:") &&
                                    ("put".equals(currentEvent) || "patch".equals(currentEvent))) {
                                String payload = line.substring(5).trim();
                                applyEvent(currentEvent, payload);
                    if (callback != null) {
                        try { callback.onConfigUpdated(getLiveConfig()); } catch (Exception callbackError) { CrashLog.record("Firebase config listener failed", callbackError); }
                    }
                            }
                        }
                    }
                } catch (Exception error) {
                    CrashLog.record("Firebase SSE reconnect", error);
                    try { Thread.sleep(3000); } catch (InterruptedException ie) { break; }
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        });
    }

    public void stop() {
        running = false;
    }

    // Direct Firebase DB CRUD methods (accessible inside JS scripts via fb.get/set/patch/push)
    public String get(String path) {
        return network.request("GET", buildUrl(path), null, null);
    }

    public String set(String path, String jsonBody) {
        return network.request("PUT", buildUrl(path), "{\"Content-Type\":\"application/json\"}", jsonBody);
    }

    public String patch(String path, String jsonBody) {
        return network.request("PATCH", buildUrl(path), "{\"Content-Type\":\"application/json\"}", jsonBody);
    }

    public String push(String path, String jsonBody) {
        return network.request("POST", buildUrl(path), "{\"Content-Type\":\"application/json\"}", jsonBody);
    }

    public String remove(String path) {
        return network.request("DELETE", buildUrl(path), null, null);
    }

    private String buildUrl(String path) {
        String cleanPath = (path == null || path.isEmpty()) ? "/" : path;
        if (!cleanPath.startsWith("/")) cleanPath = "/" + cleanPath;
        String url = databaseUrl + cleanPath + ".json";
        if (authToken != null && !authToken.isEmpty()) {
            url += "?auth=" + authToken;
        }
        return url;
    }

    private synchronized void applyEvent(String eventType, String jsonStr) {
        try {
            JSONObject wrapper = new JSONObject(jsonStr);
            String path = wrapper.optString("path", "/");
            Object data = wrapper.opt("data");

            if ("/".equals(path)) {
                if (data instanceof JSONObject) {
                    if ("put".equals(eventType)) {
                        liveConfig = (JSONObject) data;
                    } else {
                        mergeJson(liveConfig, (JSONObject) data);
                    }
                } else if (data == null || JSONObject.NULL.equals(data)) {
                    liveConfig = new JSONObject();
                }
            } else {
                updateNestedPath(liveConfig, path, data);
            }
            storage.set(CACHE_KEY, liveConfig.toString());
        } catch (Exception error) { CrashLog.record("Firebase event apply failed", error); }
    }

    private void updateNestedPath(JSONObject root, String path, Object value) throws Exception {
        String[] keys = path.replaceFirst("^/", "").split("/");
        JSONObject current = root;
        for (int i = 0; i < keys.length - 1; i++) {
            JSONObject next = current.optJSONObject(keys[i]);
            if (next == null) {
                next = new JSONObject();
                current.put(keys[i], next);
            }
            current = next;
        }
        if (value == null || JSONObject.NULL.equals(value)) {
            current.remove(keys[keys.length - 1]);
        } else {
            current.put(keys[keys.length - 1], value);
        }
    }

    private void mergeJson(JSONObject target, JSONObject source) throws Exception {
        Iterator<String> keys = source.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            target.put(k, source.get(k));
        }
    }
}
