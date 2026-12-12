package com.universalsdk.platform.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.json.JSONObject;

public final class ThemesSx {
    public static final class Theme {
        public int background = Color.parseColor("#050A07"); public int surface = Color.parseColor("#0B1710");
        public int accent = Color.parseColor("#00FF66"); public int text = Color.WHITE; public int muted = Color.parseColor("#81A98D");
        public boolean monospace = true;
        public static Theme neonGreen() { return new Theme(); }
        public static Theme fromJson(JSONObject json) { Theme t = neonGreen(); if (json == null) return t; t.background = color(json, "background", t.background); t.surface = color(json, "surface", t.surface); t.accent = color(json, "accent", t.accent); t.text = color(json, "text", t.text); t.muted = color(json, "muted", t.muted); t.monospace = json.optBoolean("monospace", true); return t; }
        private static int color(JSONObject o, String key, int fallback) { try { return Color.parseColor(o.optString(key, "#" + Integer.toHexString(fallback).substring(2))); } catch (Exception e) { return fallback; } }
    }
    private ThemesSx() {}
    public static void apply(View root, Theme theme) { if (root == null || theme == null) return; root.setBackgroundColor(theme.background); applyChildren(root, theme); }
    private static void applyChildren(View view, Theme t) { if (view instanceof TextView) { TextView text = (TextView) view; text.setTextColor(t.text); if (t.monospace) text.setTypeface(Typeface.MONOSPACE); } if (view instanceof ViewGroup) { ViewGroup group = (ViewGroup) view; for (int i = 0; i < group.getChildCount(); i++) applyChildren(group.getChildAt(i), t); } }
}
