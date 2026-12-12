package com.universalsdk.testapp;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import com.universalsdk.UniversalSDK;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AdminPanelActivity extends Activity {

    private final ExecutorService bgPool = Executors.newSingleThreadExecutor();
    private String basePath;
    private TextView statusBanner;
    private LinearLayout tabContent;
    private int activeTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UniversalSDK.attachActivity(this);

        String nodeId = UniversalSDK.getGoogleServicesInfo().optString("sdkNodeId", "default_app");
        basePath = "/sdk/" + nodeId;

        buildAdminUi();
        showTab(0);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        bgPool.shutdownNow();
    }

    private void buildAdminUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(UiKit.BG);

        // Top bar
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 16), UiKit.dp(this, 14), UiKit.dp(this, 10));

        Button backBtn = UiKit.button(this, "Back", UiKit.CARD_ALT);
        backBtn.setOnClickListener(v -> finish());
        top.addView(backBtn);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setPadding(UiKit.dp(this, 12), 0, 0, 0);
        titleBox.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        titleBox.addView(UiKit.text(this, "SDK Live Admin & Upgrade", 17, UiKit.TEXT, true));
        titleBox.addView(UiKit.text(this, "Path: " + basePath, 11, UiKit.MUTED, false));
        top.addView(titleBox);
        root.addView(top);

        // Status Banner
        statusBanner = UiKit.text(this, "Ready. Jo bhi push karenge wo turant sabhi connected apps me live hoga.", 12, UiKit.GREEN, false);
        statusBanner.setBackgroundColor(UiKit.CARD);
        statusBanner.setPadding(UiKit.dp(this, 14), UiKit.dp(this, 8), UiKit.dp(this, 14), UiKit.dp(this, 8));
        root.addView(statusBanner);

        // Tab Bar
        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setPadding(UiKit.dp(this, 12), UiKit.dp(this, 10), UiKit.dp(this, 12), UiKit.dp(this, 8));

        String[] tabs = {"Upgrade / Seed", "Functions", "Config & Flags", "Auto / OTA", "Raw JSON"};
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            Button tb = UiKit.button(this, tabs[i], i == 0 ? UiKit.ACCENT : UiKit.CARD_ALT);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = UiKit.dp(this, 8);
            tb.setLayoutParams(lp);
            tb.setOnClickListener(v -> showTab(idx));
            tabRow.addView(tb);
        }
        tabScroll.addView(tabRow);
        root.addView(tabScroll);

        // Content Scroll
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        tabContent = new LinearLayout(this);
        tabContent.setOrientation(LinearLayout.VERTICAL);
        int p = UiKit.dp(this, 14);
        tabContent.setPadding(p, UiKit.dp(this, 6), p, p);
        scroll.addView(tabContent);
        root.addView(scroll);

        setContentView(root);
    }

    private void showTab(int index) {
        activeTab = index;
        tabContent.removeAllViews();
        if (index == 0) renderUpgradeTab();
        else if (index == 1) renderFunctionsTab();
        else if (index == 2) renderConfigFlagsTab();
        else if (index == 3) renderAutoActionsTab();
        else renderRawJsonTab();
    }

    // TAB 0: One-Tap Starter Seed & Online SDK Upgrade
    private void renderUpgradeTab() {
        LinearLayout seedCard = UiKit.card(this);
        seedCard.addView(UiKit.text(this, "ONE-TAP STARTER & TEST PACK", 12, UiKit.TEXT, true));
        seedCard.addView(UiKit.spacer(this, 6));
        seedCard.addView(UiKit.text(this,
                "Agar Firebase DB khali hai, toh is button se 4 ready-to-test live modules (JS Calculator, Host Hook Test, HTML5 Mini-App, Live Toast) + Config + Flags push kar dein.",
                12, UiKit.MUTED, false));
        seedCard.addView(UiKit.spacer(this, 10));
        Button seedBtn = UiKit.button(this, "Push Complete Starter Pack Live", UiKit.GREEN);
        seedBtn.setTextColor(UiKit.BG);
        seedBtn.setOnClickListener(v -> pushStarterPack());
        seedCard.addView(seedBtn);
        tabContent.addView(seedCard);

        LinearLayout upCard = UiKit.card(this);
        upCard.addView(UiKit.text(this, "ONLINE SDK VERSION & OTA UPGRADE", 12, UiKit.TEXT, true));
        upCard.addView(UiKit.spacer(this, 8));
        final EditText verInput = UiKit.input(this, "New Online SDK Version (e.g. 1.1.0)", false);
        verInput.setText(UniversalSDK.getConfig("sdk_live_version", "1.0.1"));
        final EditText noteInput = UiKit.input(this, "Upgrade Notes / Changelog", false);
        noteInput.setText(UniversalSDK.getConfig("sdk_upgrade_note", "Hot-upgraded live from Admin"));
        final EditText otaJsInput = UiKit.input(this, "Optional OTA Patch JS (runs on app connect)", true);
        otaJsInput.setText("ui.toast('SDK Upgraded Online to v' + sdk.getConfig('sdk_live_version','1.0'));");
        upCard.addView(verInput);
        upCard.addView(noteInput);
        upCard.addView(otaJsInput);

        Button pushUpBtn = UiKit.button(this, "Upgrade SDK Online Now", UiKit.ACCENT);
        pushUpBtn.setOnClickListener(v -> {
            try {
                String ver = verInput.getText().toString().trim();
                String note = noteInput.getText().toString().trim();
                String js = otaJsInput.getText().toString().trim();

                pushToFirebase("/config/sdk_live_version", JSONObject.quote(ver), "SDK version updated");
                pushToFirebase("/config/sdk_upgrade_note", JSONObject.quote(note), "Upgrade note updated");

                if (!js.isEmpty()) {
                    JSONObject startup = new JSONObject();
                    startup.put("enabled", true);
                    startup.put("id", "ota_" + System.currentTimeMillis());
                    startup.put("code", js);
                    pushToFirebase("/auto_actions/startup_js", startup.toString(), "Online SDK upgraded to v" + ver);
                }
            } catch (Exception e) {
                setStatus("Error: " + e.getMessage(), UiKit.RED);
            }
        });
        upCard.addView(pushUpBtn);
        tabContent.addView(upCard);
    }

    // TAB 1: Live Function Builder (JS / UI / Remote / Static)
    private void renderFunctionsTab() {
        LinearLayout card = UiKit.card(this);
        card.addView(UiKit.text(this, "ADD / EDIT LIVE SDK FUNCTION", 12, UiKit.TEXT, true));
        card.addView(UiKit.spacer(this, 8));

        final EditText nameEt = UiKit.input(this, "Function Name (e.g. my_feature)", false);

        final Spinner typeSpinner = new Spinner(this);
        String[] types = {"js", "ui", "remote", "static"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types);
        typeSpinner.setAdapter(adapter);
        typeSpinner.setBackground(UiKit.rounded(this, UiKit.CARD_ALT, 12, UiKit.BORDER));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(this, 44));
        slp.bottomMargin = UiKit.dp(this, 10);
        typeSpinner.setLayoutParams(slp);

        final EditText uiActionEt = UiKit.input(this, "UI Action (toast / alert / webapp / url) - only for 'ui' type", false);
        uiActionEt.setText("webapp");

        final EditText bodyEt = UiKit.input(this, "JS Code / HTML / Remote URL / Static JSON", true);
        bodyEt.setText("function main(p) {\n  ui.toast('Hello ' + (p.user || 'User') + '!');\n  return { ok: true, price: p.price || 0 };\n}");

        final CheckBox enabledCb = new CheckBox(this);
        enabledCb.setText("Function Enabled");
        enabledCb.setTextColor(UiKit.TEXT);
        enabledCb.setChecked(true);

        card.addView(nameEt);
        card.addView(typeSpinner);
        card.addView(uiActionEt);
        card.addView(bodyEt);
        card.addView(enabledCb);
        card.addView(UiKit.spacer(this, 8));

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button saveBtn = UiKit.button(this, "Push Function Live", UiKit.ACCENT);
        saveBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        saveBtn.setOnClickListener(v -> {
            String fn = nameEt.getText().toString().trim();
            if (fn.isEmpty()) {
                setStatus("Function name required!", UiKit.RED);
                return;
            }
            try {
                String type = typeSpinner.getSelectedItem().toString();
                String content = bodyEt.getText().toString();
                JSONObject def = new JSONObject();
                def.put("enabled", enabledCb.isChecked());
                def.put("type", type);

                if ("js".equals(type)) {
                    def.put("code", content);
                } else if ("remote".equals(type)) {
                    def.put("url", content.trim());
                } else if ("static".equals(type)) {
                    def.put("response", new JSONObject(content));
                } else if ("ui".equals(type)) {
                    String act = uiActionEt.getText().toString().trim();
                    def.put("action", act.isEmpty() ? "toast" : act);
                    def.put("title", fn);
                    def.put("message", content);
                    def.put("content", content);
                    def.put("url", content.trim());
                }

                pushToFirebase("/functions/" + fn, def.toString(), "Function '" + fn + "' live pushed!");
            } catch (Exception e) {
                setStatus("Error: " + e.getMessage(), UiKit.RED);
            }
        });
        btnRow.addView(saveBtn);

        View gap = new View(this);
        gap.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(this, 8), 1));
        btnRow.addView(gap);

        Button delBtn = UiKit.button(this, "Delete", UiKit.RED);
        delBtn.setOnClickListener(v -> {
            String fn = nameEt.getText().toString().trim();
            if (!fn.isEmpty()) {
                deleteFromFirebase("/functions/" + fn, "Deleted function: " + fn);
            }
        });
        btnRow.addView(delBtn);

        card.addView(btnRow);
        tabContent.addView(card);

        // Quick Load Existing Functions
        JSONObject fns = UniversalSDK.getRawConfig().optJSONObject("functions");
        if (fns != null && fns.length() > 0) {
            LinearLayout listCard = UiKit.card(this);
            listCard.addView(UiKit.text(this, "TAP EXISTING FUNCTION TO EDIT", 11, UiKit.MUTED, true));
            listCard.addView(UiKit.spacer(this, 8));
            Iterator<String> keys = fns.keys();
            while (keys.hasNext()) {
                final String key = keys.next();
                final JSONObject def = fns.optJSONObject(key);
                if (def == null) continue;
                Button itemBtn = UiKit.button(this, key + "  [" + def.optString("type", "static") + "]", UiKit.CARD_ALT);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = UiKit.dp(this, 6);
                itemBtn.setLayoutParams(lp);
                itemBtn.setOnClickListener(v -> {
                    nameEt.setText(key);
                    String t = def.optString("type", "js");
                    for (int i = 0; i < types.length; i++) {
                        if (types[i].equals(t)) typeSpinner.setSelection(i);
                    }
                    enabledCb.setChecked(def.optBoolean("enabled", true));
                    if ("js".equals(t)) bodyEt.setText(def.optString("code", ""));
                    else if ("remote".equals(t)) bodyEt.setText(def.optString("url", ""));
                    else if ("static".equals(t)) bodyEt.setText(String.valueOf(def.optJSONObject("response")));
                    else {
                        uiActionEt.setText(def.optString("action", "toast"));
                        bodyEt.setText(def.has("content") ? def.optString("content") : def.optString("message", ""));
                    }
                    setStatus("Loaded '" + key + "' for editing", UiKit.ACCENT);
                });
                listCard.addView(itemBtn);
            }
            tabContent.addView(listCard);
        }
    }

    // TAB 2: Live Config & Feature Flags
    private void renderConfigFlagsTab() {
        LinearLayout cfgCard = UiKit.card(this);
        cfgCard.addView(UiKit.text(this, "ADD / UPDATE CONFIG KEY", 12, UiKit.TEXT, true));
        cfgCard.addView(UiKit.spacer(this, 8));
        final EditText cfgKey = UiKit.input(this, "Config Key (e.g. discount_percent)", false);
        final EditText cfgVal = UiKit.input(this, "Config Value (e.g. 25)", false);
        cfgCard.addView(cfgKey);
        cfgCard.addView(cfgVal);
        Button saveCfg = UiKit.button(this, "Save Config Live", UiKit.ACCENT);
        saveCfg.setOnClickListener(v -> {
            String k = cfgKey.getText().toString().trim();
            if (!k.isEmpty()) {
                pushToFirebase("/config/" + k, JSONObject.quote(cfgVal.getText().toString()), "Config '" + k + "' saved!");
            }
        });
        cfgCard.addView(saveCfg);
        tabContent.addView(cfgCard);

        LinearLayout flagCard = UiKit.card(this);
        flagCard.addView(UiKit.text(this, "ADD / TOGGLE FEATURE FLAG", 12, UiKit.TEXT, true));
        flagCard.addView(UiKit.spacer(this, 8));
        final EditText flagKey = UiKit.input(this, "Flag Name (e.g. vip_mode)", false);
        final CheckBox flagState = new CheckBox(this);
        flagState.setText("Enabled (true)");
        flagState.setTextColor(UiKit.TEXT);
        flagState.setChecked(true);
        flagCard.addView(flagKey);
        flagCard.addView(flagState);
        flagCard.addView(UiKit.spacer(this, 8));
        Button saveFlag = UiKit.button(this, "Save Feature Flag", UiKit.GREEN);
        saveFlag.setTextColor(UiKit.BG);
        saveFlag.setOnClickListener(v -> {
            String k = flagKey.getText().toString().trim();
            if (!k.isEmpty()) {
                pushToFirebase("/features/" + k, String.valueOf(flagState.isChecked()), "Flag '" + k + "' updated!");
            }
        });
        flagCard.addView(saveFlag);
        tabContent.addView(flagCard);
    }

    // TAB 3: Auto Actions (Force Update & Startup JS)
    private void renderAutoActionsTab() {
        LinearLayout fuCard = UiKit.card(this);
        fuCard.addView(UiKit.text(this, "REMOTE FORCE UPDATE CONTROL", 12, UiKit.TEXT, true));
        fuCard.addView(UiKit.spacer(this, 8));
        final EditText fuTitle = UiKit.input(this, "Dialog Title", false);
        fuTitle.setText("New Update Available");
        final EditText fuMsg = UiKit.input(this, "Message", false);
        fuMsg.setText("Naya version aa gaya hai, please update karein.");
        final EditText fuUrl = UiKit.input(this, "APK / Store Download URL", false);
        fuUrl.setText("https://github.com");
        final CheckBox fuEnabled = new CheckBox(this);
        fuEnabled.setText("Enable Force Update Popup");
        fuEnabled.setTextColor(UiKit.TEXT);

        fuCard.addView(fuTitle);
        fuCard.addView(fuMsg);
        fuCard.addView(fuUrl);
        fuCard.addView(fuEnabled);
        fuCard.addView(UiKit.spacer(this, 8));

        Button saveFu = UiKit.button(this, "Push Force Update Config", UiKit.ORANGE);
        saveFu.setTextColor(UiKit.BG);
        saveFu.setOnClickListener(v -> {
            try {
                JSONObject fu = new JSONObject();
                fu.put("enabled", fuEnabled.isChecked());
                fu.put("id", "fu_" + System.currentTimeMillis());
                fu.put("title", fuTitle.getText().toString());
                fu.put("message", fuMsg.getText().toString());
                fu.put("url", fuUrl.getText().toString().trim());
                pushToFirebase("/auto_actions/force_update", fu.toString(), "Force update config pushed!");
            } catch (Exception e) {
                setStatus("Error: " + e.getMessage(), UiKit.RED);
            }
        });
        fuCard.addView(saveFu);
        tabContent.addView(fuCard);
    }

    // TAB 4: Raw JSON / Push Anything to Any Path
    private void renderRawJsonTab() {
        LinearLayout card = UiKit.card(this);
        card.addView(UiKit.text(this, "ANY PATH + RAW JSON EDITOR (FULL CONTROL)", 12, UiKit.TEXT, true));
        card.addView(UiKit.spacer(this, 8));

        final EditText pathEt = UiKit.input(this, "Sub-path under " + basePath + " (e.g. / or /custom)", false);
        pathEt.setText("/");

        final EditText jsonEt = UiKit.input(this, "Valid JSON here...", true);
        jsonEt.setMinLines(10);
        try {
            jsonEt.setText(UniversalSDK.getRawConfig().toString(2));
        } catch (Exception e) {
            jsonEt.setText("{}");
        }

        Button loadBtn = UiKit.button(this, "Reload Current Live JSON", UiKit.CARD_ALT);
        loadBtn.setOnClickListener(v -> {
            try {
                jsonEt.setText(UniversalSDK.getRawConfig().toString(2));
                setStatus("Loaded latest live JSON", UiKit.ACCENT);
            } catch (Exception ignored) {}
        });

        Button pushBtn = UiKit.button(this, "Push Raw JSON Live", UiKit.ACCENT);
        pushBtn.setOnClickListener(v -> {
            String sub = pathEt.getText().toString().trim();
            String raw = jsonEt.getText().toString().trim();
            if (!isValidJson(raw)) {
                setStatus("Invalid JSON format! Check brackets/quotes.", UiKit.RED);
                return;
            }
            String cleanSub = (sub.isEmpty() || "/".equals(sub)) ? "" : (sub.startsWith("/") ? sub : "/" + sub);
            pushToFirebase(cleanSub, raw, "Raw JSON pushed to " + basePath + cleanSub);
        });

        card.addView(pathEt);
        card.addView(jsonEt);
        card.addView(loadBtn);
        card.addView(UiKit.spacer(this, 8));
        card.addView(pushBtn);
        tabContent.addView(card);
    }

    private void pushStarterPack() {
        try {
            JSONObject root = new JSONObject();

            JSONObject config = new JSONObject();
            config.put("sdk_live_version", "1.0.0");
            config.put("discount_rate", "25");
            config.put("banner_text", "Powered 100% by UniversalSDK");
            root.put("config", config);

            JSONObject features = new JSONObject();
            features.put("dark_mode", true);
            features.put("vip_offers", true);
            features.put("maintenance_mode", false);
            root.put("features", features);

            JSONObject functions = new JSONObject();

            // 1. Live JS Discount Calculator + Native Toast
            JSONObject f1 = new JSONObject();
            f1.put("enabled", true);
            f1.put("type", "js");
            f1.put("code", "function main(p) { var price = Number(p.price || 100); var d = Number(sdk.getConfig('discount_rate', '10')); var finalPrice = price - (price * d / 100); ui.toast('Discount ' + d + '% Applied: Rs ' + finalPrice); return { original: price, discountPercent: d, finalPrice: finalPrice }; }");
            functions.put("calc_discount_js", f1);

            // 2. Live JS calling Host App Native Hook + Storage
            JSONObject f2 = new JSONObject();
            f2.put("enabled", true);
            f2.put("type", "js");
            f2.put("code", "function main(p) { var info = JSON.parse(host.invoke('host_device_info', JSON.stringify(p))); var count = Number(storage.get('run_count', '0')) + 1; storage.set('run_count', String(count)); events.emit('sdk_ping', JSON.stringify({ runs: count })); return { runs: count, hostInfo: info }; }");
            functions.put("test_host_bridge", f2);

            // 3. Fullscreen HTML5 Mini-App running inside Native WebView Bridge
            JSONObject f3 = new JSONObject();
            f3.put("enabled", true);
            f3.put("type", "ui");
            f3.put("action", "webapp");
            f3.put("title", "Live Mini-App");
            f3.put("content", "<html><body style='background:#0B0C10;color:#fff;font-family:sans-serif;padding:28px'><h2 style='color:#0A84FF'>Live HTML5 Mini-App</h2><p>Ye poori screen bina app update kiye Firebase se launch hui hai!</p><button style='background:#30D158;color:#000;border:none;padding:12px 18px;border-radius:10px;font-weight:bold;margin-right:8px' onclick=\"UniversalSDK.toast('Hello from Live Mini-App!')\">Trigger Native Toast</button><button style='background:#FF453A;color:#fff;border:none;padding:12px 18px;border-radius:10px;font-weight:bold' onclick=\"UniversalSDK.close()\">Close</button></body></html>");
            functions.put("open_mini_app", f3);

            // 4. Native Alert Dialog from Firebase
            JSONObject f4 = new JSONObject();
            f4.put("enabled", true);
            f4.put("type", "ui");
            f4.put("action", "alert");
            f4.put("title", "Live SDK Announcement");
            f4.put("message", "Ye native Alert Dialog seedha UniversalSDK se trigger hua hai!");
            f4.put("okText", "Awesome");
            functions.put("show_alert_ui", f4);

            root.put("functions", functions);

            JSONObject auto = new JSONObject();
            JSONObject startup = new JSONObject();
            startup.put("enabled", true);
            startup.put("id", "seed_welcome_1");
            startup.put("code", "ui.toast('UniversalSDK Live Brain Connected!');");
            auto.put("startup_js", startup);
            root.put("auto_actions", auto);

            pushToFirebase("", root.toString(), "Complete Starter Pack live pushed!");
        } catch (Exception e) {
            setStatus("Seed Error: " + e.getMessage(), UiKit.RED);
        }
    }

    private void pushToFirebase(final String subPath, final String jsonBody, final String successMsg) {
        setStatus("Pushing live to Firebase...", UiKit.ORANGE);
        bgPool.execute(() -> {
            String resStr = UniversalSDK.firebase().set(basePath + subPath, jsonBody);
            handleFirebaseResponse(resStr, successMsg);
        });
    }

    private void deleteFromFirebase(final String subPath, final String successMsg) {
        setStatus("Deleting from Firebase...", UiKit.ORANGE);
        bgPool.execute(() -> {
            String resStr = UniversalSDK.firebase().remove(basePath + subPath);
            handleFirebaseResponse(resStr, successMsg);
        });
    }

    private void handleFirebaseResponse(String resStr, String successMsg) {
        runOnUiThread(() -> {
            try {
                JSONObject res = new JSONObject(resStr);
                if (res.optBoolean("ok", false)) {
                    setStatus("SUCCESS: " + successMsg, UiKit.GREEN);
                    Toast.makeText(this, successMsg, Toast.LENGTH_SHORT).show();
                } else {
                    int code = res.optInt("status", 0);
                    String err = res.optString("body", res.optString("error", "Unknown error"));
                    setStatus("FAILED (HTTP " + code + "): " + err, UiKit.RED);
                }
            } catch (Exception e) {
                setStatus("Response Error: " + e.getMessage(), UiKit.RED);
            }
        });
    }

    private boolean isValidJson(String str) {
        if (str == null || str.isEmpty()) return false;
        try { new JSONObject(str); return true; } catch (Exception ignored) {}
        try { new JSONArray(str); return true; } catch (Exception ignored) {}
        return "true".equals(str) || "false".equals(str) || "null".equals(str)
                || str.matches("-?\\d+(\\.\\d+)?")
                || (str.startsWith("\"") && str.endsWith("\""));
    }

    private void setStatus(final String text, final int color) {
        runOnUiThread(() -> {
            statusBanner.setText(text);
            statusBanner.setTextColor(color);
        });
    }
}
