package com.universalsdk;

import com.universalsdk.core.EventBus;
import com.universalsdk.core.FirebaseSync;
import com.universalsdk.core.GoogleServicesParser;
import com.universalsdk.core.NetworkHub;
import com.universalsdk.core.StorageHub;
import com.universalsdk.engine.JsEngine;
import com.universalsdk.platform.PlatformConfig;
import com.universalsdk.platform.backend.BackendHub;
import com.universalsdk.platform.backend.FirebaseBackendAdapter;
import com.universalsdk.platform.backend.SupabaseBackendAdapter;
import com.universalsdk.platform.backend.CloudinaryBackendAdapter;
import com.universalsdk.platform.telegram.TelegramVerificationService;
import com.universalsdk.platform.diagnostics.CrashLog;
import org.json.JSONObject;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UniversalSDK {

    public interface Callback {
        void onSuccess(JSONObject result);
        void onError(String error);
    }

    public interface ConfigListener {
        void onUpdated(JSONObject latestConfig);
    }

    public interface HostHook {
        String onInvoke(String payloadJson) throws Exception;
    }

    private static volatile boolean initialized = false;
    private static GoogleServicesParser.Config googleConfig = new GoogleServicesParser.Config();
    private static StorageHub storageHub;
    private static NetworkHub networkHub;
    private static EventBus eventBus;
    private static FirebaseSync firebaseSync;
    private static Object uiBridge;
    private static BackendHub backendHub;
    private static TelegramVerificationService telegramVerification;
    private static volatile boolean allowRemoteJs = false;

    private static final ExecutorService pool = Executors.newCachedThreadPool();
    private static final List<ConfigListener> configListeners = new CopyOnWriteArrayList<>();
    private static final Map<String, HostHook> hostHooks = new ConcurrentHashMap<>();
    private static final Map<String, Object> jsBridges = new ConcurrentHashMap<>();
    private static final Set<String> executedAutoActions = ConcurrentHashMap.newKeySet();

    /**
     * Zero-Config Init: Automatically reads google-services.json embedded inside the SDK!
     */
    public static synchronized void init(Object androidContext) {
        GoogleServicesParser.Config cfg = GoogleServicesParser.load(androidContext);
        init(androidContext, cfg.firebaseUrl, cfg.sdkNodeId, null);
    }

    /**
     * Auto Firebase URL from google-services.json + Custom App/Node ID
     */
    public static synchronized void init(Object androidContext, String customNodeId) {
        GoogleServicesParser.Config cfg = GoogleServicesParser.load(androidContext);
        init(androidContext, cfg.firebaseUrl, customNodeId, null);
    }

    /**
     * Full Manual Override Init (works on Android AND Pure Java)
     */
    public static synchronized void init(Object androidContext, String firebaseDbUrl, String nodeId, String authToken) {
        if (initialized) return;

        if (androidContext instanceof android.content.Context) {
            CrashLog.install((android.content.Context) androidContext);
            CrashLog.breadcrumb("UniversalSDK init started");
        }

        googleConfig = GoogleServicesParser.load(androidContext);
        String finalDbUrl = (firebaseDbUrl != null && !firebaseDbUrl.trim().isEmpty())
                ? firebaseDbUrl : googleConfig.firebaseUrl;
        String finalNodeId = (nodeId != null && !nodeId.trim().isEmpty())
                ? GoogleServicesParser.sanitizeFirebaseKey(nodeId) : googleConfig.sdkNodeId;

        storageHub = new StorageHub(androidContext);
        networkHub = new NetworkHub();
        eventBus = new EventBus();
        firebaseSync = new FirebaseSync(finalDbUrl, finalNodeId, authToken, storageHub, networkHub);
        backendHub = new BackendHub().register(new FirebaseBackendAdapter(firebaseSync));

        // Connect Android UI Bridge safely via reflection (pure Java apps won't crash)
        if (androidContext != null) {
            try {
                Class<?> cls = Class.forName("com.universalsdk.bridge.AndroidBridge");
                uiBridge = cls.getDeclaredConstructor(Object.class, EventBus.class)
                        .newInstance(androidContext, eventBus);
            } catch (Exception ignored) {
                uiBridge = new NoOpUiBridge();
            }
        } else {
            uiBridge = new NoOpUiBridge();
        }

        // Wire ALL 6 core points into the embedded JS Engine
        jsBridges.put("net", networkHub);
        jsBridges.put("storage", storageHub);
        jsBridges.put("events", eventBus);
        jsBridges.put("fb", firebaseSync);
        jsBridges.put("ui", uiBridge);
        jsBridges.put("host", new HostInvoker());
        jsBridges.put("sdk", new SdkHelper());

        initialized = true;
        CrashLog.breadcrumb("UniversalSDK initialized; Firebase sync starting");

        // Start Realtime SSE Sync with Firebase DB
        firebaseSync.start(pool, latestConfig -> {
            for (ConfigListener l : configListeners) {
                try { l.onUpdated(latestConfig); } catch (Exception ignored) {}
            }
            eventBus.emit("sdk_config_updated", latestConfig.toString());
            processAutoActions(latestConfig);
        });
    }

    public static void attachActivity(Object activity) {
        if (uiBridge == null || activity == null) return;
        try {
            Method m = uiBridge.getClass().getMethod("attachActivity", Object.class);
            m.invoke(uiBridge, activity);
        } catch (Exception ignored) {}
    }

    public static void registerHook(String hookName, HostHook hook) {
        if (hookName != null && hook != null) hostHooks.put(hookName, hook);
    }

    public static void addConfigListener(ConfigListener listener) {
        if (listener != null) configListeners.add(listener);
    }

    public static void on(String eventName, EventBus.Listener listener) {
        if (eventBus != null) eventBus.on(eventName, listener);
    }

    public static void emit(String eventName, String dataJson) {
        if (eventBus != null) eventBus.emit(eventName, dataJson);
    }

    public static boolean isFeatureEnabled(String flagName) {
        JSONObject cfg = getRawConfig();
        JSONObject features = cfg.optJSONObject("features");
        return features != null && features.optBoolean(flagName, false);
    }

    public static String getConfig(String key, String fallback) {
        JSONObject cfg = getRawConfig();
        JSONObject settings = cfg.optJSONObject("config");
        return settings != null ? settings.optString(key, fallback) : fallback;
    }

    public static JSONObject getRawConfig() {
        return firebaseSync != null ? firebaseSync.getLiveConfig() : new JSONObject();
    }

    public static JSONObject getGoogleServicesInfo() {
        return googleConfig.toJson();
    }

    public static StorageHub storage() { return storageHub; }
    public static NetworkHub network() { return networkHub; }
    public static FirebaseSync firebase() { return firebaseSync; }
    public static boolean isInitialized() { return initialized; }
    public static String getCrashLog() { return CrashLog.read(); }
    public static void clearCrashLog() { CrashLog.clear(); }
    public static BackendHub backends() { return backendHub; }
    public static TelegramVerificationService telegram() { return telegramVerification; }

    /** Configure optional services after init. Secrets are runtime values and are never persisted by the SDK. */
    public static synchronized void configurePlatform(PlatformConfig config) {
        if (config == null || networkHub == null) return;
        allowRemoteJs = config.allowRemoteJs;
        if (config.supabaseUrl != null && !config.supabaseUrl.trim().isEmpty()) {
            backendHub.register(new SupabaseBackendAdapter(networkHub, config.supabaseUrl, config.supabaseKey));
        }
        if (config.cloudinaryCloudName != null && !config.cloudinaryCloudName.trim().isEmpty()) {
            backendHub.register(new CloudinaryBackendAdapter(networkHub, config.cloudinaryCloudName, config.cloudinaryUploadPreset));
        }
        if (config.telegramBotToken != null && !config.telegramBotToken.trim().isEmpty()) {
            telegramVerification = new TelegramVerificationService(networkHub, config.telegramBotToken, config.telegramChatId, pool);
        }
    }

    /**
     * Universal Remote Function Caller:
     * Supports types: "js" (local Rhino JS), "remote" (HTTP POST), "static" (JSON), "ui" (native UI action)
     */
    public static void call(String fnName, JSONObject params, Callback callback) {
        if (!initialized) {
            if (callback != null) callback.onError("UniversalSDK not initialized. Call UniversalSDK.init() first.");
            return;
        }

        pool.execute(() -> {
            try {
                JSONObject functions = getRawConfig().optJSONObject("functions");
                if (functions == null || !functions.has(fnName)) {
                    if (callback != null) callback.onError("Function not found: " + fnName);
                    return;
                }

                JSONObject def = functions.getJSONObject(fnName);
                if (!def.optBoolean("enabled", true)) {
                    if (callback != null) callback.onError("Function disabled remotely: " + fnName);
                    return;
                }

                String type = def.optString("type", "static");
                String paramsStr = params != null ? params.toString() : "{}";

                if ("js".equalsIgnoreCase(type)) {
                    if (!allowRemoteJs) {
                        if (callback != null) callback.onError("Remote JS is disabled by security policy");
                        return;
                    }
                    String code = def.optString("code", "");
                    String out = JsEngine.execute(code, paramsStr, jsBridges);
                    if (callback != null) callback.onSuccess(new JSONObject(out));
                } else if ("remote".equalsIgnoreCase(type)) {
                    String url = def.optString("url", "");
                    String resp = networkHub.post(url, paramsStr);
                    if (callback != null) callback.onSuccess(new JSONObject(resp));
                } else if ("static".equalsIgnoreCase(type)) {
                    JSONObject res = def.optJSONObject("response");
                    if (callback != null) callback.onSuccess(res != null ? res : new JSONObject());
                } else if ("ui".equalsIgnoreCase(type)) {
                    executeUiAction(def);
                    if (callback != null) callback.onSuccess(new JSONObject().put("status", "ui_triggered"));
                } else {
                    if (callback != null) callback.onError("Unsupported function type: " + type);
                }
            } catch (Exception e) {
                if (callback != null) callback.onError("Execution error: " + e.getMessage());
            }
        });
    }

    private static void processAutoActions(JSONObject config) {
        JSONObject auto = config.optJSONObject("auto_actions");
        if (auto == null) return;

        // 1. Remote Force Update Check
        JSONObject fu = auto.optJSONObject("force_update");
        if (fu != null && fu.optBoolean("enabled", false)) {
            String id = "fu_" + fu.optString("id", "v1");
            if (executedAutoActions.add(id)) {
                invokeUi("forceUpdate",
                        new Class<?>[]{String.class, String.class, String.class},
                        new Object[]{fu.optString("title", "Update Required"),
                                fu.optString("message", "New version available."),
                                fu.optString("url", "")});
            }
        }

        // 2. Startup Remote JS Script
        JSONObject startupJs = auto.optJSONObject("startup_js");
        if (startupJs != null && startupJs.optBoolean("enabled", false)) {
            String id = "js_" + startupJs.optString("id", "1");
            if (executedAutoActions.add(id)) {
                final String code = startupJs.optString("code", "");
                if (!code.isEmpty()) {
                    pool.execute(() -> {
                        try { JsEngine.execute(code, "{}", jsBridges); } catch (Exception ignored) {}
                    });
                }
            }
        }
    }

    private static void executeUiAction(JSONObject def) {
        String action = def.optString("action", "toast");
        if ("toast".equalsIgnoreCase(action)) {
            invokeUi("toast", new Class<?>[]{String.class}, new Object[]{def.optString("message", "")});
        } else if ("alert".equalsIgnoreCase(action)) {
            invokeUi("alert", new Class<?>[]{String.class, String.class, String.class},
                    new Object[]{def.optString("title", ""), def.optString("message", ""), def.optString("okText", "OK")});
        } else if ("webapp".equalsIgnoreCase(action)) {
            invokeUi("openWebApp", new Class<?>[]{String.class, String.class},
                    new Object[]{def.optString("title", ""), def.optString("content", "")});
        } else if ("url".equalsIgnoreCase(action)) {
            invokeUi("openUrl", new Class<?>[]{String.class}, new Object[]{def.optString("url", "")});
        }
    }

    private static void invokeUi(String method, Class<?>[] types, Object[] args) {
        if (uiBridge == null) return;
        try {
            Method m = uiBridge.getClass().getMethod(method, types);
            m.invoke(uiBridge, args);
        } catch (Exception ignored) {}
    }

    public static class HostInvoker {
        public String invoke(String hookName, String jsonPayload) {
            HostHook hook = hostHooks.get(hookName);
            if (hook == null) return "{\"error\":\"Hook not registered: " + hookName + "\"}";
            try {
                return hook.onInvoke(jsonPayload != null ? jsonPayload : "{}");
            } catch (Exception e) {
                return "{\"error\":\"" + e.getMessage() + "\"}";
            }
        }
    }

    public static class SdkHelper {
        public String getConfig(String key, String fallback) {
            return UniversalSDK.getConfig(key, fallback);
        }

        public boolean isFeatureEnabled(String flag) {
            return UniversalSDK.isFeatureEnabled(flag);
        }

        public String getGoogleInfo() {
            return UniversalSDK.getGoogleServicesInfo().toString();
        }
    }

    public static class NoOpUiBridge {
        public void attachActivity(Object a) {}
        public void toast(String msg) { System.out.println("[UniversalSDK Toast] " + msg); }
        public void alert(String t, String m, String ok) { System.out.println("[UniversalSDK Alert] " + t + ": " + m); }
        public void confirm(String t, String m, String ok, String c, String ev) {}
        public void forceUpdate(String t, String m, String u) {}
        public void openUrl(String u) {}
        public void openWebApp(String t, String content) {}
        public String getDeviceInfo() { return "{\"platform\":\"jvm\"}"; }
    }
}
