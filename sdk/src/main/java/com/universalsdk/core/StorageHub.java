package com.universalsdk.core;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class StorageHub {

    private final Map<String, String> store = new ConcurrentHashMap<>();
    private File storageFile;

    public StorageHub(Object androidContext) {
        File dir = resolveDir(androidContext);
        if (dir != null) {
            if (!dir.exists()) dir.mkdirs();
            storageFile = new File(dir, "universalsdk_storage.json");
            loadFromDisk();
        }
    }

    private File resolveDir(Object context) {
        if (context != null) {
            try {
                Method getFilesDir = context.getClass().getMethod("getFilesDir");
                Object fileObj = getFilesDir.invoke(context);
                if (fileObj instanceof File) return (File) fileObj;
            } catch (Exception ignored) {}
        }
        try {
            String home = System.getProperty("java.io.tmpdir", ".");
            return new File(home, "universalsdk_data");
        } catch (Exception e) {
            return null;
        }
    }

    public void set(String key, String value) {
        if (key == null) return;
        if (value == null) {
            store.remove(key);
        } else {
            store.put(key, value);
        }
        saveToDisk();
    }

    public String get(String key, String fallback) {
        if (key == null) return fallback;
        String val = store.get(key);
        return val != null ? val : fallback;
    }

    public boolean has(String key) {
        return key != null && store.containsKey(key);
    }

    public void remove(String key) {
        if (key != null) {
            store.remove(key);
            saveToDisk();
        }
    }

    public void clear() {
        store.clear();
        saveToDisk();
    }

    public String getAllJson() {
        JSONObject obj = new JSONObject();
        for (Map.Entry<String, String> e : store.entrySet()) {
            try { obj.put(e.getKey(), e.getValue()); } catch (Exception ignored) {}
        }
        return obj.toString();
    }

    private synchronized void loadFromDisk() {
        if (storageFile == null || !storageFile.exists()) return;
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(storageFile), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            JSONObject obj = new JSONObject(sb.toString());
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                store.put(k, obj.optString(k, ""));
            }
        } catch (Exception ignored) {}
    }

    private synchronized void saveToDisk() {
        if (storageFile == null) return;
        try (FileOutputStream fos = new FileOutputStream(storageFile)) {
            fos.write(getAllJson().getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {}
    }
}
