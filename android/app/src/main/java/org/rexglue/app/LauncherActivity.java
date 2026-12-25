package org.rexglue.app;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.MediaStore;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// The first screen: whether the game is installed, PLAY, and INSTALL THE GAME from a folder (the system's folder
// picker; the files are copied into the app's own folder). Russian on a Russian phone, English elsewhere.
public class LauncherActivity extends Activity {

    private static final int PICK_FOLDER = 1;
    private static final int ACCENT = 0xFF7AC943;  // the green of ReXGlue's X

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private TextView mStatus, mHint;
    private Button mPlay, mInstall;
    private ProgressBar mProgress;
    private volatile boolean mImporting;

    private static final boolean RU = Locale.getDefault().getLanguage().equals("ru");
    private static String t(String ru, String en) { return RU ? ru : en; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        GameActivity.makeDirs(this);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0E1014);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(24);
        col.setPadding(pad, pad, pad, pad);
        root.addView(col, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        TextView title = text(getString(R.string.app_name), 30, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(title);
        TextView sub = text("Xbox 360 → Android · ReXGlue", 13, 0xFF8A93A6);
        col.addView(sub);

        mStatus = text("", 15, 0xFFD8DEE9);
        mStatus.setPadding(0, dp(18), 0, dp(10));
        col.addView(mStatus);

        mProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        mProgress.setMax(1000);
        mProgress.setVisibility(View.GONE);
        col.addView(mProgress, new LinearLayout.LayoutParams(dp(360), dp(14)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(12), 0, 0);
        mPlay = button(t("ИГРАТЬ", "PLAY"), true);
        mPlay.setOnClickListener(v -> startActivity(new Intent(this, GameActivity.class)));
        mInstall = button(t("УСТАНОВИТЬ ИГРУ", "INSTALL THE GAME"), false);
        mInstall.setOnClickListener(v -> pickFolder());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(220), dp(52));
        lp.setMargins(dp(8), 0, dp(8), 0);
        row.addView(mPlay, lp);
        row.addView(mInstall, new LinearLayout.LayoutParams(lp));
        col.addView(row);

        AppSettings.ensureDefaults(this);
        android.content.SharedPreferences prefs = AppSettings.prefs(this);

        LinearLayout optRow = new LinearLayout(this);
        optRow.setOrientation(LinearLayout.HORIZONTAL);
        optRow.setGravity(Gravity.CENTER);
        optRow.setPadding(0, dp(10), 0, 0);

        Button resBtn = button("", false);
        Button fpsBtn = button("", false);
        Button padBtn = button("", false);
        Button settingsBtn = button("SETTINGS", true);

        Runnable syncQuick = () -> {
            String r = prefs.getString(AppSettings.KEY_RES, "720p");
            String rLabel = "480p".equals(r) ? "480p" : ("540p".equals(r) ? "540p" : ("native".equals(r) ? "1080p" : "720p"));
            resBtn.setText("RES: " + rLabel);
            boolean fpsOn = prefs.getBoolean(AppSettings.KEY_SHOW_FPS, true);
            fpsBtn.setText(fpsOn ? "FPS: ON" : "FPS: OFF");
            String m = prefs.getString(AppSettings.KEY_TOUCH, "on");
            padBtn.setText("off".equals(m) ? "PAD: OFF" : "PAD: ON");
        };
        syncQuick.run();

        resBtn.setOnClickListener(v -> {
            String cur = prefs.getString(AppSettings.KEY_RES, "720p");
            String next = "480p".equals(cur) ? "540p"
                    : ("540p".equals(cur) ? "720p" : ("720p".equals(cur) ? "native" : "480p"));
            prefs.edit().putString(AppSettings.KEY_RES, next).apply();
            syncQuick.run();
        });
        fpsBtn.setOnClickListener(v -> {
            boolean next = !prefs.getBoolean(AppSettings.KEY_SHOW_FPS, true);
            prefs.edit().putBoolean(AppSettings.KEY_SHOW_FPS, next).apply();
            syncQuick.run();
        });
        padBtn.setOnClickListener(v -> {
            String cur = prefs.getString(AppSettings.KEY_TOUCH, "on");
            String next = "off".equals(cur) ? "on" : "off";
            prefs.edit().putString(AppSettings.KEY_TOUCH, next).apply();
            syncQuick.run();
        });
        settingsBtn.setOnClickListener(v -> SettingsDialogHelper.show(this, syncQuick));

        resBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        fpsBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        padBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        settingsBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);

        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(dp(122), dp(42));
        op.setMargins(dp(4), 0, dp(4), 0);
        optRow.addView(resBtn, op);
        optRow.addView(fpsBtn, new LinearLayout.LayoutParams(op));
        optRow.addView(padBtn, new LinearLayout.LayoutParams(op));
        optRow.addView(settingsBtn, new LinearLayout.LayoutParams(dp(128), dp(42)));
        col.addView(optRow);

        LinearLayout utilRow = new LinearLayout(this);
        utilRow.setOrientation(LinearLayout.HORIZONTAL);
        utilRow.setGravity(Gravity.CENTER);
        utilRow.setPadding(0, dp(10), 0, 0);

        Button exportLogs = button(t("ЭКСПОРТ ЛОГОВ", "EXPORT LOGS"), false);
        exportLogs.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        exportLogs.setOnClickListener(v -> exportLogsToDownloads());

        Button igBtn = button("IG: @yoru.no.soul", false);
        igBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        igBtn.setTextColor(0xFFF3A6B8);
        GradientDrawable igBg = new GradientDrawable();
        igBg.setCornerRadius(dp(10));
        igBg.setColor(0x00000000);
        igBg.setStroke(dp(2), 0xFFE4405F);
        igBtn.setBackground(igBg);
        igBtn.setOnClickListener(v -> openInstagramFeedback());

        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(dp(190), dp(40));
        ulp.setMargins(dp(6), 0, dp(6), 0);
        utilRow.addView(exportLogs, ulp);
        utilRow.addView(igBtn, new LinearLayout.LayoutParams(ulp));
        col.addView(utilRow);

        mHint = text("", 11, 0xFF8A93A6);
        mHint.setPadding(0, dp(14), 0, 0);
        col.addView(mHint);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private boolean installed() {
        File dir = GameActivity.gameDir(this);
        String[] names = dir.list();
        if (names == null) return false;
        for (String n : names) if (n.equalsIgnoreCase("default.xex")) return true;
        return false;
    }

    private void refresh() {
        if (mImporting) return;
        boolean ok = installed();
        mStatus.setText(ok ? t("Игра установлена.", "The game is installed.")
                : t("Файлов игры нет. Нужна своя копия игры с Xbox 360, распакованная в папку (default.xex и всё рядом).",
                    "No game files yet. You need your own copy of the Xbox 360 game, extracted to a folder (default.xex and everything beside it)."));
        mPlay.setEnabled(ok);
        mPlay.setAlpha(ok ? 1f : 0.4f);
        mInstall.setEnabled(true);
        mProgress.setVisibility(View.GONE);
        String lastErr = readLastError();
        String hint = t("Скопируй папку игры на телефон и нажми «УСТАНОВИТЬ ИГРУ», или положи её сам в\n",
                        "Copy the game's folder to the phone and tap INSTALL THE GAME, or put it yourself into\n")
                + GameActivity.gameDir(this).getAbsolutePath()
                + "\nLogs: " + GameActivity.logsDir(this).getAbsolutePath()
                + "\nFeedback / errors / black screen: Instagram @yoru.no.soul";
        if (lastErr != null) {
            hint += "\n\nLast error: " + lastErr;
        }
        mHint.setText(hint);
    }

    private void openInstagramFeedback() {
        Intent appIntent = new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://www.instagram.com/yoru.no.soul/"));
        appIntent.setPackage("com.instagram.android");
        try {
            startActivity(appIntent);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.instagram.com/yoru.no.soul/")));
            } catch (Exception ignored) {
                Toast.makeText(this, "Instagram: @yoru.no.soul", Toast.LENGTH_LONG).show();
            }
        }
    }

    private File latestLogFile() {
        File dir = GameActivity.logsDir(this);
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) return null;
        File latest = null;
        for (File f : files) {
            if (f.isFile() && f.getName().endsWith(".log") && !f.getName().equals("crash.log")
                    && (latest == null || f.lastModified() > latest.lastModified())) {
                latest = f;
            }
        }
        return latest;
    }

    private String readLastError() {
        List<String> lines = new ArrayList<>();
        File crash = new File(GameActivity.logsDir(this), "crash.log");
        if (crash.isFile() && crash.length() > 0) {
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(new FileInputStream(crash), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (!line.trim().isEmpty()) lines.add("CRASH: " + line.trim());
                }
            } catch (Exception ignored) {
            }
        }
        File latest = latestLogFile();
        if (latest != null) {
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(new FileInputStream(latest), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    String lower = line.toLowerCase(Locale.US);
                    if (lower.contains("too few processor cores")) continue;
                    if (lower.contains("[error]") || lower.contains("[critical]")
                            || lower.contains("fatal") || lower.contains("vulkan")
                            || lower.contains("[warning]")) {
                        String trimmed = line.trim();
                        if (trimmed.length() > 160) trimmed = trimmed.substring(0, 160) + "...";
                        lines.add(trimmed);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (lines.isEmpty()) return null;
        int start = Math.max(0, lines.size() - 5);
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < lines.size(); i++) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(lines.get(i));
        }
        return sb.toString();
    }

    private void appendFile(StringBuilder sb, String title, File file) {
        sb.append("\n=== ").append(title).append(" ===\n");
        if (file == null || !file.isFile()) {
            sb.append("(not found)\n");
            return;
        }
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (Exception e) {
            sb.append("(read failed: ").append(e.getMessage()).append(")\n");
        }
    }

    private void exportLogsToDownloads() {
        new Thread(() -> {
            String toastMsg;
            try {
                StringBuilder sb = new StringBuilder();
                sb.append("Skate 1 Android Log Export\n");
                sb.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
                sb.append("Hardware: ").append(Build.HARDWARE).append(" | SoC: ").append(Build.BOARD).append('\n');
                sb.append("Android: ").append(Build.VERSION.RELEASE)
                  .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
                sb.append("App dir: ").append(GameActivity.logsDir(this).getAbsolutePath()).append('\n');

                File crash = new File(GameActivity.logsDir(this), "crash.log");
                appendFile(sb, "crash.log", crash);

                File latest = latestLogFile();
                appendFile(sb, latest != null ? latest.getName() : "latest .log", latest);

                File[] allLogs = GameActivity.logsDir(this).listFiles();
                sb.append("\n=== Log folder contents ===\n");
                if (allLogs != null) {
                    for (File f : allLogs) {
                        sb.append(f.getName()).append(" (").append(f.length()).append(" bytes)\n");
                    }
                }

                sb.append("\n=== logcat (app pid) ===\n");
                try {
                    Process p = Runtime.getRuntime().exec(
                            new String[] { "logcat", "-d", "-v", "time", "-t", "250" });
                    try (BufferedReader r = new BufferedReader(
                            new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = r.readLine()) != null) {
                            sb.append(line).append('\n');
                        }
                    }
                    p.waitFor();
                } catch (Exception e) {
                    sb.append("(logcat unavailable: ").append(e.getMessage()).append(")\n");
                }

                String fileName = "skate1_log_" + System.currentTimeMillis() + ".txt";
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                ContentResolver cr = getContentResolver();
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    throw new RuntimeException("MediaStore returned null URI");
                }
                try (OutputStream out = cr.openOutputStream(uri)) {
                    if (out == null) throw new RuntimeException("openOutputStream returned null");
                    out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
                }
                toastMsg = "Saved: Download/" + fileName;
            } catch (Exception e) {
                toastMsg = "Export failed: " + e.getMessage();
            }
            final String msg = toastMsg;
            mHandler.post(() -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
        }).start();
    }

    private void pickFolder() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        try {
            startActivityForResult(i, PICK_FOLDER);
        } catch (Exception e) {
            mStatus.setText(t("На телефоне нет выбора папок.", "This phone has no folder picker."));
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_FOLDER || result != RESULT_OK || data == null || data.getData() == null) return;
        startImport(data.getData());
    }

    private void startImport(Uri tree) {
        mImporting = true;
        mPlay.setEnabled(false);
        mPlay.setAlpha(0.4f);
        mInstall.setEnabled(false);
        mStatus.setText(t("Смотрю папку…", "Reading the folder…"));
        final File dest = GameActivity.gameDir(this);
        new Thread(() -> {
            String error = null;
            try {
                GameImport.Plan plan = GameImport.plan(getContentResolver(), tree, dest);
                if (plan == null) {
                    error = t("В этой папке нет игры: не найден default.xex.", "There is no game in this folder: no default.xex.");
                } else {
                    dest.mkdirs();
                    long free = new StatFs(dest.getAbsolutePath()).getAvailableBytes();
                    long need = GameImport.needed(plan);
                    if (need > free) {
                        error = t("Мало места: нужно ", "Not enough space: it needs ") + gb(need)
                                + t(", свободно ", ", free ") + gb(free) + ".";
                    } else {
                        mHandler.post(this::showProgress);
                        GameImport.run(getContentResolver(), plan);
                    }
                }
            } catch (Exception e) {
                error = t("Не получилось: ", "It failed: ") + e.getMessage();
            }
            final String msg = error;
            mHandler.post(() -> {
                mImporting = false;
                refresh();
                if (msg != null) mStatus.setText(msg);
            });
        }).start();
    }

    private void showProgress() {
        mProgress.setVisibility(View.VISIBLE);
        mHandler.post(new Runnable() {
            @Override public void run() {
                if (!mImporting) return;
                long total = Math.max(1, GameImport.sTotal), done = GameImport.sDone;
                mProgress.setProgress((int) (done * 1000 / total));
                mStatus.setText(t("Устанавливаю: ", "Installing: ") + gb(done) + " / " + gb(total));
                mHandler.postDelayed(this, 250);
            }
        });
    }

    private static String gb(long bytes) {
        return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private TextView text(String s, float sp, int color) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private Button button(String s, boolean primary) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTextColor(primary ? 0xFF0E1014 : ACCENT);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(10));
        if (primary) bg.setColor(ACCENT);
        else {
            bg.setColor(0x00000000);
            bg.setStroke(dp(2), ACCENT);
        }
        b.setBackground(bg);
        return b;
    }
}
