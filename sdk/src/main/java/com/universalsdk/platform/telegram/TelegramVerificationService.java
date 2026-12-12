package com.universalsdk.platform.telegram;

import com.universalsdk.core.NetworkHub;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Telegram long-poll verification helper. The bot token must be supplied at runtime and must never be committed.
 * The bot should be configured with a private verification chat or a server-side gateway in production.
 */
public final class TelegramVerificationService {
    public interface Callback { void onVerified(String requestId, String telegramUserId); void onCancelled(String requestId); void onError(String requestId, String error); }
    public static final class Request {
        public final String id; public final String deviceName; public final long createdAt;
        Request(String id, String deviceName) { this.id = id; this.deviceName = deviceName; this.createdAt = System.currentTimeMillis(); }
    }

    private final NetworkHub network;
    private final String botToken;
    private final String chatId;
    private final ExecutorService pool;
    private final AtomicBoolean polling = new AtomicBoolean(false);
    private volatile long offset = 0;

    public TelegramVerificationService(NetworkHub network, String botToken, String chatId, ExecutorService pool) {
        this.network = network; this.botToken = botToken == null ? "" : botToken.trim();
        this.chatId = chatId == null ? "" : chatId.trim(); this.pool = pool;
    }

    public boolean isConfigured() { return network != null && !botToken.isEmpty() && !chatId.isEmpty(); }

    public Request requestVerification(String deviceName, long timeoutMs, Callback callback) {
        final Request request = new Request(UUID.randomUUID().toString(), deviceName == null || deviceName.trim().isEmpty() ? "Unknown device" : deviceName.trim());
        if (!isConfigured()) { if (callback != null) callback.onError(request.id, "Telegram verification is not configured"); return request; }
        pool.execute(() -> {
            String text = "UniversalSDK verification\\nDevice: " + escape(request.deviceName) + "\\nRequest: " + request.id;
            String keyboard = "{\"inline_keyboard\":[[{\"text\":\"✅ Verify\",\"callback_data\":\"verify:" + request.id + "\"},{\"text\":\"✖ Cancel\",\"callback_data\":\"cancel:" + request.id + "\"}]]}";
            JSONObject body = new JSONObject();
            try { body.put("chat_id", chatId); body.put("text", text); body.put("reply_markup", new JSONObject(keyboard)); } catch (Exception ignored) {}
            String result = network.post(api("sendMessage"), body.toString());
            if (!isOk(result)) { if (callback != null) callback.onError(request.id, "Telegram request failed"); return; }
            long deadline = System.currentTimeMillis() + Math.max(1000L, timeoutMs);
            while (System.currentTimeMillis() < deadline) {
                JSONObject update = nextUpdate();
                if (update == null) continue;
                String data = update.optString("data", "");
                if (data.equals("verify:" + request.id)) { if (callback != null) callback.onVerified(request.id, update.optString("user_id", "")); return; }
                if (data.equals("cancel:" + request.id)) { if (callback != null) callback.onCancelled(request.id); return; }
            }
            if (callback != null) callback.onError(request.id, "Telegram verification timed out");
        });
        return request;
    }

    public void startPolling() { if (polling.compareAndSet(false, true)) pool.execute(() -> { while (polling.get()) { nextUpdate(); } }); }
    public void stopPolling() { polling.set(false); }

    private JSONObject nextUpdate() {
        try {
            String url = api("getUpdates") + "?timeout=20&allowed_updates=%5B%22callback_query%22%5D&offset=" + offset;
            String raw = network.get(url); JSONObject envelope = new JSONObject(raw); String body = envelope.optString("body", "{}");
            JSONObject response = new JSONObject(body); JSONArray updates = response.optJSONArray("result");
            if (updates == null || updates.length() == 0) return null;
            JSONObject update = updates.getJSONObject(0); offset = update.optLong("update_id", offset) + 1;
            JSONObject callback = update.optJSONObject("callback_query"); if (callback == null) return null;
            JSONObject message = callback.optJSONObject("message"); JSONObject from = callback.optJSONObject("from");
            JSONObject out = new JSONObject(); out.put("data", callback.optString("data", ""));
            out.put("user_id", from == null ? "" : from.optString("id", ""));
            if (message != null) out.put("chat_id", message.optString("chat", ""));
            answerCallback(callback.optString("id", "")); return out;
        } catch (Exception ignored) { try { Thread.sleep(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } return null; }
    }

    private void answerCallback(String id) { if (id == null || id.isEmpty()) return; network.post(api("answerCallbackQuery"), "{\"callback_query_id\":\"" + id.replace("\"", "") + "\"}"); }
    private String api(String method) { return "https://api.telegram.org/bot" + botToken + "/" + method; }
    private boolean isOk(String raw) { try { return new JSONObject(raw).optBoolean("ok", false); } catch (Exception e) { return false; } }
    private String escape(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
}
