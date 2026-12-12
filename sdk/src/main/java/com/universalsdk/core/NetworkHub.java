package com.universalsdk.core;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

public class NetworkHub {

    public String get(String url) {
        return request("GET", url, null, null);
    }

    public String post(String url, String bodyJson) {
        return request("POST", url, "{\"Content-Type\":\"application/json\"}", bodyJson);
    }

    public String request(String method, String urlStr, String headersJson, String body) {
        JSONObject result = new JSONObject();
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            String upperMethod = method != null ? method.toUpperCase() : "GET";

            if ("PATCH".equals(upperMethod)) {
                conn.setRequestMethod("POST");
                conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
            } else {
                conn.setRequestMethod(upperMethod);
            }

            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);

            if (headersJson != null && !headersJson.trim().isEmpty()) {
                JSONObject headers = new JSONObject(headersJson);
                Iterator<String> keys = headers.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    conn.setRequestProperty(k, headers.optString(k, ""));
                }
            }

            if (body != null && ("POST".equals(upperMethod) || "PUT".equals(upperMethod) || "PATCH".equals(upperMethod))) {
                conn.setDoOutput(true);
                if (conn.getRequestProperty("Content-Type") == null) {
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                }
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.getBytes(StandardCharsets.UTF_8));
                }
            }

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
            String responseBody = readStream(is);

            result.put("status", code);
            result.put("ok", code >= 200 && code < 300);
            result.put("body", responseBody);
        } catch (Exception e) {
            try {
                result.put("status", 0);
                result.put("ok", false);
                result.put("error", e.getMessage() != null ? e.getMessage() : e.toString());
                result.put("body", "");
            } catch (Exception ignored) {}
        } finally {
            if (conn != null) conn.disconnect();
        }
        return result.toString();
    }

    private String readStream(InputStream is) {
        if (is == null) return "";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
