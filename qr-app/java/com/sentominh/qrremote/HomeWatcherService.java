package com.sentominh.qrremote;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.ImageView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.EnumMap;
import java.util.Map;

/**
 * Accessibility service that watches foreground window changes.
 * - When the Projectivy launcher is in front it draws the phone-remote QR code in the
 *   top-right corner. The QR encodes http://<projector-ip>:8090/ (served by this app).
 * - When any other app opens it removes the overlay.
 * - Also makes sure the direct remote HTTP server is running.
 */
public class HomeWatcherService extends AccessibilityService {
    private static final String TAG = "ProjRemote";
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
        RemoteServerManager.start(getApplicationContext());
        Log.i(TAG, "accessibility service connected, url=" + NetInfo.remoteUrl());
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
            RemoteServerManager.start(getApplicationContext());
            attach();
        } else {
            detach();
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private Bitmap makeQr(String text, int size) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, 2);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            BitMatrix matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints);
            int w = matrix.getWidth();
            int h = matrix.getHeight();
            int[] px = new int[w * h];
            for (int y = 0; y < h; y++) {
                int off = y * w;
                for (int x = 0; x < w; x++) {
                    px[off + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }
            return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
        } catch (Exception e) {
            Log.e(TAG, "QR generation failed", e);
            return null;
        }
    }

    private void attach() {
        if (overlay != null) return;
        if (wm == null) wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        int pxSize = dp(126);
        Bitmap qr = makeQr(NetInfo.remoteUrl(), 480);
        ImageView iv = new ImageView(this);
        if (qr != null) {
            iv.setImageBitmap(qr);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        }
        int pad = dp(5);
        iv.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(dp(10));
        iv.setBackground(bg);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                pxSize, pxSize, type,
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
            Log.i(TAG, "overlay attached url=" + NetInfo.remoteUrl());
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
