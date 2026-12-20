package com.sentominh.qrremote;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Accessibility service:
 *  - QR overlay: when the Projectivy launcher is in front, draws the phone-remote QR code
 *    (http://<current projector-ip>:8090/, served by this app) in the top-right corner;
 *    removes it in every other app. Re-renders automatically when the Wi-Fi / IP changes
 *    (new location, hotspot, DHCP renewal) and shows a "No Wi-Fi" card while offline.
 *  - Live context: forwards foreground app changes and (throttled) window-content scans to
 *    ContextState, which exposes text fields and dialog buttons to the phone remote.
 *  - Makes sure the direct remote HTTP server is running.
 */
public class HomeWatcherService extends AccessibilityService {
    private static final String TAG = "ProjRemote";
    private static final String HOME_PKG = "com.spocky.projengmenu";
    private static final String PREFS = "qr";
    private static final String KEY_LAST = "last_pkg";

    private static volatile HomeWatcherService sInstance;

    private WindowManager wm;
    private FrameLayout overlay;
    private String overlayUrl;
    private NetMonitor netMonitor;
    private SharedPreferences prefs;
    private Handler handler;
    private final Runnable scanRunnable = this::runScan;

    private void runScan() {
        try {
            ContextState.scan(this);
        } catch (Exception e) {
            Log.e(TAG, "context scan failed", e);
        }
    }

    public static HomeWatcherService getInstance() {
        return sInstance;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        sInstance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        handler = new Handler(Looper.getMainLooper());
        RemoteServerManager.start(getApplicationContext());
        Log.i(TAG, "accessibility service connected, url=" + NetInfo.remoteUrl(this));
        if (netMonitor == null) {
            netMonitor = new NetMonitor(this, this::refreshOverlay);
            netMonitor.start();
        }
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                Set<String> imes = new HashSet<>();
                for (InputMethodInfo info : imm.getInputMethodList()) {
                    if (info != null && info.getPackageName() != null) imes.add(info.getPackageName());
                }
                ContextState.setImePackages(imes);
            }
        } catch (Throwable t) {
            Log.w(TAG, "could not list input methods", t);
        }
        String lastPkg = prefs.getString(KEY_LAST, "");
        if (!lastPkg.isEmpty() && !lastPkg.equals(getPackageName()) && !ContextState.isImeWindow(lastPkg, "")) {
            ContextState.setForeground(lastPkg, "");
        }
        if (HOME_PKG.equals(lastPkg)) {
            attach();
        }
        scheduleScan();
    }

    private void scheduleScan() {
        if (handler == null) handler = new Handler(Looper.getMainLooper());
        handler.removeCallbacks(scanRunnable);
        handler.postDelayed(scanRunnable, 220);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        int type = event.getEventType();
        CharSequence pkgCs = event.getPackageName();
        String p = pkgCs == null ? "" : pkgCs.toString();

        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            String cls = event.getClassName() == null ? "" : event.getClassName().toString();
            // Soft keyboards (IME) open/close on top of apps: never treat them as the foreground app.
            if (ContextState.isImeWindow(p, cls)) {
                scheduleScan();
                return;
            }
            // ignore our own windows for both QR and foreground context
            if (!p.isEmpty() && !p.equals(getPackageName())) {
                if (!p.equals("com.android.systemui")) {
                    ContextState.setForeground(p, cls);
                }
                if (prefs == null) prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
                if (!p.equals("com.android.systemui")) {
                    prefs.edit().putString(KEY_LAST, p).apply();
                    if (HOME_PKG.equals(p)) {
                        RemoteServerManager.start(getApplicationContext());
                        attach();
                    } else {
                        detach();
                    }
                }
            }
            scheduleScan();
        } else if (type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            if (!p.equals(getPackageName())) scheduleScan();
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
        if (wm == null) return;
        String url = NetInfo.remoteUrl(this);
        int pad = dp(5);
        int qrSize = dp(126);

        FrameLayout box = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(dp(10));
        box.setBackground(bg);
        box.setPadding(pad, pad, pad, pad);

        int width;
        int height;
        if (!url.isEmpty()) {
            Bitmap qr = makeQr(url, 480);
            ImageView iv = new ImageView(this);
            if (qr != null) {
                iv.setImageBitmap(qr);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            }
            box.addView(iv, new FrameLayout.LayoutParams(qrSize, qrSize));
            width = qrSize + pad * 2;
            height = qrSize + pad * 2;
        } else {
            TextView tv = new TextView(this);
            tv.setText("No Wi-Fi\nConnect to a network");
            tv.setTextColor(Color.BLACK);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            tv.setGravity(Gravity.CENTER);
            int w = dp(140);
            int h = dp(74);
            box.addView(tv, new FrameLayout.LayoutParams(w, h));
            width = w + pad * 2;
            height = h + pad * 2;
        }

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                width, height, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.x = dp(8);
        lp.y = dp(78);
        try {
            wm.addView(box, lp);
            overlay = box;
            overlayUrl = url;
            Log.i(TAG, url.isEmpty() ? "overlay attached (no network)" : "overlay attached url=" + url);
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
        overlayUrl = null;
        Log.i(TAG, "overlay detached");
    }

    /** Re-render the QR overlay when Wi-Fi / IP changes while the home screen is showing. */
    private void refreshOverlay() {
        if (overlay == null) return;
        String url = NetInfo.remoteUrl(this);
        if (url.equals(overlayUrl)) return;
        Log.i(TAG, "network changed: overlay '" + overlayUrl + "' -> '" + url + "'");
        detach();
        attach();
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        if (sInstance == this) sInstance = null;
        if (netMonitor != null) {
            netMonitor.stop();
            netMonitor = null;
        }
        if (handler != null) handler.removeCallbacks(scanRunnable);
        detach();
        super.onDestroy();
    }
}
