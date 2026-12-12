package com.universalsdk.platform.backend;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class BackendHub {
    private final Map<String, BackendAdapter> adapters = new ConcurrentHashMap<>();
    public BackendHub register(BackendAdapter adapter) {
        if (adapter != null && adapter.name() != null) adapters.put(adapter.name().toLowerCase(), adapter);
        return this;
    }
    public BackendAdapter get(String provider) { return provider == null ? null : adapters.get(provider.toLowerCase()); }
    public String get(String provider, String path) { return require(provider).get(path); }
    public String set(String provider, String path, String body) { return require(provider).set(path, body); }
    public String patch(String provider, String path, String body) { return require(provider).patch(path, body); }
    public String remove(String provider, String path) { return require(provider).remove(path); }
    private BackendAdapter require(String provider) {
        BackendAdapter adapter = get(provider);
        if (adapter == null) throw new IllegalArgumentException("Backend not registered: " + provider);
        return adapter;
    }
}
