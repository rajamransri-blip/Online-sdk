package com.universalsdk.platform.diagnostics;

import android.content.Context;
import android.util.Log;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Small, offline-first crash logger. It never uploads logs automatically. */
public final class CrashLog {
    private static final String TAG = "UniversalSDK";
    private static final long MAX_BYTES = 512 * 1024;
    private static volatile File logFile;
    private static volatile Thread.UncaughtExceptionHandler previousHandler;
    private static volatile boolean installed;

    private CrashLog() {}

    public static synchronized void install(Context context) {
        if (installed) return;
        try {
            Context app = context == null ? null : context.getApplicationContext();
            File dir = app == null ? null : new File(app.getFilesDir(), "universalsdk");
            if (dir != null && !dir.exists()) dir.mkdirs();
            if (dir != null) logFile = new File(dir, "crash.log");
        } catch (Exception ignored) {}
        previousHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try { record("UNCAUGHT", throwable); } catch (Exception ignored) {}
            if (previousHandler != null) previousHandler.uncaughtException(thread, throwable);
        });
        installed = true;
    }

    public static void record(String label, Throwable throwable) {
        StringBuilder out = new StringBuilder();
        out.append("\n--- ").append(timestamp()).append(" ").append(label == null ? "ERROR" : label).append(" ---\n");
        if (throwable != null) {
            out.append(throwable).append('\n');
            for (StackTraceElement element : throwable.getStackTrace()) out.append("  at ").append(element).append('\n');
        }
        append(out.toString());
    }

    public static void breadcrumb(String message) { append("[" + timestamp() + "] " + (message == null ? "" : message) + "\n"); }

    public static String read() {
        File file = logFile;
        if (file == null || !file.exists()) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            StringBuilder result = new StringBuilder(); String line;
            while ((line = reader.readLine()) != null) result.append(line).append('\n');
            return result.toString();
        } catch (Exception e) { Log.w(TAG, "Unable to read crash log", e); return ""; }
    }

    public static void clear() { try { if (logFile != null) new FileOutputStream(logFile, false).close(); } catch (Exception ignored) {} }

    private static synchronized void append(String text) {
        if (logFile == null || text == null) return;
        try {
            if (logFile.exists() && logFile.length() > MAX_BYTES) {
                String old = read();
                int start = Math.max(0, old.length() - (int) (MAX_BYTES / 2));
                try (FileOutputStream trim = new FileOutputStream(logFile, false)) { trim.write(old.substring(start).getBytes(StandardCharsets.UTF_8)); }
            }
            try (FileOutputStream output = new FileOutputStream(logFile, true)) { output.write(text.getBytes(StandardCharsets.UTF_8)); }
        } catch (Exception e) { Log.w(TAG, "Unable to write crash log", e); }
    }

    private static String timestamp() { return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSSZ", Locale.US).format(new Date()); }
}
