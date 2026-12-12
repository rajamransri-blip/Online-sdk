package com.universalsdk.platform.permissions;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

/** Central permission helper. Normal permissions are reported; runtime prompts remain host-controlled. */
public final class PermissionManager {
    public static final int REQUEST_NOTIFICATIONS = 8201;
    private PermissionManager() {}

    public static boolean hasInternet(Context context) { return context != null; }
    public static boolean hasNotifications(Context context) {
        return Build.VERSION.SDK_INT < 33 || (context != null && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED);
    }
    public static boolean canUseVideo(Context context) { return hasInternet(context); }
    public static void requestNotifications(Activity activity) {
        if (activity != null && Build.VERSION.SDK_INT >= 33 && !hasNotifications(activity)) {
            activity.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
        }
    }
    public static String[] requiredManifestPermissions() {
        return Build.VERSION.SDK_INT >= 33
                ? new String[]{Manifest.permission.INTERNET, Manifest.permission.ACCESS_NETWORK_STATE, Manifest.permission.POST_NOTIFICATIONS}
                : new String[]{Manifest.permission.INTERNET, Manifest.permission.ACCESS_NETWORK_STATE};
    }
}
