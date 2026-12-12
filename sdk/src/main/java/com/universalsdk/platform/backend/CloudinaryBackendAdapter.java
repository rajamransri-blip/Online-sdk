package com.universalsdk.platform.backend;

import com.universalsdk.core.NetworkHub;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Cloudinary adapter for delivery URLs and upload endpoint metadata. Upload signing belongs on a server. */
public final class CloudinaryBackendAdapter implements BackendAdapter {
    private final NetworkHub network;
    private final String cloudName;
    private final String uploadPreset;

    public CloudinaryBackendAdapter(NetworkHub network, String cloudName, String uploadPreset) {
        this.network = network;
        this.cloudName = cloudName == null ? "" : cloudName.trim();
        this.uploadPreset = uploadPreset == null ? "" : uploadPreset.trim();
    }

    @Override public String name() { return "cloudinary"; }
    @Override public String get(String path) { return deliveryUrl(path); }
    @Override public String set(String path, String body) { return uploadMetadata(path, body); }
    @Override public String patch(String path, String body) { return uploadMetadata(path, body); }
    @Override public String remove(String path) { return BackendAdapter.error(name(), "Cloudinary deletion requires a server-side destroy signature"); }

    /** Uploads image/video bytes with an unsigned preset. For signed uploads use a server-side broker. */
    public String uploadBytes(byte[] bytes, String fileName) {
        if (bytes == null || bytes.length == 0 || cloudName.isEmpty() || uploadPreset.isEmpty()) return BackendAdapter.error(name(), "Cloudinary bytes, cloud name, and upload preset are required");
        HttpURLConnection connection = null;
        String boundary = "----UniversalSDK" + System.currentTimeMillis();
        try {
            connection = (HttpURLConnection) new URL("https://api.cloudinary.com/v1_1/" + cloudName + "/auto/upload").openConnection();
            connection.setRequestMethod("POST"); connection.setDoOutput(true); connection.setConnectTimeout(15000); connection.setReadTimeout(30000);
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            writeField(body, boundary, "upload_preset", uploadPreset);
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + safeFileName(fileName) + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(bytes); body.write("\r\n".getBytes(StandardCharsets.UTF_8)); body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            try (OutputStream output = connection.getOutputStream()) { output.write(body.toByteArray()); }
            int code = connection.getResponseCode();
            return "{\"provider\":\"cloudinary\",\"ok\":" + (code >= 200 && code < 300) + ",\"status\":" + code + "}";
        } catch (Exception e) { return BackendAdapter.error(name(), e.getMessage()); }
        finally { if (connection != null) connection.disconnect(); }
    }

    private void writeField(ByteArrayOutputStream out, String boundary, String name, String value) throws Exception {
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }
    private String safeFileName(String value) { return value == null || value.trim().isEmpty() ? "asset.bin" : value.replaceAll("[^a-zA-Z0-9._-]", "_"); }

    public String deliveryUrl(String publicId) {
        if (cloudName.isEmpty() || publicId == null || publicId.trim().isEmpty()) return BackendAdapter.error(name(), "Cloudinary cloud name/public id is missing");
        String clean = publicId.trim().replaceFirst("^/+", "");
        return "{\"provider\":\"cloudinary\",\"ok\":true,\"url\":\"https://res.cloudinary.com/" + cloudName + "/image/upload/" + clean + "\"}";
    }

    private String uploadMetadata(String path, String body) {
        if (network == null || cloudName.isEmpty() || uploadPreset.isEmpty()) return BackendAdapter.error(name(), "Cloudinary cloud name and unsigned upload preset are required");
        String payload = body == null ? "{}" : body;
        String headers = "{\"Content-Type\":\"application/json\",\"X-UniversalSDK-Upload-Preset\":\"" + uploadPreset.replace("\"", "") + "\"}";
        return network.request("POST", "https://api.cloudinary.com/v1_1/" + cloudName + "/auto/upload", headers, payload);
    }
}
