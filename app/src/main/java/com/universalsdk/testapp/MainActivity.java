package com.universalsdk.testapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.universalsdk.UniversalSDK;
import com.universalsdk.platform.PlatformConfig;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String ADMIN_PIN = "0808";

    private TextView statusBadge;
    private TextView sdkMetaText;
    private LinearLayout flagsContainer;
    private LinearLayout configContainer;
    private LinearLayout functionsContainer;
    private EditText paramsInput;
    private TextView consoleText;
    private final StringBuilder consoleLogs = new StringBuilder();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buildShellUi();

        // 1. Initialize UniversalSDK directly from embedded google-services.json
        UniversalSDK.init(this);
        UniversalSDK.configurePlatform(new PlatformConfig.Builder()
                .allowRemoteJs(true)
                .build());
        UniversalSDK.attachActivity(this);

        // 2. Register sample Host Hooks so remote Firebase JS scripts can call into host app
        UniversalSDK.registerHook("host_device_info", payload -> {
            JSONObject res = new JSONObject();
            res.put("hostApp", getPackageName());
            res.put("device", Build.MANUFACTURER + " " + Build.MODEL);
            res.put("android", Build.VERSION.RELEASE);
            res.put("receivedPayload", payload);
            return res.toString();
        });

        UniversalSDK.registerHook("host_log", payload -> {
            log("HOST HOOK: " + payload);
            return "{\"logged\":true}";
        });

        // 3. Listen to live Firebase updates from SDK
        UniversalSDK.addConfigListener(latestConfig -> runOnUiThread(() -> renderSdkState(latestConfig)));

        // 4. Listen to all SDK EventBus events
        UniversalSDK.on("*", (eventName, dataJson) -> {
            if (!"sdk_config_updated".equals(eventName)) {
                log("EVENT [" + eventName + "]: " + dataJson);
            }
        });

        JSONObject gs = UniversalSDK.getGoogleServicesInfo();
        sdkMetaText.setText("Node: /sdk/" + gs.optString("sdkNodeId", "default_app")
                + "\nDB: " + gs.optString("firebaseUrl", "Not configured"));

        log("UniversalSDK initialized. Waiting for live Firebase sync...");
        renderSdkState(UniversalSDK.getRawConfig());
    }

    @Override
    protected void onResume() {
        super.onResume();
        UniversalSDK.attachActivity(this);
        renderSdkState(UniversalSDK.getRawConfig());
    }

    private void buildShellUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UiKit.BG);

        // Top Bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(UiKit.dp(this, 16), UiKit.dp(this, 18), UiKit.dp(this, 16), UiKit.dp(this, 12));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        titleCol.addView(UiKit.text(this, "UniversalSDK Shell", 20, UiKit.TEXT, true));
        statusBadge = UiKit.text(this, "Connecting to Firebase...", 12, UiKit.ORANGE, false);
        titleCol.addView(statusBadge);
        header.addView(titleCol);

        Button adminBtn = UiKit.button(this, "Admin / Upgrade", UiKit.ACCENT);
        adminBtn.setOnClickListener(v -> showAdminPinDialog());
        header.addView(adminBtn);

        root.addView(header);

        // Scrollable Body
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int p = UiKit.dp(this, 14);
        body.setPadding(p, UiKit.dp(this, 4), p, p);

        // Card 1: SDK Connection Info
        LinearLayout infoCard = UiKit.card(this);
        infoCard.addView(UiKit.text(this, "SDK BRAIN CONNECTION", 11, UiKit.MUTED, true));
        infoCard.addView(UiKit.spacer(this, 6));
        sdkMetaText = UiKit.text(this, "Loading google-services.json...", 12, UiKit.TEXT, false);
        sdkMetaText.setTypeface(Typeface.MONOSPACE);
        infoCard.addView(sdkMetaText);
        body.addView(infoCard);

        // Card 2: Live Dynamic Functions from Firebase
        LinearLayout fnCard = UiKit.card(this);
        fnCard.addView(UiKit.text(this, "LIVE SDK FUNCTIONS (AUTO-LOADED)", 11, UiKit.MUTED, true));
        fnCard.addView(UiKit.spacer(this, 8));
        paramsInput = UiKit.input(this, "Optional JSON params e.g. {\"price\":500}", false);
        paramsInput.setText("{\"price\":500,\"user\":\"Nisarul\"}");
        fnCard.addView(paramsInput);
        functionsContainer = new LinearLayout(this);
        functionsContainer.setOrientation(LinearLayout.VERTICAL);
        fnCard.addView(functionsContainer);
        body.addView(fnCard);

        // Card 3: Live Feature Flags
        LinearLayout flagsCard = UiKit.card(this);
        flagsCard.addView(UiKit.text(this, "LIVE FEATURE FLAGS", 11, UiKit.MUTED, true));
        flagsCard.addView(UiKit.spacer(this, 8));
        flagsContainer = new LinearLayout(this);
        flagsContainer.setOrientation(LinearLayout.VERTICAL);
        flagsCard.addView(flagsContainer);
        body.addView(flagsCard);

        // Card 4: Live Config Values
        LinearLayout cfgCard = UiKit.card(this);
        cfgCard.addView(UiKit.text(this, "LIVE CONFIG VALUES", 11, UiKit.MUTED, true));
        cfgCard.addView(UiKit.spacer(this, 8));
        configContainer = new LinearLayout(this);
        configContainer.setOrientation(LinearLayout.VERTICAL);
        cfgCard.addView(configContainer);
        body.addView(cfgCard);

        // Card 5: Live Console Output
        LinearLayout logCard = UiKit.card(this);
        LinearLayout logHeader = new LinearLayout(this);
        logHeader.setOrientation(LinearLayout.HORIZONTAL);
        logHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView logTitle = UiKit.text(this, "LIVE SDK CONSOLE", 11, UiKit.MUTED, true);
        logTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        logHeader.addView(logTitle);
        TextView clearBtn = UiKit.pill(this, "Clear", UiKit.CARD_ALT, UiKit.MUTED);
        clearBtn.setOnClickListener(v -> {
            consoleLogs.setLength(0);
            consoleText.setText("Console cleared.");
        });
        logHeader.addView(clearBtn);
        logCard.addView(logHeader);
        logCard.addView(UiKit.spacer(this, 8));
        consoleText = UiKit.text(this, "", 11, UiKit.GREEN, false);
        consoleText.setTypeface(Typeface.MONOSPACE);
        logCard.addView(consoleText);
        body.addView(logCard);

        scroll.addView(body);
        root.addView(scroll);
        setContentView(root);
    }

    private void renderSdkState(JSONObject cfg) {
        if (cfg == null || cfg.length() == 0) {
            statusBadge.setText("Connected (DB Empty - Open Admin 0808 to Push)");
            statusBadge.setTextColor(UiKit.ORANGE);
        } else {
            String ver = UniversalSDK.getConfig("sdk_live_version", "1.0");
            statusBadge.setText("Live Synced  |  Online SDK v" + ver);
            statusBadge.setTextColor(UiKit.GREEN);
        }

        // Render Functions
        functionsContainer.removeAllViews();
        JSONObject fns = cfg != null ? cfg.optJSONObject("functions") : null;
        if (fns == null || fns.length() == 0) {
            functionsContainer.addView(UiKit.text(this,
                    "Abhi koi function nahi hai. Upar 'Admin / Upgrade' (PIN: 0808) khol kar One-Tap Seed ya naya JS/UI function add karein.",
                    12, UiKit.MUTED, false));
        } else {
            Iterator<String> keys = fns.keys();
            while (keys.hasNext()) {
                final String fnName = keys.next();
                JSONObject def = fns.optJSONObject(fnName);
                if (def == null) continue;
                boolean enabled = def.optBoolean("enabled", true);
                String type = def.optString("type", "static").toUpperCase();

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(UiKit.rounded(this, UiKit.CARD_ALT, 12, UiKit.BORDER));
                row.setPadding(UiKit.dp(this, 12), UiKit.dp(this, 10), UiKit.dp(this, 12), UiKit.dp(this, 10));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = UiKit.dp(this, 8);
                row.setLayoutParams(rlp);

                LinearLayout left = new LinearLayout(this);
                left.setOrientation(LinearLayout.VERTICAL);
                left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                left.addView(UiKit.text(this, fnName, 14, UiKit.TEXT, true));
                left.addView(UiKit.text(this, "Type: " + type + (enabled ? "  |  Active" : "  |  Disabled"),
                        11, enabled ? UiKit.GREEN : UiKit.RED, false));
                row.addView(left);

                Button runBtn = UiKit.button(this, "Run", enabled ? UiKit.ACCENT : UiKit.BORDER);
                runBtn.setOnClickListener(v -> runSdkFunction(fnName));
                row.addView(runBtn);

                functionsContainer.addView(row);
            }
        }

        // Render Feature Flags
        flagsContainer.removeAllViews();
        JSONObject flags = cfg != null ? cfg.optJSONObject("features") : null;
        if (flags == null || flags.length() == 0) {
            flagsContainer.addView(UiKit.text(this, "No feature flags yet.", 12, UiKit.MUTED, false));
        } else {
            Iterator<String> keys = flags.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                boolean on = flags.optBoolean(key, false);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, UiKit.dp(this, 4), 0, UiKit.dp(this, 4));
                TextView name = UiKit.text(this, key, 13, UiKit.TEXT, false);
                name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(name);
                row.addView(UiKit.pill(this, on ? "ON" : "OFF", on ? UiKit.GREEN : UiKit.RED, UiKit.BG));
                flagsContainer.addView(row);
            }
        }

        // Render Config Values
        configContainer.removeAllViews();
        JSONObject settings = cfg != null ? cfg.optJSONObject("config") : null;
        if (settings == null || settings.length() == 0) {
            configContainer.addView(UiKit.text(this, "No config keys yet.", 12, UiKit.MUTED, false));
        } else {
            Iterator<String> keys = settings.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                String val = String.valueOf(settings.opt(key));
                TextView tv = UiKit.text(this, key + "  =  " + val, 12, UiKit.TEXT, false);
                tv.setTypeface(Typeface.MONOSPACE);
                tv.setPadding(0, UiKit.dp(this, 3), 0, UiKit.dp(this, 3));
                configContainer.addView(tv);
            }
        }
    }

    private void runSdkFunction(String fnName) {
        try {
            String rawParams = paramsInput.getText().toString().trim();
            JSONObject params = rawParams.isEmpty() ? new JSONObject() : new JSONObject(rawParams);
            log("CALL -> " + fnName + "(" + params.toString() + ")");
            UniversalSDK.call(fnName, params, new UniversalSDK.Callback() {
                @Override
                public void onSuccess(JSONObject result) {
                    log("OK [" + fnName + "] -> " + result.toString());
                }

                @Override
                public void onError(String error) {
                    log("ERR [" + fnName + "] -> " + error);
                }
            });
        } catch (Exception e) {
            log("INVALID PARAMS JSON: " + e.getMessage());
        }
    }

    private void showAdminPinDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = UiKit.dp(this, 18);
        box.setPadding(p, p, p, UiKit.dp(this, 4));
        box.setBackgroundColor(UiKit.CARD);

        final EditText pinField = UiKit.pinInput(this);
        box.addView(pinField);

        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Admin / Online SDK Upgrade")
                .setMessage("PIN daalein (0808):")
                .setView(box)
                .setPositiveButton("Unlock", (d, w) -> {
                    String entered = pinField.getText().toString().trim();
                    if (ADMIN_PIN.equals(entered)) {
                        startActivity(new Intent(MainActivity.this, AdminPanelActivity.class));
                    } else {
                        Toast.makeText(MainActivity.this, "Galat PIN! Try 0808", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .create();
        dialog.show();
    }

    private void log(final String msg) {
        final String time = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        runOnUiThread(() -> {
            consoleLogs.insert(0, "[" + time + "] " + msg + "\n");
            if (consoleLogs.length() > 6000) {
                consoleLogs.setLength(6000);
            }
            consoleText.setText(consoleLogs.toString());
        });
    }
}
