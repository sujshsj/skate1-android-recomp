package org.rexglue.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

// Dark Xbox-themed scrollable settings dialog with 3 one-tap presets and 28+ real CVars/options.
final class SettingsDialogHelper {

    private static final int ACCENT = 0xFF7AC943;
    private static final int BG = 0xFF0E1117;
    private static final int CARD = 0xFF171C26;
    private static final int MUTED = 0xFF93A0B4;

    private SettingsDialogHelper() {}

    static void show(Activity activity, Runnable onChanged) {
        AppSettings.ensureDefaults(activity);
        SharedPreferences prefs = AppSettings.prefs(activity);
        List<Runnable> refreshers = new ArrayList<>();

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        int p = dp(activity, 14);
        root.setPadding(p, dp(activity, 12), p, dp(activity, 12));

        TextView header = makeText(activity, "Skate 1 Settings  (v1.7)", 19, Color.WHITE, true);
        header.setPadding(0, 0, 0, dp(activity, 4));
        root.addView(header);

        TextView sub = makeText(activity,
                "Changes apply next time you tap PLAY. Tip: ULTRA 60 FPS + FIFO Relaxed fixes Adreno 619 stalls.",
                11, MUTED, false);
        sub.setPadding(0, 0, 0, dp(activity, 10));
        root.addView(sub);

        // One-tap presets row
        LinearLayout presetRow = new LinearLayout(activity);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] presetIds = { "ultra60", "balanced", "quality" };
        String[] presetNames = { "ULTRA 60 FPS", "BALANCED", "QUALITY" };
        for (int i = 0; i < presetIds.length; i++) {
            final String pid = presetIds[i];
            Button b = makePill(activity, presetNames[i], i == 0);
            b.setOnClickListener(v -> {
                AppSettings.applyPreset(activity, pid);
                for (Runnable r : refreshers) r.run();
                if (onChanged != null) onChanged.run();
                Toast.makeText(activity, "Preset applied: " + b.getText(), Toast.LENGTH_SHORT).show();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(activity, 36), 1f);
            lp.setMargins(dp(activity, 3), 0, dp(activity, 3), 0);
            presetRow.addView(b, lp);
        }
        root.addView(presetRow);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = dp(activity, 10);
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, slp);

        // ---- GRAPHICS & 60 FPS ----
        addSection(activity, list, "GRAPHICS & 60 FPS");
        addChoice(activity, list, prefs, refreshers, onChanged,
                "Resolution Scale", "Lower = huge Adreno 619 FPS boost",
                AppSettings.KEY_RES, "720p",
                new String[]{ "480p", "540p", "720p", "native" },
                new String[]{ "480p Max FPS", "540p Ultra", "720p Fast", "1080p Native" });
        addChoice(activity, list, prefs, refreshers, onChanged,
                "Present Mode (VSync)", "FIFO Relaxed prevents 1000Hz VBlank & HWUI stalls",
                AppSettings.KEY_PRESENT, "fifo_relaxed",
                new String[]{ "fifo_relaxed", "fifo", "mailbox", "immediate" },
                new String[]{ "FIFO Relaxed", "FIFO 60Hz", "Mailbox", "Immediate" });
        addChoice(activity, list, prefs, refreshers, onChanged,
                "Refresh Rate Target", "Picks a real 60Hz display mode on HyperOS",
                AppSettings.KEY_REFRESH, "60",
                new String[]{ "60", "90", "120", "auto" },
                new String[]{ "60 Hz", "90 Hz", "120 Hz", "Auto" });
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Direct Fast32 Resolve (v1.7)", "Skips EDRAM dump-copy round trip on Adreno 619",
                AppSettings.KEY_DIRECT_FAST32, true);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Deferred Resolve Clears (v1.7)", "Replays clears inside next pass (huge TBDR win)",
                AppSettings.KEY_DEFERRED_CLEARS, true);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Shader Bounds Checks (Robust)", "OFF removes GPU bounds checks for faster shaders",
                AppSettings.KEY_ROBUST_BUF, false);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Skip Inert No-PS Draws (v1.7)", "Drops empty draws with no color/depth/stencil effect",
                AppSettings.KEY_SKIP_INERT, true);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Reuse Unchanged Bindings (v1.7)", "Skips repeat sampler cache walks per draw",
                AppSettings.KEY_REUSE_BINDINGS, true);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "64-bit Gamma RT (UNORM16)", "OFF uses 32-bit RT (2x less bandwidth)",
                AppSettings.KEY_GAMMA16, false);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Native 2x MSAA", "OFF boosts FPS massively on mobile GPUs",
                AppSettings.KEY_MSAA, false);
        addChoice(activity, list, prefs, refreshers, onChanged,
                "Anisotropic Filtering", "OFF saves texture sampling bandwidth",
                AppSettings.KEY_ANISO, "0",
                new String[]{ "0", "1", "2", "3", "4" },
                new String[]{ "OFF", "1x", "2x", "4x", "8x" });
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Occlusion Queries", "OFF avoids Adreno tile-flush stalls",
                AppSettings.KEY_OCCLUSION, false);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Vulkan Dynamic Rendering", "OFF is safest on Adreno 619",
                AppSettings.KEY_DYN_RENDER, false);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Swapchain Pre-Clear", "OFF skips redundant frame clear",
                AppSettings.KEY_PRE_CLEAR, false);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Async Shader Compile", "ON reduces shader stutter spikes",
                AppSettings.KEY_ASYNC_SHADERS, true);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Skip Incomplete Frames", "Avoids flashes while shaders compile",
                AppSettings.KEY_SKIP_INCOMPLETE, true);
        addChoice(activity, list, prefs, refreshers, onChanged,
                "Texture Cache Limit", "512 MB recommended for 8 GB RAM",
                AppSettings.KEY_TEX_CACHE, "512",
                new String[]{ "384", "512", "768" },
                new String[]{ "384 MB", "512 MB", "768 MB" });
        addToggle(activity, list, prefs, refreshers, onChanged,
                "SNORM16 Full Range", "OFF is faster; ON for edge accuracy",
                AppSettings.KEY_SNORM16_FULL, false);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Direct Host Resolve", "Master switch for Fast32 direct resolve",
                AppSettings.KEY_DIRECT_RESOLVE, true);

        // ---- CPU, MEMORY & STABILITY ----
        addSection(activity, list, "CPU, MEMORY & STABILITY");
        addChoice(activity, list, prefs, refreshers, onChanged,
                "Shader Compile Threads", "2 leaves Cortex-A78 cores free for Skate 1",
                AppSettings.KEY_SHADER_THREADS, "2",
                new String[]{ "1", "2", "3", "4" },
                new String[]{ "1 Thread", "2 Threads", "3 Threads", "4 Threads" });
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Memexport Readback", "OFF avoids CPU/GPU sync stalls",
                AppSettings.KEY_READBACK_MEM, false);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Clear Memory Page State", "OFF reduces frame-end CPU cost",
                AppSettings.KEY_CLEAR_PAGE, false);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Ignore Thread Affinities", "ON lets Android schedule onto big cores",
                AppSettings.KEY_IGNORE_AFFINITY, true);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Ignore Thread Priorities", "Default ON for balanced scheduling",
                AppSettings.KEY_IGNORE_PRIO, true);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Safe Call Mode (Nonfatal)", "Turn ON if an unknown stub crashes gameplay",
                AppSettings.KEY_SAFE_CALL, false);
        addChoice(activity, list, prefs, refreshers, onChanged,
                "Log Level", "Error = fastest (no per-frame log I/O)",
                AppSettings.KEY_LOG_LEVEL, "error",
                new String[]{ "error", "warning", "info" },
                new String[]{ "Error (Fast)", "Warning", "Info (Debug)" });

        // ---- AUDIO ----
        addSection(activity, list, "AUDIO");
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Mute Audio", "ON saves minor CPU overhead",
                AppSettings.KEY_AUDIO_MUTE, false);

        // ---- FPS & DISPLAY ----
        addSection(activity, list, "FPS COUNTER & DISPLAY");
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Show Live FPS Counter", "Displays real FPS + frame time (ms)",
                AppSettings.KEY_SHOW_FPS, true);
        addChoice(activity, list, prefs, refreshers, onChanged,
                "FPS Counter Position", "Corner for the live FPS badge",
                AppSettings.KEY_FPS_POS, "left",
                new String[]{ "left", "right" },
                new String[]{ "Top-Left", "Top-Right" });

        // ---- XBOX 360 CONTROLS ----
        addSection(activity, list, "XBOX 360 TOUCH CONTROLS");
        addChoice(activity, list, prefs, refreshers, onChanged,
                "On-Screen Xbox Pad", "Auto-hides only if you toggle OFF",
                AppSettings.KEY_TOUCH, "on",
                new String[]{ "on", "off" },
                new String[]{ "ON", "OFF" });
        addChoice(activity, list, prefs, refreshers, onChanged,
                "Right Stick (Flick-It) Sens", "Controls ollie/flip swipe sensitivity",
                AppSettings.KEY_FLICK_SENS, "1.0",
                new String[]{ "0.8", "1.0", "1.25", "1.5" },
                new String[]{ "0.8x Smooth", "1.0x Normal", "1.25x Fast", "1.5x Turbo" });
        addChoice(activity, list, prefs, refreshers, onChanged,
                "Button Size", "Scale of sticks and Xbox buttons",
                AppSettings.KEY_PAD_SCALE, "1.0",
                new String[]{ "0.85", "1.0", "1.15" },
                new String[]{ "Small", "Normal", "Large" });
        addIntChoice(activity, list, prefs, refreshers, onChanged,
                "Pad Opacity", "Transparency over the game",
                AppSettings.KEY_OPACITY_IDX, 0,
                new String[]{ "88%", "58%", "34%" });
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Vibration / Haptics", "Tactile feedback on button taps",
                AppSettings.KEY_HAPTICS, true);
        addToggle(activity, list, prefs, refreshers, onChanged,
                "Skate 1 Action Labels", "Show Push/Brake/Grab/FLICK hints",
                AppSettings.KEY_LABELS, true);

        // ---- MAINTENANCE ----
        addSection(activity, list, "MAINTENANCE");
        LinearLayout maintRow = new LinearLayout(activity);
        maintRow.setOrientation(LinearLayout.HORIZONTAL);
        maintRow.setPadding(0, dp(activity, 4), 0, dp(activity, 8));

        Button clearCache = makePill(activity, "CLEAR SHADER CACHE", false);
        clearCache.setOnClickListener(v -> {
            File dir = new File(activity.getCacheDir(), "rex");
            deleteRec(dir);
            Toast.makeText(activity, "Shader cache cleared", Toast.LENGTH_SHORT).show();
        });
        Button resetBtn = makePill(activity, "RESET DEFAULTS", false);
        resetBtn.setOnClickListener(v -> {
            AppSettings.resetAll(activity);
            for (Runnable r : refreshers) r.run();
            if (onChanged != null) onChanged.run();
            Toast.makeText(activity, "Settings reset to Balanced defaults", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, dp(activity, 40), 1f);
        mlp.setMargins(dp(activity, 4), 0, dp(activity, 4), 0);
        maintRow.addView(clearCache, mlp);
        maintRow.addView(resetBtn, new LinearLayout.LayoutParams(mlp));
        list.addView(maintRow);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(root)
                .setPositiveButton("DONE", (d, w) -> d.dismiss())
                .create();
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    Math.min(dp(activity, 760), activity.getResources().getDisplayMetrics().widthPixels - dp(activity, 32)),
                    activity.getResources().getDisplayMetrics().heightPixels - dp(activity, 28));
        }
    }

    private static void addSection(Activity a, LinearLayout parent, String title) {
        TextView tv = makeText(a, title, 11, ACCENT, true);
        tv.setPadding(dp(a, 4), dp(a, 12), 0, dp(a, 4));
        parent.addView(tv);
    }

    private static LinearLayout makeCardRow(Activity a, LinearLayout parent, String title, String desc) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(a, 8));
        row.setBackground(bg);
        int ph = dp(a, 12), pv = dp(a, 8);
        row.setPadding(ph, pv, ph, pv);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(a, 5);
        parent.addView(row, lp);

        LinearLayout info = new LinearLayout(a);
        info.setOrientation(LinearLayout.VERTICAL);
        info.addView(makeText(a, title, 13, Color.WHITE, true));
        info.addView(makeText(a, desc, 10, MUTED, false));
        row.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private static void addToggle(Activity a, LinearLayout parent, SharedPreferences prefs,
                                  List<Runnable> refreshers, Runnable onChanged,
                                  String title, String desc, String key, boolean def) {
        LinearLayout row = makeCardRow(a, parent, title, desc);
        TextView pill = makeValuePill(a);
        Runnable sync = () -> {
            boolean val = prefs.getBoolean(key, def);
            pill.setText(val ? "ON" : "OFF");
            styleValuePill(a, pill, val);
        };
        sync.run();
        refreshers.add(sync);
        row.addView(pill);
        row.setOnClickListener(v -> {
            boolean next = !prefs.getBoolean(key, def);
            prefs.edit().putBoolean(key, next).apply();
            sync.run();
            if (onChanged != null) onChanged.run();
        });
    }

    private static void addChoice(Activity a, LinearLayout parent, SharedPreferences prefs,
                                  List<Runnable> refreshers, Runnable onChanged,
                                  String title, String desc, String key, String def,
                                  String[] vals, String[] labels) {
        LinearLayout row = makeCardRow(a, parent, title, desc);
        TextView pill = makeValuePill(a);
        Runnable sync = () -> {
            String cur = prefs.getString(key, def);
            int idx = 0;
            for (int i = 0; i < vals.length; i++) if (vals[i].equals(cur)) { idx = i; break; }
            pill.setText(labels[idx]);
            styleValuePill(a, pill, true);
        };
        sync.run();
        refreshers.add(sync);
        row.addView(pill);
        row.setOnClickListener(v -> {
            String cur = prefs.getString(key, def);
            int idx = 0;
            for (int i = 0; i < vals.length; i++) if (vals[i].equals(cur)) { idx = i; break; }
            int next = (idx + 1) % vals.length;
            prefs.edit().putString(key, vals[next]).apply();
            sync.run();
            if (onChanged != null) onChanged.run();
        });
    }

    private static void addIntChoice(Activity a, LinearLayout parent, SharedPreferences prefs,
                                     List<Runnable> refreshers, Runnable onChanged,
                                     String title, String desc, String key, int def,
                                     String[] labels) {
        LinearLayout row = makeCardRow(a, parent, title, desc);
        TextView pill = makeValuePill(a);
        Runnable sync = () -> {
            int idx = Math.max(0, Math.min(labels.length - 1, prefs.getInt(key, def)));
            pill.setText(labels[idx]);
            styleValuePill(a, pill, true);
        };
        sync.run();
        refreshers.add(sync);
        row.addView(pill);
        row.setOnClickListener(v -> {
            int idx = prefs.getInt(key, def);
            int next = (idx + 1) % labels.length;
            prefs.edit().putInt(key, next).apply();
            sync.run();
            if (onChanged != null) onChanged.run();
        });
    }

    private static TextView makeValuePill(Activity a) {
        TextView tv = makeText(a, "", 11, Color.WHITE, true);
        tv.setGravity(Gravity.CENTER);
        tv.setMinWidth(dp(a, 92));
        tv.setPadding(dp(a, 10), dp(a, 5), dp(a, 10), dp(a, 5));
        return tv;
    }

    private static void styleValuePill(Activity a, TextView tv, boolean on) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(a, 14));
        bg.setColor(on ? 0xFF283A1E : 0xFF232833);
        bg.setStroke(dp(a, 1), on ? ACCENT : 0xFF4B5568);
        tv.setBackground(bg);
        tv.setTextColor(on ? ACCENT : 0xFFC0CAD8);
    }

    private static Button makePill(Activity a, String label, boolean primary) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(primary ? 0xFF0E1014 : ACCENT);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(a, 8));
        if (primary) bg.setColor(ACCENT);
        else {
            bg.setColor(0x00000000);
            bg.setStroke(dp(a, 1), ACCENT);
        }
        b.setBackground(bg);
        return b;
    }

    private static TextView makeText(Activity a, String s, float sp, int color, boolean bold) {
        TextView v = new TextView(a);
        v.setText(s);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private static void deleteRec(File f) {
        if (f == null || !f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) for (File c : children) deleteRec(c);
        f.delete();
    }

    private static int dp(Activity a, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                a.getResources().getDisplayMetrics());
    }
}
