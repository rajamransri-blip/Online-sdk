package com.universalsdk.platform.media;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.MediaController;
import android.widget.VideoView;
import com.universalsdk.platform.telegram.TelegramVerificationService;

/** Video feature module. The caller supplies a trusted HTTPS URL from Firebase/Supabase/Cloudinary. */
public final class VideoSx {
    public static final class Config {
        public String url; public boolean requireVerification = true; public String deviceName = "Android device"; public long verificationTimeoutMs = 120000;
    }
    private VideoSx() {}
    public static void show(final Activity activity, final Config config, TelegramVerificationService verification, final Runnable onDenied) {
        if (activity == null || config == null || config.url == null || config.url.trim().isEmpty()) { if (onDenied != null) onDenied.run(); return; }
        Runnable open = () -> activity.runOnUiThread(() -> {
            VideoView video = new VideoView(activity); video.setBackgroundColor(Color.BLACK); video.setVideoURI(Uri.parse(config.url));
            MediaController controls = new MediaController(activity); controls.setAnchorView(video); video.setMediaController(controls);
            FrameLayout root = new FrameLayout(activity); FrameLayout.LayoutParams layout = new FrameLayout.LayoutParams(-1, -1); layout.gravity = Gravity.CENTER; root.addView(video, layout);
            activity.setContentView(root); video.setOnPreparedListener(mp -> video.start());
        });
        if (!config.requireVerification) { open.run(); return; }
        if (verification == null) { if (onDenied != null) onDenied.run(); return; }
        verification.requestVerification(config.deviceName, config.verificationTimeoutMs, new TelegramVerificationService.Callback() {
            @Override public void onVerified(String requestId, String telegramUserId) { open.run(); }
            @Override public void onCancelled(String requestId) { if (onDenied != null) onDenied.run(); }
            @Override public void onError(String requestId, String error) { if (onDenied != null) onDenied.run(); }
        });
    }
}
