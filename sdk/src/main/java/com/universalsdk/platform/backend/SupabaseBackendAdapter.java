package com.universalsdk.platform.backend;

import com.universalsdk.core.NetworkHub;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Supabase REST adapter. Use an anon key or short-lived user token, never a service-role key in an APK. */
public final class SupabaseBackendAdapter implements BackendAdapter {
    private final NetworkHub network;
    private final String baseUrl;
    private final String apiKey;

    public SupabaseBackendAdapter(NetworkHub network, String projectUrl, String apiKey) {
        this.network = network;
        String clean = projectUrl == null ? "" : projectUrl.trim();
        while (clean.endsWith("/")) clean = clean.substring(0, clean.length() - 1);
        this.baseUrl = clean + "/rest/v1";
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    @Override public String name() { return "supabase"; }
    @Override public String get(String path) { return request("GET", path, null); }
    @Override public String set(String path, String body) { return request("POST", path, body); }
    @Override public String patch(String path, String body) { return request("PATCH", path, body); }
    @Override public String remove(String path) { return request("DELETE", path, null); }

    private String request(String method, String path, String body) {
        if (network == null || baseUrl.equals("/rest/v1")) return BackendAdapter.error(name(), "Supabase URL is not configured");
        String cleanPath = path == null ? "" : path.trim().replaceFirst("^/+", "");
        if (cleanPath.isEmpty()) return BackendAdapter.error(name(), "Supabase table/path is required");
        String headers = "{\"apikey\":\"" + escape(apiKey) + "\",\"Authorization\":\"Bearer " + escape(apiKey) + "\",\"Content-Type\":\"application/json\",\"Prefer\":\"return=representation\"}";
        return network.request(method, baseUrl + "/" + cleanPath, headers, body);
    }

    private String escape(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
}
