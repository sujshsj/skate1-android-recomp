package org.rexglue.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.Display;
import android.view.Gravity;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.libsdl.app.SDLActivity;
import org.libsdl.app.SDLSurface;

public class GameActivity extends SDLActivity {

    private static final String TAG = "GameActivity";
    static final String PREFS = AppSettings.PREFS;
    static final String KEY_RES = AppSettings.KEY_RES;
    static final String KEY_TOUCH = AppSettings.KEY_TOUCH;

    static File gameDir(Context c) { return new File(c.getExternalFilesDir(null), "game"); }
    static File userDir(Context c) { return new File(c.getExternalFilesDir(null), "user"); }
    static File logsDir(Context c) { return new File(c.getExternalFilesDir(null), "logs"); }

    static void makeDirs(Context c) {
        gameDir(c).mkdirs();
        userDir(c).mkdirs();
        logsDir(c).mkdirs();
    }

    private final Map<String, String> mArgs = new LinkedHashMap<>();
    private final Handler mFpsHandler = new Handler(Looper.getMainLooper());
    private String mTouchControls = "on";
    private String mResPreset = "540p";
    private String mResLabel = "540p";
    private int mBufferW = 0;
    private int mBufferH = 0;
    private TextView mFpsView;
    private GradientDrawable mFpsBg;
    private float mLastFps = -1f;
    private float mLastFrameMs = -1f;
    private boolean mShowFps = true;
    private boolean mResumed = false;
    private boolean mDriverBootCleared = false;

    private final Runnable mFpsTicker = new Runnable() {
        @Override public void run() {
            if (!mShowFps || mFpsView == null || !mResumed) return;
            try {
                float fps = TouchPadView.nativeGetFps();
                float ms = TouchPadView.nativeGetFrameMs();
                if (Math.abs(fps - mLastFps) >= 0.4f || Math.abs(ms - mLastFrameMs) >= 0.4f) {
                    mLastFps = fps;
                    mLastFrameMs = ms;
                    int accent = (fps >= 49.5f) ? 0xFF7AC943
                            : (fps >= 29.5f ? 0xFFF5C33B : (fps > 0.1f ? 0xFFEF5350 : 0xFF9AA6B8));
                    if (fps <= 0.1f) {
                        mFpsView.setText("● -- FPS  ·  " + mResLabel);
                    } else {
                        if (!mDriverBootCleared) {
                            mDriverBootCleared = true;
                            AppSettings.prefs(GameActivity.this).edit()
                                    .putString(GpuDriverManager.KEY_DRIVER_BOOT_PENDING, "").apply();
                        }
                        mFpsView.setText(String.format(Locale.US, "● %d FPS  ·  %.1fms  ·  %s",
                                Math.round(fps), ms, mResLabel));
                    }
                    mFpsView.setTextColor(accent);
                    if (mFpsBg != null) {
                        mFpsBg.setStroke(dp(1), (0xB8 << 24) | (accent & 0x00FFFFFF));
                    }
                }
            } catch (UnsatisfiedLinkError ignored) {
                mFpsView.setText("● FPS N/A");
            }
            mFpsHandler.postDelayed(this, 500);
        }
    };

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    // Keep SDLSurface filling the full display even when holder.setFixedSize() lowers the GPU buffer resolution.
    private static final class FullScreenSDLSurface extends SDLSurface {
        FullScreenSDLSurface(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            int h = MeasureSpec.getSize(heightMeasureSpec);
            if (w > 0 && h > 0) {
                setMeasuredDimension(w, h);
            } else {
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
        }
    }

    @Override
    protected SDLSurface createSDLSurface(Context context) {
        AppSettings.ensureDefaults(context);
        SDLSurface surface = new FullScreenSDLSurface(context);
        applyResolutionScale(surface.getHolder());
        return surface;
    }

    private void applyResolutionScale(SurfaceHolder holder) {
        SharedPreferences prefs = AppSettings.prefs(this);
        String preset = prefs.getString(AppSettings.KEY_RES, "540p");
        mResPreset = preset;
        mResLabel = "native".equals(preset) ? "1080p" : preset;
        Point size = new Point();
        Display display = getWindowManager().getDefaultDisplay();
        if (display != null) {
            display.getRealSize(size);
        }
        int realW = Math.max(size.x, size.y);
        int realH = Math.min(size.x, size.y);
        mBufferW = realW;
        mBufferH = realH;
        if ("native".equals(preset)) {
            Log.i("RexPerf", "Surface resolution: native (" + realW + "x" + realH + ")");
            return;
        }
        int targetH = "480p".equals(preset) ? 480 : ("540p".equals(preset) ? 540 : 720);
        if (realW <= 0 || realH <= 0 || realH <= targetH) {
            return;
        }
        int scaledW = Math.round((float) realW * targetH / realH);
        scaledW = (scaledW + 1) & ~1;
        targetH = (targetH + 1) & ~1;
        mBufferW = scaledW;
        mBufferH = targetH;
        holder.setFixedSize(scaledW, targetH);
        Log.i("RexPerf", "Surface scaled: display=" + realW + "x" + realH
                + " -> buffer=" + scaledW + "x" + targetH + " (preset=" + preset + ")");
    }

    private int pickBestDisplayModeId(float targetHz) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || targetHz <= 0f) return 0;
        try {
            Display display = getWindowManager().getDefaultDisplay();
            if (display == null) return 0;
            Display.Mode current = display.getMode();
            Display.Mode best = null;
            float bestDiff = Float.MAX_VALUE;
            for (Display.Mode m : display.getSupportedModes()) {
                if (m.getPhysicalWidth() != current.getPhysicalWidth()
                        || m.getPhysicalHeight() != current.getPhysicalHeight()) {
                    continue;
                }
                float diff = Math.abs(m.getRefreshRate() - targetHz);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    best = m;
                }
            }
            if (best != null) {
                Log.i(TAG, "Preferred display mode id=" + best.getModeId() + " ("
                        + best.getPhysicalWidth() + "x" + best.getPhysicalHeight()
                        + "@" + best.getRefreshRate() + "Hz, target=" + targetHz + ")");
                return best.getModeId();
            }
        } catch (Throwable t) {
            Log.w(TAG, "Display mode selection failed: " + t);
        }
        return 0;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppSettings.ensureDefaults(this);
        File files = getExternalFilesDir(null);
        makeDirs(this);

        SharedPreferences prefs = AppSettings.prefs(this);
        mResPreset = prefs.getString(AppSettings.KEY_RES, "540p");
        mResLabel = "native".equals(mResPreset) ? "1080p" : mResPreset;
        mTouchControls = prefs.getString(AppSettings.KEY_TOUCH, "on");
        mShowFps = prefs.getBoolean(AppSettings.KEY_SHOW_FPS, true);

        put("--game_data_root=" + gameDir(this).getAbsolutePath());
        put("--user_data_root=" + userDir(this).getAbsolutePath());
        put("--cache_root=" + new File(getCacheDir(), "rex").getAbsolutePath());

        // 1. Base assets/args.txt
        try {
            readArgs(getAssets().open("args.txt"));
        } catch (Exception ignored) {
        }
        // 2. All user settings from the launcher Settings screen
        AppSettings.applyToArgs(this, mArgs);
        // 3. Optional manual override file on storage
        if (files != null) {
            try {
                readArgs(new FileInputStream(new File(files, "args.txt")));
            } catch (Exception ignored) {
            }
        }

        // Refresh rate (explicit display modeId helps HyperOS drop from 120Hz -> 60Hz) & cutout layout
        String hzStr = prefs.getString(AppSettings.KEY_REFRESH, "60");
        float targetHz = "90".equals(hzStr) ? 90f : ("120".equals(hzStr) ? 120f : ("auto".equals(hzStr) ? 0f : 60f));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            if (targetHz > 0f) {
                lp.preferredRefreshRate = targetHz;
                int modeId = pickBestDisplayModeId(targetHz);
                if (modeId != 0) lp.preferredDisplayModeId = modeId;
            }
            getWindow().setAttributes(lp);
        }

        super.onCreate(savedInstanceState);

        // Force SurfaceView to occupy MATCH_PARENT so HyperOS/SurfaceFlinger upscales the reduced GPU buffer fullscreen
        if (mSurface != null) {
            RelativeLayout.LayoutParams fullLp = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            fullLp.addRule(RelativeLayout.CENTER_IN_PARENT, RelativeLayout.TRUE);
            mSurface.setLayoutParams(fullLp);
            mSurface.requestLayout();
            mSurface.post(() -> Log.i("RexPerf", "SurfaceView bounds=" + mSurface.getWidth() + "x"
                    + mSurface.getHeight() + " buffer=" + mBufferW + "x" + mBufferH));
        }

        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        if (GpuDriverManager.activeDriver(this) != null) {
            prefs.edit().putString(GpuDriverManager.KEY_DRIVER_BOOT_PENDING,
                    GpuDriverManager.activeShortLabel(this)).apply();
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                && prefs.getBoolean(AppSettings.KEY_SUSTAINED_PERF, false)) {
            try {
                getWindow().setSustainedPerformanceMode(true);
                Log.i("RexPerf", "Sustained performance mode enabled");
            } catch (Throwable ignored) {
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && mSurface != null && targetHz > 0f) {
            final float hzFinal = targetHz;
            mSurface.getHolder().addCallback(new SurfaceHolder.Callback() {
                @Override public void surfaceCreated(SurfaceHolder holder) {
                    try {
                        Surface s = holder.getSurface();
                        if (s != null && s.isValid()) {
                            s.setFrameRate(hzFinal, Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE);
                        }
                    } catch (Throwable ignored) {
                    }
                }
                @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int ht) {}
                @Override public void surfaceDestroyed(SurfaceHolder h) {}
            });
        }

        // Mount TouchPadView ONLY when on-screen Xbox pad is ON (zero full-screen invalidations otherwise)
        boolean padOn = !"off".equals(mTouchControls);
        if (mLayout != null && padOn) {
            TouchPadView.sAlwaysShown = !"auto".equals(mTouchControls);
            TouchPadView overlay = new TouchPadView(this, true, mResPreset);
            overlay.setElevation(12f);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                overlay.setZ(90f);
            }
            RelativeLayout.LayoutParams olp = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            mLayout.addView(overlay, olp);
            overlay.bringToFront();
        }

        // Mount tiny WRAP_CONTENT FPS badge as its own view so updates NEVER redraw the full 2340x1080 overlay
        if (mLayout != null && mShowFps) {
            boolean fpsRight = "right".equals(prefs.getString(AppSettings.KEY_FPS_POS, "left"));
            mFpsBg = new GradientDrawable();
            mFpsBg.setColor(0xC60B0F16);
            mFpsBg.setCornerRadius(dp(12));
            mFpsBg.setStroke(dp(1), 0xB89AA6B8);

            mFpsView = new TextView(this);
            mFpsView.setText("● -- FPS  ·  " + mResLabel);
            mFpsView.setTextColor(0xFF9AA6B8);
            mFpsView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            mFpsView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            mFpsView.setBackground(mFpsBg);
            mFpsView.setPadding(dp(10), dp(4), dp(10), dp(4));
            mFpsView.setElevation(18f);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                mFpsView.setZ(120f);
            }
            mFpsView.setClickable(false);
            mFpsView.setFocusable(false);

            RelativeLayout.LayoutParams flp = new RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.addRule(RelativeLayout.ALIGN_PARENT_TOP, RelativeLayout.TRUE);
            flp.addRule(fpsRight ? RelativeLayout.ALIGN_PARENT_END : RelativeLayout.ALIGN_PARENT_START,
                    RelativeLayout.TRUE);
            int side = dp(18);
            flp.setMargins(side, dp(10), side, 0);
            mLayout.addView(mFpsView, flp);
            mFpsView.bringToFront();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        mResumed = true;
        mFpsHandler.removeCallbacks(mFpsTicker);
        if (mShowFps && mFpsView != null) {
            mFpsHandler.postDelayed(mFpsTicker, 500);
        }
    }

    @Override
    protected void onPause() {
        mResumed = false;
        mFpsHandler.removeCallbacks(mFpsTicker);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        mResumed = false;
        mFpsHandler.removeCallbacks(mFpsTicker);
        super.onDestroy();
    }

    private void readArgs(InputStream in) throws Exception {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (line.startsWith("--touch_controls=")) {
                    mTouchControls = line.substring("--touch_controls=".length()).trim();
                    continue;
                }
                put(line);
            }
        }
    }

    private void put(String arg) {
        int eq = arg.indexOf('=');
        mArgs.put(eq > 0 ? arg.substring(0, eq) : arg, arg);
    }

    @Override
    protected String[] getLibraries() {
        return new String[] { "rexruntime", "main" };
    }

    @Override
    protected String[] getArguments() {
        return new ArrayList<>(mArgs.values()).toArray(new String[0]);
    }

    @Override
    public void setOrientationBis(int w, int h, boolean resizable, String hint) {
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
    }
}
