package com.universalsdk.core;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class EventBus {

    public interface Listener {
        void onEvent(String eventName, String dataJson);
    }

    private final Map<String, List<Listener>> map = new ConcurrentHashMap<>();

    public void on(String eventName, Listener listener) {
        if (eventName == null || listener == null) return;
        List<Listener> list = map.get(eventName);
        if (list == null) {
            list = new CopyOnWriteArrayList<>();
            List<Listener> existing = map.putIfAbsent(eventName, list);
            if (existing != null) list = existing;
        }
        list.add(listener);
    }

    public void off(String eventName, Listener listener) {
        List<Listener> list = map.get(eventName);
        if (list != null) list.remove(listener);
    }

    public void emit(String eventName, String dataJson) {
        if (eventName == null) return;
        String payload = dataJson != null ? dataJson : "{}";
        dispatch(map.get(eventName), eventName, payload);
        dispatch(map.get("*"), eventName, payload);
    }

    private void dispatch(List<Listener> listeners, String eventName, String payload) {
        if (listeners == null) return;
        for (Listener l : listeners) {
            try {
                l.onEvent(eventName, payload);
            } catch (Exception ignored) {}
        }
    }
}
