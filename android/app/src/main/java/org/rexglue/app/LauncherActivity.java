package org.rexglue.app;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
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

// Modern dark console launcher for Skate 1 Android ARM64.
public class LauncherActivity extends Activity {

    private static final int PICK_FOLDER = 1;
    private static final int ACCENT = 0xFF7AC943;
    private static final int BG = 0xFF0A0D13;
    private static final int CARD = 0xFF141923;
    private static final int BORDER = 0xFF263042;
    private static final int MUTED = 0xFF94A3B8;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private TextView mBadge, mStatus, mHint;
    private Button mPlay, mInstall, mGpuBtn;
    private ProgressBar mProgress;
    private volatile boolean mImporting;

    private static final boolean RU = Locale.getDefault().getLanguage().equals("ru");
    private static String t(String ru, String en) { return RU ? ru : en; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        GameActivity.makeDirs(this);
        AppSettings.ensureDefaults(this);
        SharedPreferences prefs = AppSettings.prefs(this);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        // Centered console card
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(CARD);
        cardBg.setCornerRadius(dp(18));
        cardBg.setStroke(dp(1), BORDER);
        card.setBackground(cardBg);
        card.setPadding(dp(24), dp(18), dp(24), dp(16));

        // Top row: brand tag + status pill
        LinearLayout headRow = new LinearLayout(this);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView verPill = pillLabel("v2.1  ·  ARM64 VULKAN", 0xFF94A3B8, 0xFF1B2230, 0xFF2D394F);
        mBadge = pillLabel("CHECKING", ACCENT, 0xFF1E2D16, ACCENT);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.rightMargin = dp(8);
        headRow.addView(verPill, vlp);
        headRow.addView(mBadge);
        card.addView(headRow);

        TextView title = text(getString(R.string.app_name), 30, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(8), 0, 0);
        card.addView(title);

        TextView sub = text("Xbox 360 Static Recompilation  ·  Not an Emulator", 12, MUTED);
        card.addView(sub);

        mStatus = text("", 13, 0xFFD6DEEB);
        mStatus.setPadding(0, dp(10), 0, dp(6));
        card.addView(mStatus);

        mProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        mProgress.setMax(1000);
        mProgress.setVisibility(View.GONE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(380), dp(12));
        plp.bottomMargin = dp(6);
        card.addView(mProgress, plp);

        // Primary CTA row
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(6), 0, 0);

        mPlay = button(t("ИГРАТЬ", "PLAY"), true);
        mPlay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        mPlay.setOnClickListener(v -> startActivity(new Intent(this, GameActivity.class)));

        mInstall = button(t("УСТАНОВИТЬ", "INSTALL GAME"), false);
        mInstall.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        mInstall.setOnClickListener(v -> pickFolder());

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(210), dp(48));
        lp.setMargins(dp(6), 0, dp(6), 0);
        row.addView(mPlay, lp);
        row.addView(mInstall, new LinearLayout.LayoutParams(dp(180), dp(48)));
        ((LinearLayout.LayoutParams) mInstall.getLayoutParams()).setMargins(dp(6), 0, dp(6), 0);
        card.addView(row);

        // Quick-toggle chip strip
        LinearLayout optRow = new LinearLayout(this);
        optRow.setOrientation(LinearLayout.HORIZONTAL);
        optRow.setGravity(Gravity.CENTER);
        optRow.setPadding(0, dp(12), 0, 0);

        Button resBtn = chipButton("");
        Button fpsBtn = chipButton("");
        Button padBtn = chipButton("");
        Button sndBtn = chipButton("");
        Button settingsBtn = chipButton("SETTINGS");
        styleChip(settingsBtn, true, true);

        Runnable syncQuick = () -> {
            String r = prefs.getString(AppSettings.KEY_RES, "540p");
            String rLabel = "480p".equals(r) ? "480p" : ("540p".equals(r) ? "540p" : ("native".equals(r) ? "1080p" : "720p"));
            resBtn.setText("RES: " + rLabel);
            styleChip(resBtn, true, false);

            boolean fpsOn = prefs.getBoolean(AppSettings.KEY_SHOW_FPS, true);
            fpsBtn.setText(fpsOn ? "FPS: ON" : "FPS: OFF");
            styleChip(fpsBtn, fpsOn, false);

            boolean padOn = !"off".equals(prefs.getString(AppSettings.KEY_TOUCH, "on"));
            padBtn.setText(padOn ? "PAD: ON" : "PAD: OFF");
            styleChip(padBtn, padOn, false);

            boolean muted = prefs.getBoolean(AppSettings.KEY_AUDIO_MUTE, false);
            sndBtn.setText(muted ? "AUDIO: OFF" : "AUDIO: ON");
            styleChip(sndBtn, !muted, false);
        };
        syncQuick.run();

        resBtn.setOnClickListener(v -> {
            String cur = prefs.getString(AppSettings.KEY_RES, "540p");
            String next = "480p".equals(cur) ? "540p"
                    : ("540p".equals(cur) ? "720p" : ("720p".equals(cur) ? "native" : "480p"));
            prefs.edit().putString(AppSettings.KEY_RES, next).putString(AppSettings.KEY_ACTIVE_PRESET, "custom").apply();
            syncQuick.run();
        });
        fpsBtn.setOnClickListener(v -> {
            boolean next = !prefs.getBoolean(AppSettings.KEY_SHOW_FPS, true);
            prefs.edit().putBoolean(AppSettings.KEY_SHOW_FPS, next).apply();
            syncQuick.run();
        });
        padBtn.setOnClickListener(v -> {
            String cur = prefs.getString(AppSettings.KEY_TOUCH, "on");
            prefs.edit().putString(AppSettings.KEY_TOUCH, "off".equals(cur) ? "on" : "off").apply();
            syncQuick.run();
        });
        sndBtn.setOnClickListener(v -> {
            boolean nextMuted = !prefs.getBoolean(AppSettings.KEY_AUDIO_MUTE, false);
            prefs.edit().putBoolean(AppSettings.KEY_AUDIO_MUTE, nextMuted).apply();
            syncQuick.run();
        });
        settingsBtn.setOnClickListener(v -> SettingsDialogHelper.show(this, syncQuick));

        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(dp(106), dp(38));
        op.setMargins(dp(3), 0, dp(3), 0);
        optRow.addView(resBtn, op);
        optRow.addView(fpsBtn, new LinearLayout.LayoutParams(op));
        optRow.addView(padBtn, new LinearLayout.LayoutParams(op));
        optRow.addView(sndBtn, new LinearLayout.LayoutParams(op));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(112), dp(38));
        sp.setMargins(dp(3), 0, dp(3), 0);
        optRow.addView(settingsBtn, sp);
        card.addView(optRow);

        // Utility row: GPU DRIVER + EXPORT LOGS + Instagram feedback
        LinearLayout utilRow = new LinearLayout(this);
        utilRow.setOrientation(LinearLayout.HORIZONTAL);
        utilRow.setGravity(Gravity.CENTER);
        utilRow.setPadding(0, dp(10), 0, 0);

        mGpuBtn = chipButton("");
        syncGpuBtn();
        mGpuBtn.setOnClickListener(v -> GpuDriverManager.show(this, this::syncGpuBtn));

        Button exportLogs = chipButton(t("ЭКСПОРТ ЛОГОВ", "EXPORT LOGS"));
        styleChip(exportLogs, false, false);
        exportLogs.setOnClickListener(v -> exportLogsToDownloads());

        Button igBtn = chipButton("IG: @yoru.no.soul");
        igBtn.setTextColor(0xFFF4B4C4);
        GradientDrawable igBg = new GradientDrawable();
        igBg.setCornerRadius(dp(10));
        igBg.setColor(0xFF23131A);
        igBg.setStroke(dp(1), 0xFFE4405F);
        igBtn.setBackground(igBg);
        igBtn.setOnClickListener(v -> openInstagramFeedback());

        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(178), dp(36));
        glp.setMargins(dp(4), 0, dp(4), 0);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(dp(146), dp(36));
        ulp.setMargins(dp(4), 0, dp(4), 0);
        utilRow.addView(mGpuBtn, glp);
        utilRow.addView(exportLogs, ulp);
        utilRow.addView(igBtn, new LinearLayout.LayoutParams(ulp));
        card.addView(utilRow);

        mHint = text("", 10, 0xFF7B879B);
        mHint.setPadding(0, dp(10), 0, 0);
        card.addView(mHint);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                Math.min(dp(640), getResources().getDisplayMetrics().widthPixels - dp(28)),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        root.addView(card, cardLp);

        setContentView(root);
    }

    private void syncGpuBtn() {
        if (mGpuBtn == null) return;
        boolean custom = GpuDriverManager.activeDriver(this) != null;
        mGpuBtn.setText("GPU: " + GpuDriverManager.activeShortLabel(this));
        styleChip(mGpuBtn, custom, false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncGpuBtn();
        String failed = AppSettings.prefs(this).getString(GpuDriverManager.KEY_DRIVER_BOOT_PENDING, "");
        if (!failed.isEmpty()) {
            AppSettings.prefs(this).edit().putString(GpuDriverManager.KEY_DRIVER_BOOT_PENDING, "").apply();
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Custom GPU Driver Warning")
                    .setMessage("The last session with GPU driver '" + failed
                            + "' closed before rendering a frame. Switch back to the System Vulkan driver?")
                    .setPositiveButton("Use System", (d, w) -> {
                        GpuDriverManager.useSystem(this);
                        syncGpuBtn();
                        Toast.makeText(this, "Switched back to System driver", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Keep", null)
                    .show();
        }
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
        if (ok) {
            stylePill(mBadge, "READY TO PLAY", ACCENT, 0xFF1D2D16, ACCENT);
            mStatus.setText(t("Игра установлена. Совет: 540p + FIFO Relaxed.",
                    "PAL 45410813 ready. Tip: 540p + Audio 2048 frames for smoothest play."));
        } else {
            stylePill(mBadge, "SETUP NEEDED", 0xFFF5C33B, 0xFF2D2512, 0xFFF5C33B);
            mStatus.setText(t("Файлов игры нет. Выбери папку с default.xex.",
                    "No game files yet. Supply your Skate 1 PAL (45410813) folder with default.xex."));
        }
        mPlay.setEnabled(ok);
        mPlay.setAlpha(ok ? 1f : 0.42f);
        mInstall.setEnabled(true);
        mProgress.setVisibility(View.GONE);
        String lastErr = readLastError();
        String hint = "Data: " + GameActivity.gameDir(this).getAbsolutePath()
                + "\nErrors / black screen / audio lag? Tap EXPORT LOGS & DM @yoru.no.soul";
        if (lastErr != null) {
            hint += "\nLast error: " + lastErr;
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
            if (f.isFile() && f.getName().endsWith(".log")
                    && !f.getName().equals("crash.log")
                    && !f.getName().equals("perf.log")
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
                            || lower.contains("fatal")) {
                        String trimmed = line.trim();
                        if (trimmed.length() > 140) trimmed = trimmed.substring(0, 140) + "...";
                        lines.add(trimmed);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (lines.isEmpty()) return null;
        int start = Math.max(0, lines.size() - 3);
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

    private void dumpLogcat(StringBuilder sb, String title, String[] cmd) {
        sb.append("\n=== ").append(title).append(" ===\n");
        try {
            Process p = Runtime.getRuntime().exec(cmd);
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
    }

    private void exportLogsToDownloads() {
        new Thread(() -> {
            String toastMsg;
            try {
                SharedPreferences prefs = AppSettings.prefs(this);
                StringBuilder sb = new StringBuilder();
                sb.append("Skate 1 Android Log Export (v2.1)\n");
                sb.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
                sb.append("Hardware: ").append(Build.HARDWARE).append(" | SoC: ").append(Build.BOARD).append('\n');
                sb.append("Android: ").append(Build.VERSION.RELEASE)
                  .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
                sb.append("Settings: res=").append(prefs.getString(AppSettings.KEY_RES, "540p"))
                  .append(" present=").append(prefs.getString(AppSettings.KEY_PRESENT, "fifo_relaxed"))
                  .append(" gpu_driver=").append(GpuDriverManager.activeShortLabel(this))
                  .append(" turbo=").append(prefs.getBoolean(AppSettings.KEY_ADRENO_TURBO, false))
                  .append(" log_level=").append(prefs.getString(AppSettings.KEY_LOG_LEVEL, "error"))
                  .append(" desc_reuse=").append(prefs.getBoolean(AppSettings.KEY_REUSE_TEX_DESC, true))
                  .append(" overlap_bar=").append(prefs.getBoolean(AppSettings.KEY_OVERLAP_BARRIER, true))
                  .append(" sustained=").append(prefs.getBoolean(AppSettings.KEY_SUSTAINED_PERF, false))
                  .append(" audio_frames=").append(prefs.getString(AppSettings.KEY_AUDIO_FRAMES, "1024"))
                  .append(" audio_q=").append(prefs.getString(AppSettings.KEY_AUDIO_QUEUE, "16"))
                  .append(" pace=").append(prefs.getBoolean(AppSettings.KEY_AUDIO_PACE, true))
                  .append('\n');

                File crash = new File(GameActivity.logsDir(this), "crash.log");
                appendFile(sb, "crash.log", crash);

                File perf = new File(GameActivity.logsDir(this), "perf.log");
                appendFile(sb, "perf.log", perf);

                File latest = latestLogFile();
                appendFile(sb, latest != null ? latest.getName() : "latest .log", latest);

                // Dedicated filtered section so MIUI InsetsSource spam never hides RexPerf / Audio / Surface lines
                dumpLogcat(sb, "logcat (RexPerf / Audio / Surface / Vulkan)", new String[] {
                    "logcat", "-d", "-v", "time", "-s",
                    "RexPerf:I", "GameActivity:I", "TouchPadView:I",
                    "AAudio:V", "AAudioStream:V", "AudioTrack:V",
                    "SDL:I", "vulkan:W", "Surface:W"
                });

                dumpLogcat(sb, "logcat tail (last 600)", new String[] {
                    "logcat", "-d", "-v", "time", "-t", "600"
                });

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
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        if (request == GpuDriverManager.PICK_DRIVER_ZIP) {
            GpuDriverManager.importFromUri(this, data.getData(), this::syncGpuBtn);
            return;
        }
        if (request != PICK_FOLDER) return;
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

    private TextView pillLabel(String s, int fg, int bgCol, int strokeCol) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setPadding(dp(10), dp(3), dp(10), dp(3));
        stylePill(v, s, fg, bgCol, strokeCol);
        return v;
    }

    private void stylePill(TextView v, String s, int fg, int bgCol, int strokeCol) {
        v.setText(s);
        v.setTextColor(fg);
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(12));
        gd.setColor(bgCol);
        gd.setStroke(dp(1), strokeCol);
        v.setBackground(gd);
    }

    private Button button(String s, boolean primary) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(primary ? 0xFF0A0D13 : 0xFFE2E8F0);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        if (primary) {
            bg.setColor(ACCENT);
        } else {
            bg.setColor(0xFF1B2230);
            bg.setStroke(dp(1), 0xFF334155);
        }
        b.setBackground(bg);
        return b;
    }

    private Button chipButton(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(6), 0, dp(6), 0);
        return b;
    }

    private void styleChip(Button b, boolean active, boolean solid) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(10));
        if (solid) {
            bg.setColor(0xFF263B1D);
            bg.setStroke(dp(1), ACCENT);
            b.setTextColor(ACCENT);
        } else if (active) {
            bg.setColor(0xFF182419);
            bg.setStroke(dp(1), 0xFF4F8730);
            b.setTextColor(0xFFB7EC93);
        } else {
            bg.setColor(0xFF1A202D);
            bg.setStroke(dp(1), 0xFF2D394F);
            b.setTextColor(0xFF94A3B8);
        }
        b.setBackground(bg);
    }
}
