package com.universalsdk.platform.backend;

import com.universalsdk.core.FirebaseSync;

/** Reuses FirebaseSync CRUD and keeps Firebase-specific behavior behind the adapter contract. */
public final class FirebaseBackendAdapter implements BackendAdapter {
    private final FirebaseSync firebase;
    public FirebaseBackendAdapter(FirebaseSync firebase) { this.firebase = firebase; }
    @Override public String name() { return "firebase"; }
    @Override public String get(String path) { return firebase == null ? BackendAdapter.error(name(), "Firebase is not configured") : firebase.get(path); }
    @Override public String set(String path, String body) { return firebase == null ? BackendAdapter.error(name(), "Firebase is not configured") : firebase.set(path, body); }
    @Override public String patch(String path, String body) { return firebase == null ? BackendAdapter.error(name(), "Firebase is not configured") : firebase.patch(path, body); }
    @Override public String remove(String path) { return firebase == null ? BackendAdapter.error(name(), "Firebase is not configured") : firebase.remove(path); }
}
