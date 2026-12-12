package com.universalsdk.bridge;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import com.universalsdk.UniversalSDK;
import com.universalsdk.core.EventBus;
import org.json.JSONObject;
import java.lang.ref.WeakReference;

public class AndroidBridge {

    private final Context appContext;
    private final EventBus eventBus;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private WeakReference<Activity> currentActivity = new WeakReference<>(null);

    public AndroidBridge(Object contextObj, EventBus eventBus) {
        Context ctx = (Context) contextObj;
        this.appContext = ctx.getApplicationContext();
        this.eventBus = eventBus;

        if (ctx instanceof Activity) {
            this.currentActivity = new WeakReference<>((Activity) ctx);
        }

        if (this.appContext instanceof Application) {
            ((Application) this.appContext).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityCreated(Activity a, Bundle b) { currentActivity = new WeakReference<>(a); }
                @Override public void onActivityStarted(Activity a) { currentActivity = new WeakReference<>(a); }
                @Override public void onActivityResumed(Activity a) { currentActivity = new WeakReference<>(a); }
                @Override public void onActivityPaused(Activity a) {}
                @Override public void onActivityStopped(Activity a) {}
                @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
                @Override public void onActivityDestroyed(Activity a) {}
            });
        }
    }

    public void attachActivity(Object activityObj) {
        if (activityObj instanceof Activity) {
            this.currentActivity = new WeakReference<>((Activity) activityObj);
        }
    }

    public void toast(final String message) {
        mainHandler.post(() -> Toast.makeText(appContext, message != null ? message : "", Toast.LENGTH_SHORT).show());
    }

    public void alert(final String title, final String message, final String okText) {
        mainHandler.post(() -> {
            Activity act = getActiveActivity();
            if (act == null) {
                Toast.makeText(appContext, message != null ? message : "", Toast.LENGTH_LONG).show();
                return;
            }
            new AlertDialog.Builder(act)
                    .setTitle(title != null ? title : "")
                    .setMessage(message != null ? message : "")
                    .setPositiveButton(okText != null && !okText.isEmpty() ? okText : "OK", null)
                    .show();
        });
    }

    public void confirm(final String title, final String message, final String okText, final String cancelText, final String confirmEvent) {
        mainHandler.post(() -> {
            Activity act = getActiveActivity();
            if (act == null) return;
            new AlertDialog.Builder(act)
                    .setTitle(title != null ? title : "")
                    .setMessage(message != null ? message : "")
                    .setPositiveButton(okText != null ? okText : "OK", (d, w) -> {
                        if (confirmEvent != null && !confirmEvent.isEmpty()) {
                            eventBus.emit(confirmEvent, "{\"confirmed\":true}");
                        }
                    })
                    .setNegativeButton(cancelText != null ? cancelText : "Cancel", null)
                    .show();
        });
    }

    public void forceUpdate(final String title, final String message, final String downloadUrl) {
        mainHandler.post(() -> {
            Activity act = getActiveActivity();
            if (act == null) return;
            new AlertDialog.Builder(act)
                    .setTitle(title != null ? title : "Update Required")
                    .setMessage(message != null ? message : "Please update the app to continue.")
                    .setCancelable(false)
                    .setPositiveButton("Update Now", (d, w) -> openUrl(downloadUrl))
                    .show();
        });
    }

    public void openUrl(final String url) {
        if (url == null || url.trim().isEmpty()) return;
        mainHandler.post(() -> {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                appContext.startActivity(intent);
            } catch (Exception ignored) {}
        });
    }

    public void openWebApp(final String title, final String htmlOrUrl) {
        mainHandler.post(() -> {
            Activity act = getActiveActivity();
            if (act == null || htmlOrUrl == null) return;

            final Dialog dialog = new Dialog(act, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            WebView webView = new WebView(act);
            webView.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));

            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            webView.setWebViewClient(new WebViewClient());
            webView.setWebChromeClient(new WebChromeClient());
            webView.addJavascriptInterface(new WebAppJsBridge(dialog, webView), "UniversalSDK");

            if (htmlOrUrl.startsWith("http://") || htmlOrUrl.startsWith("https://")) {
                webView.loadUrl(htmlOrUrl);
            } else {
                webView.loadDataWithBaseURL("https://universalsdk.local/", htmlOrUrl, "text/html", "UTF-8", null);
            }

            dialog.setContentView(webView);
            dialog.show();
        });
    }

    public String getDeviceInfo() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("platform", "android");
            obj.put("brand", Build.BRAND);
            obj.put("model", Build.MODEL);
            obj.put("sdkInt", Build.VERSION.SDK_INT);
            obj.put("packageName", appContext.getPackageName());
        } catch (Exception ignored) {}
        return obj.toString();
    }

    private Activity getActiveActivity() {
        Activity act = currentActivity.get();
        if (act == null || act.isFinishing()) return null;
        return act;
    }

    private class WebAppJsBridge {
        private final Dialog dialog;
        private final WebView webView;

        WebAppJsBridge(Dialog dialog, WebView webView) {
            this.dialog = dialog;
            this.webView = webView;
        }

        @JavascriptInterface
        public void toast(String msg) {
            AndroidBridge.this.toast(msg);
        }

        @JavascriptInterface
        public void emit(String eventName, String jsonPayload) {
            eventBus.emit(eventName, jsonPayload);
        }

        @JavascriptInterface
        public void close() {
            mainHandler.post(() -> {
                if (dialog.isShowing()) dialog.dismiss();
            });
        }

        @JavascriptInterface
        public void call(String fnName, String paramsJson, final String jsCallbackName) {
            try {
                JSONObject params = (paramsJson != null && !paramsJson.isEmpty())
                        ? new JSONObject(paramsJson) : new JSONObject();
                UniversalSDK.call(fnName, params, new UniversalSDK.Callback() {
                    @Override
                    public void onSuccess(JSONObject result) {
                        deliver(jsCallbackName, result.toString());
                    }

                    @Override
                    public void onError(String error) {
                        deliver(jsCallbackName, "{\"error\":\"" + error.replace("\"", "\\\"") + "\"}");
                    }
                });
            } catch (Exception e) {
                deliver(jsCallbackName, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        }

        private void deliver(final String fn, final String json) {
            if (fn == null || fn.isEmpty()) return;
            mainHandler.post(() -> webView.evaluateJavascript(fn + "(" + json + ");", null));
        }
    }
}
