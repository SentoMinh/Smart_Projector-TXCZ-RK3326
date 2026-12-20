package com.sentominh.qrremote;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.ImageView;

/**
 * Accessibility service that watches foreground window changes.
 * When the Projectivy launcher is in front it draws the phone-remote QR code in the
 * top-right corner (TYPE_APPLICATION_OVERLAY); when any other app opens it removes it.
 * The last foreground package is persisted so that if the system rebinds this service
 * while the home screen is already showing, the QR overlay is restored immediately.
 */
public class HomeWatcherService extends AccessibilityService {
    private static final String TAG = "QrOverlay";
    private static final String HOME_PKG = "com.spocky.projengmenu";
    private static final String PREFS = "qr";
    private static final String KEY_LAST = "last_pkg";

    private WindowManager wm;
    private View overlay;
    private SharedPreferences prefs;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        Log.i(TAG, "service connected");
        if (HOME_PKG.equals(prefs.getString(KEY_LAST, ""))) {
            attach();
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;
        String p = pkg.toString();
        // ignore our own window and system transient windows (volume slider, toasts...)
        if (p.equals(getPackageName()) || p.equals("com.android.systemui")) return;
        if (prefs == null) prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        prefs.edit().putString(KEY_LAST, p).apply();
        if (HOME_PKG.equals(p)) {
            attach();
        } else {
            detach();
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void attach() {
        if (overlay != null) return;
        if (wm == null) wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.qr);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = dp(6);
        iv.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(dp(10));
        iv.setBackground(bg);

        int size = dp(126);
        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                size, size, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.x = dp(8);
        lp.y = dp(78);
        try {
            wm.addView(iv, lp);
            overlay = iv;
            Log.i(TAG, "overlay attached");
        } catch (Exception e) {
            Log.e(TAG, "addView failed", e);
        }
    }

    private void detach() {
        if (overlay == null) return;
        try {
            wm.removeView(overlay);
        } catch (Exception e) {
            Log.e(TAG, "removeView failed", e);
        }
        overlay = null;
        Log.i(TAG, "overlay detached");
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        detach();
        super.onDestroy();
    }
}
