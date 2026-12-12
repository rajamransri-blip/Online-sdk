package com.universalsdk.core;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

public class GoogleServicesParser {

    public static class Config {
        public String firebaseUrl = "";
        public String projectId = "";
        public String projectNumber = "";
        public String storageBucket = "";
        public String apiKey = "";
        public String mobileSdkAppId = "";
        public String packageName = "default_app";
        public String sdkNodeId = "default_app";

        public JSONObject toJson() {
            JSONObject obj = new JSONObject();
            try {
                obj.put("firebaseUrl", firebaseUrl);
                obj.put("projectId", projectId);
                obj.put("projectNumber", projectNumber);
                obj.put("storageBucket", storageBucket);
                obj.put("apiKey", apiKey);
                obj.put("mobileSdkAppId", mobileSdkAppId);
                obj.put("packageName", packageName);
                obj.put("sdkNodeId", sdkNodeId);
            } catch (Exception ignored) {}
            return obj;
        }
    }

    public static Config load(Object androidContext) {
        String raw = readFromClasspath();
        if ((raw == null || raw.trim().isEmpty()) && androidContext != null) {
            raw = readFromAndroidAssets(androidContext);
        }
        if (raw == null || raw.trim().isEmpty()) {
            return new Config();
        }
        return parse(raw);
    }

    private static String readFromClasspath() {
        try (InputStream is = GoogleServicesParser.class.getResourceAsStream("/google-services.json")) {
            if (is == null) return null;
            return readStream(is);
        } catch (Exception e) {
            return null;
        }
    }

    private static String readFromAndroidAssets(Object context) {
        try {
            Method getAssets = context.getClass().getMethod("getAssets");
            Object assetManager = getAssets.invoke(context);
            Method open = assetManager.getClass().getMethod("open", String.class);
            try (InputStream is = (InputStream) open.invoke(assetManager, "google-services.json")) {
                return readStream(is);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static String readStream(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    public static Config parse(String jsonStr) {
        Config cfg = new Config();
        try {
            JSONObject root = new JSONObject(jsonStr);
            JSONObject projectInfo = root.optJSONObject("project_info");
            if (projectInfo != null) {
                cfg.projectId = projectInfo.optString("project_id", "");
                cfg.projectNumber = projectInfo.optString("project_number", "");
                cfg.storageBucket = projectInfo.optString("storage_bucket", "");
                cfg.firebaseUrl = projectInfo.optString("firebase_url", "");
                if (cfg.firebaseUrl.isEmpty() && !cfg.projectId.isEmpty()) {
                    cfg.firebaseUrl = "https://" + cfg.projectId + "-default-rtdb.firebaseio.com";
                }
            }

            JSONArray clients = root.optJSONArray("client");
            if (clients != null && clients.length() > 0) {
                JSONObject firstClient = clients.optJSONObject(0);
                if (firstClient != null) {
                    JSONObject clientInfo = firstClient.optJSONObject("client_info");
                    if (clientInfo != null) {
                        cfg.mobileSdkAppId = clientInfo.optString("mobilesdk_app_id", "");
                        JSONObject androidInfo = clientInfo.optJSONObject("android_client_info");
                        if (androidInfo != null) {
                            String pkg = androidInfo.optString("package_name", "default_app");
                            cfg.packageName = pkg;
                            cfg.sdkNodeId = sanitizeFirebaseKey(pkg);
                        }
                    }
                    JSONArray apiKeys = firstClient.optJSONArray("api_key");
                    if (apiKeys != null && apiKeys.length() > 0) {
                        JSONObject keyObj = apiKeys.optJSONObject(0);
                        if (keyObj != null) {
                            cfg.apiKey = keyObj.optString("current_key", "");
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        return cfg;
    }

    public static String sanitizeFirebaseKey(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "default_app";
        return raw.replaceAll("[.#$\\[\\]/]", "_");
    }
}
