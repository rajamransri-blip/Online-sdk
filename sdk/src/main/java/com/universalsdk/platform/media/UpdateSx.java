package com.universalsdk.platform.media;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;

public final class UpdateSx {
    public static final class Config { public String title = "Update available"; public String message = "A new version is ready."; public String url; public boolean mandatory; }
    private UpdateSx() {}
    public static void show(final Activity activity, final Config config) {
        if (activity == null || config == null || !isHttps(config.url)) return;
        Runnable open = () -> { try { activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(config.url))); } catch (Exception ignored) {} };
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(config.title).setMessage(config.message).setPositiveButton("Update", (d, w) -> open.run()).create();
        if (!config.mandatory) dialog.setNegativeButton("Later", null); else dialog.setCancelable(false);
        dialog.show();
    }
    private static boolean isHttps(String url) { return url != null && url.trim().toLowerCase().startsWith("https://"); }
}
