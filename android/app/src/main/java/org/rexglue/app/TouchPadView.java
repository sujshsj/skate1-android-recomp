package org.rexglue.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.hardware.input.InputManager;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// On-screen Xbox 360 Skate 1 controller + live native FPS/frame-time counter.
//   - Live FPS pill reads vkQueuePresentKHR telemetry from librexruntime.so (works even when pad is OFF)
//   - Visible Left Stick (MOVE) + D-pad + LT/LB/L3 on the left
//   - Visible Right Stick (FLICK-IT) + colored A/B/X/Y + RT/RB/R3 on the right
//   - Floating Right Stick fallback anywhere on the open right half
//   - Top center: BACK, START, opacity cycle, HIDE/PAD toggle
public class TouchPadView extends View implements InputManager.InputDeviceListener {

    private static final String TAG = "TouchPadView";
    private static final float[] OPACITY_LEVELS = { 0.88f, 0.58f, 0.34f };
    private static final String[] OPACITY_LABELS = { "88%", "58%", "34%" };

    static boolean sAlwaysShown = true;

    // Input JNI (in libmain.so -> android_touchpad.cpp)
    static native void nativeSetState(int buttons, float lx, float ly, float rx, float ry, float lt, float rt);
    static native boolean nativeSetActive(boolean active);

    // Live FPS telemetry JNI (in librexruntime.so -> vulkan_presenter.cpp)
    static native float nativeGetFps();
    static native float nativeGetFrameMs();

    // SDL_GamepadButton numbers
    private static final int A = 0, B = 1, X = 2, Y = 3, BACK = 4, START = 6, L3 = 7, R3 = 8, LB = 9, RB = 10;
    private static final int UP = 11, DOWN = 12, LEFT = 13, RIGHT = 14;
    private static final int LT = 100, RT = 101;

    private static final int SHAPE_ROUND = 0, SHAPE_KEY = 1, SHAPE_DPAD = 2, SHAPE_SMALL = 3, SHAPE_META = 4;

    private static final class Btn {
        final int id, shape;
        final String glyph;
        String label = "";
        final RectF rect = new RectF();
        Btn(int id, int shape, String glyph) {
            this.id = id;
            this.shape = shape;
            this.glyph = glyph;
        }
    }

    private final Btn[] mButtons = {
        new Btn(A, SHAPE_ROUND, "A"), new Btn(B, SHAPE_ROUND, "B"),
        new Btn(X, SHAPE_ROUND, "X"), new Btn(Y, SHAPE_ROUND, "Y"),
        new Btn(RT, SHAPE_KEY, "RT"), new Btn(RB, SHAPE_KEY, "RB"),
        new Btn(LT, SHAPE_KEY, "LT"), new Btn(LB, SHAPE_KEY, "LB"),
        new Btn(BACK, SHAPE_META, "BACK"), new Btn(START, SHAPE_META, "START"),
        new Btn(UP, SHAPE_DPAD, "▲"), new Btn(DOWN, SHAPE_DPAD, "▼"),
        new Btn(LEFT, SHAPE_DPAD, "◀"), new Btn(RIGHT, SHAPE_DPAD, "▶"),
        new Btn(L3, SHAPE_SMALL, "L3"), new Btn(R3, SHAPE_SMALL, "R3"),
    };

    private final RectF mToggleRect = new RectF();
    private final RectF mOpacityRect = new RectF();
    private final RectF mDpadHub = new RectF();
    private final RectF mFpsRect = new RectF();

    private static final int HOLD_NONE = -1, HOLD_LSTICK = -2, HOLD_RSTICK = -3, HOLD_CAMERA = -4;
    private final int[] mHold = new int[16];
    private final float[] mOriginX = new float[16], mOriginY = new float[16];
    private final float[] mPosX = new float[16], mPosY = new float[16];

    private float mU = 1f;
    private float mScale = 1f;
    private float mLeftStickX, mLeftStickY, mLeftStickR;
    private float mRightStickX, mRightStickY, mRightStickR;
    private float mCameraR = 1f;
    private float mMoveX, mMoveY;
    private float mFlickX, mFlickY;

    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mSubText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final InputManager mInput;
    private final SharedPreferences mPrefs;

    private boolean mPadEnabled = true;   // Launcher setting XBOX PAD ON/OFF
    private boolean mPadActive = true;    // Runtime active (controller check)
    private boolean mUserVisible = true;  // In-game HIDE/PAD pill
    private boolean mAttached = false;
    private boolean mShowFps = true;
    private boolean mFpsRight = false;
    private boolean mHaptics = true;
    private boolean mShowLabels = true;
    private float mFlickSens = 1.0f;
    private int mOpacityIdx = 0;

    private float mCurFps = 0f;
    private float mCurFrameMs = 0f;
    private String mFpsText = "-- FPS";
    private String mResLabel = "720p";

    private final Runnable mAttachRetry = new Runnable() {
        @Override public void run() {
            if (mPadEnabled && mPadActive && !mAttached) {
                try {
                    mAttached = nativeSetActive(true);
                    if (mAttached) Log.i(TAG, "Virtual Xbox 360 gamepad attached");
                } catch (UnsatisfiedLinkError ignored) {
                }
                if (!mAttached) postDelayed(this, 500);
            }
        }
    };

    private int mLastButtons = -1;
    private float mLastLx, mLastLy, mLastRx, mLastRy, mLastLt, mLastRt;

    public TouchPadView(Context context, boolean padEnabled, String resPreset) {
        super(context);
        setWillNotDraw(false);
        setFocusable(false);
        setClickable(padEnabled);
        for (int i = 0; i < mHold.length; ++i) mHold[i] = HOLD_NONE;
        mLine.setStyle(Paint.Style.STROKE);
        mText.setTextAlign(Paint.Align.CENTER);
        mText.setTypeface(Typeface.DEFAULT_BOLD);
        mSubText.setTextAlign(Paint.Align.CENTER);
        mSubText.setTypeface(Typeface.DEFAULT_BOLD);

        mPrefs = AppSettings.prefs(context);
        mPadEnabled = padEnabled;
        mUserVisible = padEnabled;
        mShowFps = false;
        mFpsRight = "right".equals(mPrefs.getString(AppSettings.KEY_FPS_POS, "left"));
        mHaptics = mPrefs.getBoolean(AppSettings.KEY_HAPTICS, true);
        mShowLabels = mPrefs.getBoolean(AppSettings.KEY_LABELS, true);
        mOpacityIdx = Math.max(0, Math.min(OPACITY_LEVELS.length - 1,
                mPrefs.getInt(AppSettings.KEY_OPACITY_IDX, 0)));
        try {
            mFlickSens = Float.parseFloat(mPrefs.getString(AppSettings.KEY_FLICK_SENS, "1.0"));
        } catch (NumberFormatException ignored) {
            mFlickSens = 1.0f;
        }
        try {
            mScale = Float.parseFloat(mPrefs.getString(AppSettings.KEY_PAD_SCALE, "1.0"));
        } catch (NumberFormatException ignored) {
            mScale = 1.0f;
        }
        mResLabel = "native".equals(resPreset) ? "1080p" : resPreset;
        mFpsText = "-- FPS  " + mResLabel;

        readLabels(context);
        mInput = (InputManager) context.getSystemService(Context.INPUT_SERVICE);
        if (mInput != null) mInput.registerInputDeviceListener(this, null);
        updateForControllers();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(mAttachRetry);
        if (mInput != null) mInput.unregisterInputDeviceListener(this);
    }

    private void readLabels(Context context) {
        if (!mShowLabels) return;
        Map<String, String> labels = new HashMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                context.getAssets().open("touchpad.txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                int eq = line.indexOf('=');
                if (line.startsWith("#") || eq <= 0) continue;
                labels.put(line.substring(0, eq).trim().toUpperCase(), line.substring(eq + 1).trim());
            }
        } catch (Exception ignored) {
        }
        for (Btn b : mButtons) {
            String l = labels.get(b.glyph);
            if (l != null) b.label = l;
        }
    }

    private boolean realControllerConnected() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice dev = InputDevice.getDevice(id);
            if (dev == null || dev.isVirtual()) continue;
            if ((dev.getSources() & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) {
                return true;
            }
        }
        return false;
    }

    private void updateForControllers() {
        boolean active = mPadEnabled && (sAlwaysShown || !realControllerConnected());
        mPadActive = active;
        setVisibility(VISIBLE);
        mAttached = false;
        if (mPadEnabled) {
            try {
                mAttached = nativeSetActive(active) && active;
            } catch (UnsatisfiedLinkError ignored) {
            }
        }
        removeCallbacks(mAttachRetry);
        if (active && !mAttached) postDelayed(mAttachRetry, 500);
        invalidate();
    }

    @Override public void onInputDeviceAdded(int deviceId) { updateForControllers(); }
    @Override public void onInputDeviceRemoved(int deviceId) { updateForControllers(); }
    @Override public void onInputDeviceChanged(int deviceId) { updateForControllers(); }

    private void haptic() {
        if (mHaptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float u = Math.min(w, h) / 10.0f;
        mU = u;
        float s = mScale;
        float sidePad = Math.max(0.55f * u, w * 0.03f);

        // Live FPS badge at top-left or top-right
        float fw = 3.25f * u, fh = 0.56f * u, fyTop = 0.24f * u;
        if (mFpsRight) {
            mFpsRect.set(w - sidePad - fw, fyTop, w - sidePad, fyTop + fh);
        } else {
            mFpsRect.set(sidePad, fyTop, sidePad + fw, fyTop + fh);
        }

        // Left Stick (MOVE)
        mLeftStickR = 1.62f * u * s;
        mLeftStickX = sidePad + 2.0f * u * s;
        mLeftStickY = h - 2.35f * u * s;

        // D-Pad beside left stick
        float dx = sidePad + 5.20f * u * s, dy = h - 1.92f * u * s;
        float ds = 0.78f * u * s, dr = 0.42f * u * s;
        place(UP, dx, dy - ds, dr);
        place(DOWN, dx, dy + ds, dr);
        place(LEFT, dx - ds, dy, dr);
        place(RIGHT, dx + ds, dy, dr);
        mDpadHub.set(dx - 0.34f * u * s, dy - 0.34f * u * s, dx + 0.34f * u * s, dy + 0.34f * u * s);

        // Visible Right Stick (FLICK-IT)
        mRightStickR = 1.62f * u * s;
        mCameraR = 1.55f * u * s;
        mRightStickX = w - sidePad - 5.55f * u * s;
        mRightStickY = h - 2.35f * u * s;

        // Face buttons (Xbox 360 colors)
        float fx = w - sidePad - 1.82f * u * s, fy = h - 2.55f * u * s;
        float fd = 1.16f * u * s, fr = 0.56f * u * s;
        place(A, fx, fy + fd, fr);
        place(B, fx + fd, fy, fr);
        place(X, fx - fd, fy, fr);
        place(Y, fx, fy - fd, fr);

        // Shoulders
        float sw = 2.10f * u * s, sh = 0.78f * u * s;
        rect(LT, sidePad + 0.08f * u, 1.05f * u, sw, sh);
        rect(LB, sidePad + 0.08f * u, 1.05f * u + sh + 0.36f * u, sw, sh);
        rect(RT, w - sidePad - 0.08f * u - sw, 1.05f * u, sw, sh);
        rect(RB, w - sidePad - 0.08f * u - sw, 1.05f * u + sh + 0.36f * u, sw, sh);

        // Stick clicks (L3 / R3)
        place(L3, sidePad + 3.0f * u * s, 2.55f * u * s, 0.44f * u * s);
        place(R3, w - sidePad - 3.0f * u * s, 2.55f * u * s, 0.44f * u * s);

        // Top center meta bar: BACK | START | OP | HIDE
        float mw = 1.55f * u, mh = 0.58f * u, uw = 1.08f * u, gap = 0.20f * u;
        float topY = 0.24f * u;
        float totalW = mw * 2 + uw * 2 + gap * 3;
        float startX = (w - totalW) * 0.5f;
        rect(BACK, startX, topY, mw, mh);
        rect(START, startX + mw + gap, topY, mw, mh);
        mOpacityRect.set(startX + (mw + gap) * 2, topY, startX + (mw + gap) * 2 + uw, topY + mh);
        mToggleRect.set(mOpacityRect.right + gap, topY, mOpacityRect.right + gap + uw, topY + mh);

        mLine.setStrokeWidth(Math.max(2.0f, 0.036f * u));
    }

    private Btn find(int id) {
        for (Btn b : mButtons) if (b.id == id) return b;
        return null;
    }

    private void place(int id, float cx, float cy, float r) {
        find(id).rect.set(cx - r, cy - r, cx + r, cy + r);
    }

    private void rect(int id, float x, float y, float w, float h) {
        find(id).rect.set(x, y, x + w, y + h);
    }

    private boolean hitRect(RectF r, float x, float y, float padRatio) {
        float pad = Math.min(r.width(), r.height()) * padRatio;
        return x >= r.left - pad && x <= r.right + pad && y >= r.top - pad && y <= r.bottom + pad;
    }

    private int buttonAt(float x, float y) {
        for (int i = 0; i < mButtons.length; ++i) {
            if (hitRect(mButtons[i].rect, x, y, 0.16f)) return i;
        }
        return HOLD_NONE;
    }

    private boolean inCircle(float x, float y, float cx, float cy, float r) {
        float dx = x - cx, dy = y - cy;
        return dx * dx + dy * dy <= r * r;
    }

    private boolean held(int hold) {
        for (int h : mHold) if (h == hold) return true;
        return false;
    }

    private void clearHolds() {
        for (int i = 0; i < mHold.length; ++i) mHold[i] = HOLD_NONE;
        sendState();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!mPadEnabled) return false;
        int action = e.getActionMasked();
        int index = e.getActionIndex();

        if (!mPadActive || !mUserVisible) {
            if (action == MotionEvent.ACTION_DOWN) {
                float x = e.getX(index), y = e.getY(index);
                if (hitRect(mToggleRect, x, y, 0.25f)) {
                    mUserVisible = true;
                    mPadActive = true;
                    try { mAttached = nativeSetActive(true); } catch (UnsatisfiedLinkError ignored) {}
                    haptic();
                    invalidate();
                    return true;
                }
            }
            return false;
        }

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int id = e.getPointerId(index);
                if (id >= mHold.length) break;
                float x = e.getX(index), y = e.getY(index);
                if (hitRect(mToggleRect, x, y, 0.2f)) {
                    mUserVisible = false;
                    clearHolds();
                    haptic();
                    invalidate();
                    return true;
                }
                if (hitRect(mOpacityRect, x, y, 0.2f)) {
                    mOpacityIdx = (mOpacityIdx + 1) % OPACITY_LEVELS.length;
                    mPrefs.edit().putInt(AppSettings.KEY_OPACITY_IDX, mOpacityIdx).apply();
                    haptic();
                    invalidate();
                    return true;
                }
                int b = buttonAt(x, y);
                if (b != HOLD_NONE) {
                    mHold[id] = b;
                    haptic();
                } else if (inCircle(x, y, mLeftStickX, mLeftStickY, mLeftStickR * 1.32f) && !held(HOLD_LSTICK)) {
                    mHold[id] = HOLD_LSTICK;
                } else if (inCircle(x, y, mRightStickX, mRightStickY, mRightStickR * 1.32f) && !held(HOLD_RSTICK)) {
                    mHold[id] = HOLD_RSTICK;
                } else if (x >= getWidth() * 0.5f && !held(HOLD_CAMERA) && !held(HOLD_RSTICK)) {
                    mHold[id] = HOLD_CAMERA;
                } else {
                    mHold[id] = HOLD_NONE;
                }
                mOriginX[id] = mPosX[id] = x;
                mOriginY[id] = mPosY[id] = y;
                break;
            }
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < e.getPointerCount(); ++i) {
                    int id = e.getPointerId(i);
                    if (id >= mHold.length) continue;
                    mPosX[id] = e.getX(i);
                    mPosY[id] = e.getY(i);
                    if (mHold[id] >= 0) {
                        int b = buttonAt(mPosX[id], mPosY[id]);
                        if (b != HOLD_NONE && b != mHold[id] && mButtons[b].shape == mButtons[mHold[id]].shape) {
                            mHold[id] = b;
                            haptic();
                        }
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL: {
                if (action == MotionEvent.ACTION_CANCEL) {
                    for (int i = 0; i < mHold.length; ++i) mHold[i] = HOLD_NONE;
                } else {
                    int id = e.getPointerId(index);
                    if (id < mHold.length) mHold[id] = HOLD_NONE;
                }
                break;
            }
        }
        sendState();
        invalidate();
        return true;
    }

    private void sendState() {
        int buttons = 0;
        float lx = 0, ly = 0, rx = 0, ry = 0, lt = 0, rt = 0;
        mMoveX = mMoveY = 0;
        mFlickX = mFlickY = 0;
        for (int id = 0; id < mHold.length; ++id) {
            int h = mHold[id];
            if (h >= 0) {
                int b = mButtons[h].id;
                if (b == LT) lt = 1f;
                else if (b == RT) rt = 1f;
                else buttons |= 1 << b;
            } else if (h == HOLD_LSTICK) {
                float dx = (mPosX[id] - mLeftStickX) / mLeftStickR;
                float dy = (mPosY[id] - mLeftStickY) / mLeftStickR;
                float len = (float) Math.sqrt(dx * dx + dy * dy);
                if (len > 0.10f) {
                    if (len > 1f) { dx /= len; dy /= len; }
                    lx = dx;
                    ly = dy;
                }
                mMoveX = lx;
                mMoveY = ly;
            } else if (h == HOLD_RSTICK) {
                float dx = ((mPosX[id] - mRightStickX) / mRightStickR) * mFlickSens;
                float dy = ((mPosY[id] - mRightStickY) / mRightStickR) * mFlickSens;
                float len = (float) Math.sqrt(dx * dx + dy * dy);
                if (len > 0.05f) {
                    if (len > 1f) { dx /= len; dy /= len; }
                    rx = dx;
                    ry = dy;
                }
                mFlickX = rx;
                mFlickY = ry;
            } else if (h == HOLD_CAMERA) {
                float dx = ((mPosX[id] - mOriginX[id]) / mCameraR) * mFlickSens;
                float dy = ((mPosY[id] - mOriginY[id]) / mCameraR) * mFlickSens;
                float len = (float) Math.sqrt(dx * dx + dy * dy);
                if (len > 1f) { dx /= len; dy /= len; }
                rx = dx;
                ry = dy;
                mFlickX = rx;
                mFlickY = ry;
            }
        }
        if (buttons == mLastButtons && lx == mLastLx && ly == mLastLy
                && rx == mLastRx && ry == mLastRy && lt == mLastLt && rt == mLastRt) {
            return;
        }
        mLastButtons = buttons;
        mLastLx = lx; mLastLy = ly;
        mLastRx = rx; mLastRy = ry;
        mLastLt = lt; mLastRt = rt;
        try {
            nativeSetState(buttons, lx, ly, rx, ry, lt, rt);
        } catch (UnsatisfiedLinkError ignored) {
        }
    }

    // ---- drawing (pro console look, zero per-frame allocations, zero blur shadows)

    private int alpha(int baseAlpha, float opacity) {
        return Math.max(0, Math.min(255, Math.round(baseAlpha * opacity))) << 24;
    }

    private static int faceRgb(int id) {
        switch (id) {
            case A: return 0x004CD964;
            case B: return 0x00FF453A;
            case X: return 0x002F95F9;
            case Y: return 0x00FFD60A;
            default: return 0x007AC943;
        }
    }

    private void drawFpsBadge(Canvas c) {
        if (!mShowFps) return;
        float rad = mFpsRect.height() * 0.45f;
        int accentRgb = (mCurFps >= 49.5f) ? 0x007AC943
                : (mCurFps >= 29.5f ? 0x00FFD60A : (mCurFps > 0.1f ? 0x00FF453A : 0x009AA6B8));
        mFill.setColor(0xC60B0F16);
        c.drawRoundRect(mFpsRect, rad, rad, mFill);
        mLine.setColor(0xB8000000 | accentRgb);
        c.drawRoundRect(mFpsRect, rad, rad, mLine);
        mText.setTextSize(0.24f * mU);
        mText.setColor(0xFF000000 | accentRgb);
        c.drawText(mFpsText, mFpsRect.centerX(),
                mFpsRect.centerY() - (mText.descent() + mText.ascent()) * 0.5f, mText);
    }

    @Override
    protected void onDraw(Canvas c) {
        drawFpsBadge(c);
        if (!mPadEnabled) return;
        if (!mPadActive || !mUserVisible) {
            drawPill(c, mToggleRect, "PAD", false, 0.72f);
            return;
        }

        float op = OPACITY_LEVELS[mOpacityIdx];
        drawStick(c, mLeftStickX, mLeftStickY, mLeftStickR, mMoveX, mMoveY,
                held(HOLD_LSTICK), mShowLabels ? "MOVE" : "", false, op);
        drawStick(c, mRightStickX, mRightStickY, mRightStickR, mFlickX, mFlickY,
                held(HOLD_RSTICK) || held(HOLD_CAMERA), mShowLabels ? "FLICK-IT" : "", true, op);

        // Unified rounded cross D-Pad backing
        drawUnifiedDpadBase(c, op);

        for (int i = 0; i < mButtons.length; ++i) {
            Btn b = mButtons[i];
            boolean down = held(i);
            if (b.shape == SHAPE_ROUND) drawFace(c, b, down, op);
            else if (b.shape == SHAPE_META) drawPill(c, b.rect, b.glyph, down, op);
            else drawKey(c, b, down, op);
        }

        drawPill(c, mOpacityRect, OPACITY_LABELS[mOpacityIdx], false, op);
        drawPill(c, mToggleRect, "HIDE", false, op);

        for (int id = 0; id < mHold.length; ++id) {
            if (mHold[id] != HOLD_CAMERA) continue;
            mFill.setColor(alpha(0x36, op) | 0x000A0E14);
            c.drawCircle(mOriginX[id], mOriginY[id], mCameraR, mFill);
            mLine.setColor(alpha(0xAA, op) | 0x007AC943);
            c.drawCircle(mOriginX[id], mOriginY[id], mCameraR, mLine);
            float dx = mPosX[id] - mOriginX[id], dy = mPosY[id] - mOriginY[id];
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len > mCameraR) { dx = dx / len * mCameraR; dy = dy / len * mCameraR; }
            mLine.setColor(alpha(0xCC, op) | 0x007AC943);
            c.drawLine(mOriginX[id], mOriginY[id], mOriginX[id] + dx, mOriginY[id] + dy, mLine);
            mFill.setColor(alpha(0xD8, op) | 0x007AC943);
            c.drawCircle(mOriginX[id] + dx, mOriginY[id] + dy, mCameraR * 0.34f, mFill);
            mLine.setColor(alpha(0xF0, op) | 0x00FFFFFF);
            c.drawCircle(mOriginX[id] + dx, mOriginY[id] + dy, mCameraR * 0.34f, mLine);
        }
    }

    private void drawUnifiedDpadBase(Canvas c, float op) {
        float cx = mDpadHub.centerX(), cy = mDpadHub.centerY();
        float arm = 1.24f * mU * mScale;
        float halfThick = 0.44f * mU * mScale;
        mFill.setColor(alpha(0x62, op) | 0x00080C12);
        c.drawCircle(cx, cy, arm * 1.06f, mFill);
        mLine.setColor(alpha(0x46, op) | 0x0094A3B8);
        c.drawCircle(cx, cy, arm * 1.06f, mLine);

        mFill.setColor(alpha(0x88, op) | 0x00131822);
        c.drawRoundRect(cx - halfThick, cy - arm, cx + halfThick, cy + arm, 0.14f * mU, 0.14f * mU, mFill);
        c.drawRoundRect(cx - arm, cy - halfThick, cx + arm, cy + halfThick, 0.14f * mU, 0.14f * mU, mFill);
        mFill.setColor(alpha(0xB4, op) | 0x000C1017);
        c.drawCircle(cx, cy, halfThick * 0.56f, mFill);
    }

    private void caption(Canvas c, String s, float x, float y, float op) {
        if (!mShowLabels || s.isEmpty()) return;
        mSubText.setTextSize(0.185f * mU);
        mSubText.setColor(alpha(0xCC, op) | 0x00000000);
        c.drawText(s, x + 1f, y + 1.2f, mSubText);
        mSubText.setColor(alpha(0xDD, op) | 0x00CBD5E1);
        c.drawText(s, x, y, mSubText);
    }

    private void drawPill(Canvas c, RectF r, String text, boolean down, float op) {
        float rad = r.height() * 0.5f;
        mFill.setColor(alpha(down ? 0xE6 : 0x8A, op) | (down ? 0x00263B1D : 0x000C1119));
        c.drawRoundRect(r, rad, rad, mFill);
        mLine.setColor(alpha(down ? 0xFF : 0x76, op) | (down ? 0x007AC943 : 0x0094A3B8));
        c.drawRoundRect(r, rad, rad, mLine);
        mText.setTextSize(0.205f * mU);
        mText.setColor(alpha(down ? 0xFF : 0xDE, op) | 0x00F8FAFC);
        c.drawText(text, r.centerX(), r.centerY() - (mText.descent() + mText.ascent()) * 0.5f, mText);
    }

    private void drawKey(Canvas c, Btn b, boolean down, float op) {
        RectF r = b.rect;
        if (b.shape == SHAPE_DPAD) {
            float rad = 0.14f * mU;
            if (down) {
                mFill.setColor(alpha(0xDC, op) | 0x007AC943);
                c.drawRoundRect(r, rad, rad, mFill);
            }
            mText.setTextSize(0.27f * mU);
            mText.setColor(alpha(down ? 0xFF : 0xD8, op) | (down ? 0x000B0F16 : 0x00CBD5E1));
            c.drawText(b.glyph, r.centerX(), r.centerY() - (mText.descent() + mText.ascent()) * 0.5f, mText);
            return;
        }
        boolean isTrigger = (b.id == LT || b.id == RT);
        float radius = (b.shape == SHAPE_SMALL) ? r.width() * 0.5f : (isTrigger ? 0.24f * mU : 0.18f * mU);
        // Subtle drop backing for crisp separation over bright skateparks
        mFill.setColor(alpha(0x4A, op) | 0x00000000);
        c.drawRoundRect(r.left, r.top + 2f, r.right, r.bottom + 2.5f, radius, radius, mFill);

        mFill.setColor(alpha(down ? 0xE8 : 0x92, op) | (down ? 0x0024381A : 0x000E131B));
        c.drawRoundRect(r, radius, radius, mFill);
        // Top highlight strip on shoulders
        if (b.shape == SHAPE_KEY) {
            mFill.setColor(alpha(down ? 0xEE : 0x38, op) | (down ? 0x007AC943 : 0x00FFFFFF));
            float inset = r.width() * 0.18f;
            float barH = Math.max(2f, r.height() * 0.09f);
            c.drawRoundRect(r.left + inset, r.top + 2f, r.right - inset, r.top + 2f + barH, barH, barH, mFill);
        }
        mLine.setColor(alpha(down ? 0xFF : 0x8A, op) | (down ? 0x007AC943 : 0x0094A3B8));
        c.drawRoundRect(r, radius, radius, mLine);
        mText.setTextSize(b.glyph.length() > 2 ? 0.23f * mU : 0.27f * mU);
        mText.setColor(alpha(down ? 0xFF : 0xEC, op) | 0x00F8FAFC);
        c.drawText(b.glyph, r.centerX(), r.centerY() - (mText.descent() + mText.ascent()) * 0.5f, mText);
        caption(c, b.label, r.centerX(), r.bottom + 0.25f * mU, op);
    }

    private void drawFace(Canvas c, Btn b, boolean down, float op) {
        RectF r = b.rect;
        float cx = r.centerX(), cy = r.centerY(), rad = r.width() * 0.5f;
        int rgb = faceRgb(b.id);
        // Outer dark bezel shadow
        mFill.setColor(alpha(0x66, op) | 0x00000000);
        c.drawCircle(cx, cy + 2f, rad * 1.07f, mFill);
        // Base dome
        mFill.setColor(alpha(down ? 0xF0 : 0x9C, op) | (down ? rgb : 0x0010151E));
        c.drawCircle(cx, cy, rad, mFill);
        // Subtle inner color tint when idle
        if (!down) {
            mFill.setColor(alpha(0x2E, op) | rgb);
            c.drawCircle(cx, cy, rad * 0.88f, mFill);
        }
        // Top specular glass crescent (gives console jewel feel, zero blur)
        mFill.setColor(alpha(down ? 0x48 : 0x26, op) | 0x00FFFFFF);
        c.drawCircle(cx, cy - rad * 0.24f, rad * 0.56f, mFill);
        // Rim
        mLine.setColor(alpha(down ? 0xFF : 0xDC, op) | (down ? 0x00FFFFFF : rgb));
        c.drawCircle(cx, cy, rad, mLine);
        // Crisp glyph
        mText.setTextSize(rad * 0.96f);
        mText.setColor(alpha(0xFF, op) | (down ? 0x000A0D12 : rgb));
        if (!down) {
            mText.setColor(alpha(0xFF, op) | 0x00F8FAFC);
        }
        c.drawText(b.glyph, cx, cy - (mText.descent() + mText.ascent()) * 0.5f, mText);
        caption(c, b.label, cx, r.bottom + 0.24f * mU, op);
    }

    private void drawStick(Canvas c, float cx, float cy, float r, float vx, float vy,
                           boolean down, String label, boolean flickCrosshair, float op) {
        // Outer bezel ring
        mFill.setColor(alpha(0x62, op) | 0x00080C12);
        c.drawCircle(cx, cy, r, mFill);
        // Inner recessed dish
        mFill.setColor(alpha(0x3E, op) | 0x00000000);
        c.drawCircle(cx, cy, r * 0.82f, mFill);

        int ringRgb = flickCrosshair ? 0x007AC943 : 0x0094A3B8;
        mLine.setColor(alpha(down ? 0xEE : 0x82, op) | ringRgb);
        c.drawCircle(cx, cy, r, mLine);

        if (flickCrosshair) {
            // 8-way compass tick marks around Flick-It rim for accurate flip/ollie angles
            mLine.setColor(alpha(0x88, op) | 0x007AC943);
            for (int k = 0; k < 8; ++k) {
                double ang = k * (Math.PI * 0.25);
                float cos = (float) Math.cos(ang), sin = (float) Math.sin(ang);
                float r0 = (k % 2 == 0) ? r * 0.78f : r * 0.86f;
                c.drawLine(cx + cos * r0, cy + sin * r0, cx + cos * r, cy + sin * r, mLine);
            }
            mLine.setColor(alpha(0x34, op) | 0x007AC943);
            c.drawLine(cx - r * 0.55f, cy, cx + r * 0.55f, cy, mLine);
            c.drawLine(cx, cy - r * 0.55f, cx, cy + r * 0.55f, mLine);
        } else {
            mLine.setColor(alpha(0x32, op) | 0x00CBD5E1);
            c.drawCircle(cx, cy, r * 0.54f, mLine);
        }

        float kx = cx + vx * r * 0.58f;
        float ky = cy + vy * r * 0.58f;
        if (down && (vx * vx + vy * vy) > 0.02f) {
            mLine.setColor(alpha(0xCC, op) | 0x007AC943);
            c.drawLine(cx, cy, kx, ky, mLine);
        }
        float kr = r * 0.37f;
        // Thumb cap shadow
        mFill.setColor(alpha(0x64, op) | 0x00000000);
        c.drawCircle(kx, ky + 2.5f, kr * 1.03f, mFill);
        // Thumb cap body
        mFill.setColor(alpha(down ? 0xE6 : 0x90, op) | (down ? 0x007AC943 : 0x001E2633));
        c.drawCircle(kx, ky, kr, mFill);
        // Concentric thumb grip ring
        mLine.setColor(alpha(down ? 0xCC : 0x52, op) | (down ? 0x00FFFFFF : 0x00CBD5E1));
        c.drawCircle(kx, ky, kr * 0.62f, mLine);
        // Cap rim
        mLine.setColor(alpha(down ? 0xFF : 0xB8, op) | (down ? 0x00FFFFFF : ringRgb));
        c.drawCircle(kx, ky, kr, mLine);

        caption(c, label, cx, cy + r + 0.25f * mU, op);
    }
}
