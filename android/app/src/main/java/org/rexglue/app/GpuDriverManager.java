package org.rexglue.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

// Rootless custom Adreno Vulkan driver manager (libadrenotools + GitHub Turnip downloader).
public final class GpuDriverManager {

    public static final int PICK_DRIVER_ZIP = 2;

    static final String KEY_DRIVER_ID = "gpu_driver_id";       // "" = System default
    static final String KEY_DRIVER_NAME = "gpu_driver_name";   // display label
    static final String KEY_DRIVER_LIB = "gpu_driver_lib";     // libraryName from meta.json
    static final String KEY_DRIVER_BOOT_PENDING = "gpu_driver_boot_pending";

    private static final String FEED_K11MCH1 =
            "https://api.github.com/repos/K11MCH1/AdrenoToolsDrivers/releases?per_page=12";
    private static final String FEED_MRPURPLE =
            "https://api.github.com/repos/MrPurple666/purple-turnip/releases?per_page=10";

    private static final int ACCENT = 0xFF7AC943;
    private static final int WARN = 0xFFF5C33B;
    private static final int PANEL = 0xFF121722;
    private static final int CARD = 0xFF1A2232;
    private static final int BORDER = 0xFF2B364B;
    private static final int MUTED = 0xFF94A3B8;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static final class InstalledDriver {
        public final String id;
        public final String name;
        public final String libraryName;
        public final String version;
        public final File dir;

        InstalledDriver(String id, String name, String libraryName, String version, File dir) {
            this.id = id;
            this.name = name;
            this.libraryName = libraryName;
            this.version = version;
            this.dir = dir;
        }
    }

    private static final class RemoteAsset {
        final String label;
        final String fileName;
        final String downloadUrl;
        final long sizeBytes;
        final boolean a6xxHint;
        final boolean a8xxOnly;

        RemoteAsset(String label, String fileName, String downloadUrl, long sizeBytes,
                    boolean a6xxHint, boolean a8xxOnly) {
            this.label = label;
            this.fileName = fileName;
            this.downloadUrl = downloadUrl;
            this.sizeBytes = sizeBytes;
            this.a6xxHint = a6xxHint;
            this.a8xxOnly = a8xxOnly;
        }
    }

    private GpuDriverManager() {}

    // Internal storage only! External sdcard mounts are noexec and block dlopen().
    public static File driversRoot(Context c) {
        File dir = new File(c.getFilesDir(), "drivers");
        dir.mkdirs();
        return dir;
    }

    public static String activeId(Context c) {
        return AppSettings.prefs(c).getString(KEY_DRIVER_ID, "");
    }

    public static String activeShortLabel(Context c) {
        String id = activeId(c);
        if (id.isEmpty()) return "System";
        String name = AppSettings.prefs(c).getString(KEY_DRIVER_NAME, id);
        if (name.length() > 16) return name.substring(0, 15) + "…";
        return name;
    }

    public static InstalledDriver activeDriver(Context c) {
        String id = activeId(c);
        if (id.isEmpty()) return null;
        File dir = new File(driversRoot(c), id);
        String lib = AppSettings.prefs(c).getString(KEY_DRIVER_LIB, "");
        if (lib.isEmpty() || !new File(dir, lib).isFile()) {
            return null;
        }
        String name = AppSettings.prefs(c).getString(KEY_DRIVER_NAME, id);
        return new InstalledDriver(id, name, lib, "", dir);
    }

    public static void useSystem(Context c) {
        AppSettings.prefs(c).edit()
                .putString(KEY_DRIVER_ID, "")
                .putString(KEY_DRIVER_NAME, "System")
                .putString(KEY_DRIVER_LIB, "")
                .putString(KEY_DRIVER_BOOT_PENDING, "")
                .apply();
    }

    public static void selectDriver(Context c, InstalledDriver d) {
        if (d == null) {
            useSystem(c);
            return;
        }
        AppSettings.prefs(c).edit()
                .putString(KEY_DRIVER_ID, d.id)
                .putString(KEY_DRIVER_NAME, d.name)
                .putString(KEY_DRIVER_LIB, d.libraryName)
                .putString(KEY_DRIVER_BOOT_PENDING, "")
                .apply();
    }

    public static List<InstalledDriver> listInstalled(Context c) {
        List<InstalledDriver> out = new ArrayList<>();
        File root = driversRoot(c);
        File[] dirs = root.listFiles();
        if (dirs == null) return out;
        for (File dir : dirs) {
            if (!dir.isDirectory()) continue;
            InstalledDriver d = readDriverDir(dir);
            if (d != null) out.add(d);
        }
        return out;
    }

    private static InstalledDriver readDriverDir(File dir) {
        String name = dir.getName();
        String lib = "";
        String ver = "";
        File meta = new File(dir, "meta.json");
        if (meta.isFile()) {
            try (InputStream in = new java.io.FileInputStream(meta)) {
                JSONObject obj = new JSONObject(readAllUtf8(in));
                lib = obj.optString("libraryName", "");
                name = obj.optString("name", name);
                ver = obj.optString("driverVersion", "");
            } catch (Exception ignored) {
            }
        }
        if (lib.isEmpty()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isFile() && f.getName().endsWith(".so")) {
                        lib = f.getName();
                        break;
                    }
                }
            }
        }
        if (lib.isEmpty() || !new File(dir, lib).isFile()) return null;
        return new InstalledDriver(dir.getName(), name, lib, ver, dir);
    }

    public static void show(Activity activity, Runnable onChanged) {
        AlertDialog[] holder = new AlertDialog[1];
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(activity, 18), dp(activity, 16), dp(activity, 18), dp(activity, 14));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(PANEL);
        bg.setCornerRadius(dp(activity, 16));
        bg.setStroke(dp(activity, 1), BORDER);
        root.setBackground(bg);

        TextView title = label(activity, "Custom GPU Driver (Turnip / Adreno)", 18, Color.WHITE, true);
        root.addView(title);
        TextView sub = label(activity,
                "Loads rootless Mesa Turnip Vulkan drivers via libadrenotools.\n"
                        + "Snapdragon 6 Gen 3 / Adreno 619: try Turnip v25.3 or v26.0 R6–R8.",
                11, MUTED, false);
        sub.setPadding(0, dp(activity, 4), 0, dp(activity, 10));
        root.addView(sub);

        // Action row: Download from GitHub + Import .ZIP
        LinearLayout actRow = new LinearLayout(activity);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        Button dlBtn = pillBtn(activity, "DOWNLOAD FROM GITHUB", true);
        Button impBtn = pillBtn(activity, "IMPORT .ZIP", false);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, dp(activity, 40), 1f);
        ap.setMargins(0, 0, dp(activity, 4), 0);
        LinearLayout.LayoutParams ap2 = new LinearLayout.LayoutParams(0, dp(activity, 40), 1f);
        ap2.setMargins(dp(activity, 4), 0, 0, 0);
        actRow.addView(dlBtn, ap);
        actRow.addView(impBtn, ap2);
        root.addView(actRow);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 210));
        slp.topMargin = dp(activity, 12);
        root.addView(scroll, slp);

        Runnable[] rebuild = new Runnable[1];
        rebuild[0] = () -> {
            list.removeAllViews();
            String curId = activeId(activity);
            addDriverCard(activity, list, "System Default (Qualcomm / Vendor Vulkan)",
                    "Built-in phone driver · safest fallback", curId.isEmpty(), null, () -> {
                        useSystem(activity);
                        rebuild[0].run();
                        if (onChanged != null) onChanged.run();
                        Toast.makeText(activity, "Switched to System GPU driver", Toast.LENGTH_SHORT).show();
                    }, null);

            List<InstalledDriver> installed = listInstalled(activity);
            for (InstalledDriver d : installed) {
                String info = d.libraryName + (d.version.isEmpty() ? "" : " · " + d.version);
                addDriverCard(activity, list, d.name, info, d.id.equals(curId), d, () -> {
                    selectDriver(activity, d);
                    rebuild[0].run();
                    if (onChanged != null) onChanged.run();
                    Toast.makeText(activity, "Active driver: " + d.name, Toast.LENGTH_SHORT).show();
                }, () -> {
                    deleteDir(d.dir);
                    if (d.id.equals(activeId(activity))) useSystem(activity);
                    rebuild[0].run();
                    if (onChanged != null) onChanged.run();
                });
            }
            if (installed.isEmpty()) {
                TextView empty = label(activity,
                        "No custom drivers installed yet. Tap DOWNLOAD FROM GITHUB or IMPORT .ZIP.",
                        11, MUTED, false);
                empty.setPadding(dp(activity, 6), dp(activity, 12), dp(activity, 6), dp(activity, 6));
                list.addView(empty);
            }
        };
        rebuild[0].run();

        dlBtn.setOnClickListener(v -> showGitHubPicker(activity, () -> {
            rebuild[0].run();
            if (onChanged != null) onChanged.run();
        }));
        impBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES,
                    new String[]{"application/zip", "application/x-zip-compressed", "application/octet-stream"});
            activity.startActivityForResult(intent, PICK_DRIVER_ZIP);
            if (holder[0] != null) holder[0].dismiss();
        });

        LinearLayout foot = new LinearLayout(activity);
        foot.setGravity(Gravity.END);
        foot.setPadding(0, dp(activity, 10), 0, 0);
        Button closeBtn = pillBtn(activity, "DONE", false);
        closeBtn.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
        });
        foot.addView(closeBtn, new LinearLayout.LayoutParams(dp(activity, 110), dp(activity, 38)));
        root.addView(foot);

        AlertDialog d = new AlertDialog.Builder(activity)
                .setView(root)
                .create();
        holder[0] = d;
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        d.show();
    }

    private static void addDriverCard(Activity a, LinearLayout parent, String title, String desc,
                                      boolean selected, InstalledDriver drv, Runnable onUse,
                                      Runnable onDelete) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(a, 12), dp(a, 9), dp(a, 10), dp(a, 9));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(a, 11));
        bg.setColor(selected ? 0xFF1A2816 : CARD);
        bg.setStroke(dp(a, 1), selected ? ACCENT : BORDER);
        row.setBackground(bg);

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(label(a, title, 12, selected ? ACCENT : Color.WHITE, true));
        col.addView(label(a, desc, 10, MUTED, false));
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (onDelete != null && drv != null) {
            Button del = pillBtn(a, "DEL", false);
            del.setTextColor(0xFFEF9A9A);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(a, 52), dp(a, 32));
            dlp.rightMargin = dp(a, 6);
            del.setOnClickListener(v -> onDelete.run());
            row.addView(del, dlp);
        }

        Button use = pillBtn(a, selected ? "ACTIVE" : "USE", selected);
        use.setEnabled(!selected);
        use.setOnClickListener(v -> onUse.run());
        row.addView(use, new LinearLayout.LayoutParams(dp(a, 68), dp(a, 32)));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(a, 6);
        parent.addView(row, lp);
    }

    private static void showGitHubPicker(Activity a, Runnable onInstalled) {
        AlertDialog[] holder = new AlertDialog[1];
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(a, 18), dp(a, 15), dp(a, 18), dp(a, 12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(PANEL);
        bg.setCornerRadius(dp(a, 16));
        bg.setStroke(dp(a, 1), BORDER);
        root.setBackground(bg);

        root.addView(label(a, "Download Turnip Driver (GitHub)", 17, Color.WHITE, true));

        LinearLayout tabs = new LinearLayout(a);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(0, dp(a, 8), 0, dp(a, 8));
        Button t1 = pillBtn(a, "K11MCH1 / AdrenoTools", true);
        Button t2 = pillBtn(a, "MrPurple / Turnip", false);
        LinearLayout.LayoutParams tp1 = new LinearLayout.LayoutParams(0, dp(a, 34), 1f);
        tp1.rightMargin = dp(a, 4);
        LinearLayout.LayoutParams tp2 = new LinearLayout.LayoutParams(0, dp(a, 34), 1f);
        tp2.leftMargin = dp(a, 4);
        tabs.addView(t1, tp1);
        tabs.addView(t2, tp2);
        root.addView(tabs);

        TextView status = label(a, "Fetching GitHub releases…", 11, MUTED, false);
        root.addView(status);

        ProgressBar prog = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        prog.setIndeterminate(true);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 8));
        plp.topMargin = dp(a, 6);
        plp.bottomMargin = dp(a, 8);
        root.addView(prog, plp);

        ScrollView scroll = new ScrollView(a);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 220)));

        Button close = pillBtn(a, "CLOSE", false);
        LinearLayout foot = new LinearLayout(a);
        foot.setGravity(Gravity.END);
        foot.setPadding(0, dp(a, 8), 0, 0);
        close.setOnClickListener(v -> {
            if (holder[0] != null) holder[0].dismiss();
        });
        foot.addView(close, new LinearLayout.LayoutParams(dp(a, 100), dp(a, 36)));
        root.addView(foot);

        final boolean[] busy = {false};
        Runnable[] fetch = new Runnable[1];
        final String[] currentFeed = {FEED_K11MCH1};

        fetch[0] = () -> {
            status.setText("Fetching releases from GitHub…");
            prog.setVisibility(View.VISIBLE);
            prog.setIndeterminate(true);
            list.removeAllViews();
            String feedUrl = currentFeed[0];
            new Thread(() -> {
                try {
                    List<RemoteAsset> assets = fetchGitHubAssets(feedUrl);
                    MAIN.post(() -> {
                        if (a.isFinishing()) return;
                        prog.setVisibility(View.GONE);
                        if (assets.isEmpty()) {
                            status.setText("No compatible .zip drivers found.");
                            return;
                        }
                        status.setText("Tap a driver to download & activate (" + assets.size() + " builds):");
                        for (RemoteAsset ra : assets) {
                            addRemoteRow(a, list, ra, () -> {
                                if (busy[0]) return;
                                busy[0] = true;
                                downloadAndInstall(a, ra, status, prog, () -> {
                                    busy[0] = false;
                                    if (onInstalled != null) onInstalled.run();
                                    if (holder[0] != null) holder[0].dismiss();
                                }, () -> busy[0] = false);
                            });
                        }
                    });
                } catch (Exception e) {
                    MAIN.post(() -> {
                        if (a.isFinishing()) return;
                        prog.setVisibility(View.GONE);
                        status.setText("GitHub fetch failed: " + e.getMessage()
                                + " (check internet or use IMPORT .ZIP)");
                    });
                }
            }, "driver-fetch").start();
        };

        t1.setOnClickListener(v -> {
            if (busy[0]) return;
            currentFeed[0] = FEED_K11MCH1;
            stylePillBtn(a, t1, true);
            stylePillBtn(a, t2, false);
            fetch[0].run();
        });
        t2.setOnClickListener(v -> {
            if (busy[0]) return;
            currentFeed[0] = FEED_MRPURPLE;
            stylePillBtn(a, t1, false);
            stylePillBtn(a, t2, true);
            fetch[0].run();
        });

        AlertDialog d = new AlertDialog.Builder(a).setView(root).create();
        holder[0] = d;
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        d.show();
        fetch[0].run();
    }

    private static void addRemoteRow(Activity a, LinearLayout parent, RemoteAsset ra, Runnable onTap) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(a, 11), dp(a, 8), dp(a, 9), dp(a, 8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(a, 10));
        bg.setColor(CARD);
        bg.setStroke(dp(a, 1), ra.a6xxHint ? 0xFF3E6B28 : BORDER);
        row.setBackground(bg);

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        String badge = ra.a8xxOnly ? " [A8xx only]" : (ra.a6xxHint ? " ★ A6xx/619" : "");
        col.addView(label(a, ra.fileName + badge, 11,
                ra.a8xxOnly ? WARN : (ra.a6xxHint ? ACCENT : Color.WHITE), true));
        double mb = ra.sizeBytes / (1024.0 * 1024.0);
        col.addView(label(a, String.format(Locale.US, "%s · %.1f MB", ra.label, mb), 10, MUTED, false));
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button get = pillBtn(a, "GET", !ra.a8xxOnly);
        get.setOnClickListener(v -> onTap.run());
        row.addView(get, new LinearLayout.LayoutParams(dp(a, 58), dp(a, 32)));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(a, 5);
        parent.addView(row, lp);
    }

    private static List<RemoteAsset> fetchGitHubAssets(String apiUrl) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("User-Agent", "Skate1-Android-Recomp/2.1");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new IllegalStateException("HTTP " + code);
        }
        String body;
        try (InputStream in = conn.getInputStream()) {
            body = readAllUtf8(in);
        } finally {
            conn.disconnect();
        }
        JSONArray releases = new JSONArray(body);
        List<RemoteAsset> out = new ArrayList<>();
        for (int i = 0; i < releases.length(); i++) {
            JSONObject rel = releases.getJSONObject(i);
            String relName = rel.optString("name", rel.optString("tag_name", ""));
            JSONArray assets = rel.optJSONArray("assets");
            if (assets == null) continue;
            for (int j = 0; j < assets.length(); j++) {
                JSONObject ast = assets.getJSONObject(j);
                String fn = ast.optString("name", "");
                if (!fn.toLowerCase(Locale.US).endsWith(".zip")) continue;
                String dl = ast.optString("browser_download_url", "");
                long sz = ast.optLong("size", 0);
                String low = fn.toLowerCase(Locale.US);
                boolean a8xx = low.contains("a8xx");
                boolean a6xx = !a8xx && (low.contains("turnip") && !low.contains("sysmem") && !low.contains("gmem"));
                out.add(new RemoteAsset(relName, fn, dl, sz, a6xx, a8xx));
            }
        }
        return out;
    }

    private static void downloadAndInstall(Activity a, RemoteAsset ra, TextView status,
                                           ProgressBar prog, Runnable onDone, Runnable onFail) {
        status.setText("Downloading " + ra.fileName + "…");
        prog.setVisibility(View.VISIBLE);
        prog.setIndeterminate(false);
        prog.setMax(100);
        prog.setProgress(0);
        new Thread(() -> {
            File tmp = new File(a.getCacheDir(), "driver_dl.zip");
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(ra.downloadUrl).openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestProperty("User-Agent", "Skate1-Android-Recomp/2.1");
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    throw new IllegalStateException("HTTP " + code);
                }
                long total = conn.getContentLengthLong() > 0 ? conn.getContentLengthLong() : ra.sizeBytes;
                long got = 0;
                try (InputStream in = new BufferedInputStream(conn.getInputStream());
                     FileOutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[32768];
                    int n;
                    int lastPct = -1;
                    while ((n = in.read(buf)) != -1) {
                        out.write(buf, 0, n);
                        got += n;
                        if (total > 0) {
                            int pct = (int) Math.min(100, got * 100 / total);
                            if (pct != lastPct) {
                                lastPct = pct;
                                final long fg = got;
                                final int fp = pct;
                                MAIN.post(() -> {
                                    prog.setProgress(fp);
                                    status.setText(String.format(Locale.US,
                                            "Downloading… %d%% (%.1f / %.1f MB)",
                                            fp, fg / 1048576.0, total / 1048576.0));
                                });
                            }
                        }
                    }
                } finally {
                    conn.disconnect();
                }
                InstalledDriver d;
                try (InputStream in = new java.io.FileInputStream(tmp)) {
                    d = installFromZip(a, in, ra.fileName);
                }
                tmp.delete();
                selectDriver(a, d);
                MAIN.post(() -> {
                    Toast.makeText(a, "Installed & enabled: " + d.name, Toast.LENGTH_LONG).show();
                    onDone.run();
                });
            } catch (Exception e) {
                tmp.delete();
                MAIN.post(() -> {
                    prog.setVisibility(View.GONE);
                    status.setText("Download failed: " + e.getMessage());
                    onFail.run();
                });
            }
        }, "driver-dl").start();
    }

    public static void importFromUri(Activity a, Uri uri, Runnable onDone) {
        Toast.makeText(a, "Installing GPU driver…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IllegalStateException("Cannot open selected ZIP");
                InstalledDriver d = installFromZip(a, in, "custom_driver");
                selectDriver(a, d);
                MAIN.post(() -> {
                    Toast.makeText(a, "GPU Driver enabled: " + d.name, Toast.LENGTH_LONG).show();
                    if (onDone != null) onDone.run();
                });
            } catch (Exception e) {
                MAIN.post(() -> Toast.makeText(a, "Driver import failed: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }, "driver-import").start();
    }

    private static InstalledDriver installFromZip(Context c, InputStream zipIn, String hintName)
            throws Exception {
        String safe = hintName.toLowerCase(Locale.US)
                .replace(".zip", "")
                .replaceAll("[^a-z0-9._-]", "_");
        if (safe.isEmpty()) safe = "driver_" + System.currentTimeMillis();
        File dest = new File(driversRoot(c), safe);
        deleteDir(dest);
        if (!dest.mkdirs()) throw new IllegalStateException("Failed to create driver folder");
        String destCanon = dest.getCanonicalPath() + File.separator;

        int extracted = 0;
        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(zipIn))) {
            ZipEntry entry;
            byte[] buf = new byte[32768];
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                // Flatten nested single-folder zips safely (just basename)
                String base = new File(entry.getName()).getName();
                if (base.isEmpty() || base.startsWith(".")) continue;
                File outFile = new File(dest, base);
                if (!outFile.getCanonicalPath().startsWith(destCanon)) {
                    throw new SecurityException("Blocked unsafe zip entry: " + entry.getName());
                }
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    int n;
                    while ((n = zis.read(buf)) != -1) fos.write(buf, 0, n);
                }
                outFile.setReadable(true, false);
                extracted++;
            }
        }
        if (extracted == 0) {
            deleteDir(dest);
            throw new IllegalStateException("ZIP is empty");
        }
        InstalledDriver d = readDriverDir(dest);
        if (d == null) {
            deleteDir(dest);
            throw new IllegalStateException("No Vulkan .so driver found in ZIP");
        }
        return d;
    }

    private static String readAllUtf8(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
        return bos.toString("UTF-8");
    }

    private static void deleteDir(File f) {
        if (f == null || !f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) {
            for (File ch : children) deleteDir(ch);
        }
        f.delete();
    }

    private static int dp(Context c, int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    private static TextView label(Context c, String s, int sp, int color, boolean bold) {
        TextView tv = new TextView(c);
        tv.setText(s);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private static Button pillBtn(Context c, String text, boolean active) {
        Button b = new Button(c);
        b.setText(text);
        b.setAllCaps(true);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(c, 8), 0, dp(c, 8), 0);
        stylePillBtn(c, b, active);
        return b;
    }

    private static void stylePillBtn(Context c, Button b, boolean active) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(c, 9));
        gd.setColor(active ? ACCENT : 0xFF1F2937);
        gd.setStroke(dp(c, 1), active ? ACCENT : BORDER);
        b.setBackground(gd);
        b.setTextColor(active ? 0xFF0A1106 : Color.WHITE);
    }
}
