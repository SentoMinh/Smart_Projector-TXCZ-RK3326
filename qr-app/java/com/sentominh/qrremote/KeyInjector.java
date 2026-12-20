package com.sentominh.qrremote;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputEvent;
import android.view.KeyEvent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Fast key injection for the direct remote.
 *
 * The projector ROM runs adbd as the shell user (uid 2000) with ro.adb.secure=0. Our app
 * connects to the local adbd (127.0.0.1:5555) and starts a tiny persistent helper:
 *
 *     CLASSPATH=<base.apk> app_process /system/bin com.sentominh.qrremote.KeyInjector 8091
 *
 * The helper runs as uid 2000 (same user as `adb shell input ...`), injects KeyEvents via
 * InputManager.injectInputEvent on 127.0.0.1:8091 and is therefore instant (no JVM spawn
 * per key press). If the helper cannot run, we fall back to `input keyevent` over local adb.
 */
public final class KeyInjector {
    private static final String TAG = "ProjRemote";
    private static final int DAEMON_PORT = 8091;
    private static final Map<String, Integer> KEYS = new HashMap<>();

    static {
        KEYS.put("UP", KeyEvent.KEYCODE_DPAD_UP);
        KEYS.put("DOWN", KeyEvent.KEYCODE_DPAD_DOWN);
        KEYS.put("LEFT", KeyEvent.KEYCODE_DPAD_LEFT);
        KEYS.put("RIGHT", KeyEvent.KEYCODE_DPAD_RIGHT);
        KEYS.put("OK", KeyEvent.KEYCODE_DPAD_CENTER);
        KEYS.put("CENTER", KeyEvent.KEYCODE_DPAD_CENTER);
        KEYS.put("BACK", KeyEvent.KEYCODE_BACK);
        KEYS.put("HOME", KeyEvent.KEYCODE_HOME);
        KEYS.put("MENU", KeyEvent.KEYCODE_MENU);
        KEYS.put("INFO", KeyEvent.KEYCODE_INFO);
        KEYS.put("RECENTS", KeyEvent.KEYCODE_APP_SWITCH);
        KEYS.put("APP_SWITCH", KeyEvent.KEYCODE_APP_SWITCH);
        KEYS.put("POWER", KeyEvent.KEYCODE_POWER);
        KEYS.put("VOL_UP", KeyEvent.KEYCODE_VOLUME_UP);
        KEYS.put("VOL_DOWN", KeyEvent.KEYCODE_VOLUME_DOWN);
        KEYS.put("MUTE", KeyEvent.KEYCODE_MUTE);
        KEYS.put("PLAY_PAUSE", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        KEYS.put("NEXT", KeyEvent.KEYCODE_MEDIA_NEXT);
        KEYS.put("PREV", KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        KEYS.put("STOP", KeyEvent.KEYCODE_MEDIA_STOP);
        KEYS.put("SEARCH", KeyEvent.KEYCODE_SEARCH);
        KEYS.put("ENTER", KeyEvent.KEYCODE_ENTER);
        KEYS.put("DEL", KeyEvent.KEYCODE_DEL);
        KEYS.put("NOTIFICATION", KeyEvent.KEYCODE_NOTIFICATION);
        KEYS.put("SETTINGS", KeyEvent.KEYCODE_SETTINGS);
    }

    private KeyInjector() {
    }

    public static Integer androidKey(String name) {
        if (name == null) return null;
        String k = name.toUpperCase(Locale.ROOT);
        Integer code = KEYS.get(k);
        if (code == null && k.length() == 1 && Character.isDigit(k.charAt(0))) {
            code = KeyEvent.KEYCODE_0 + (k.charAt(0) - '0');
        }
        return code;
    }

    // ------------------------------------------------------------------ client side

    private static String daemonCommand(Context ctx) {
        String apk = ctx.getPackageCodePath();
        // "& sleep 2" keeps the adbd pty alive until the daemon has detached; without it
        // the pty teardown can kill the daemon before it finishes starting.
        return "CLASSPATH=" + apk + " nohup app_process /system/bin com.sentominh.qrremote.KeyInjector "
                + DAEMON_PORT + " </dev/null >/data/local/tmp/projinputd.log 2>&1 & sleep 2";
    }

    public static void ensureDaemonAsync(Context ctx) {
        final Context app = ctx.getApplicationContext();
        Thread t = new Thread(() -> {
            if (ping()) return;
            LocalAdb.exec(daemonCommand(app));
            for (int i = 0; i < 12; i++) {
                try {
                    Thread.sleep(250);
                } catch (InterruptedException ignored) {
                }
                if (ping()) {
                    Log.i(TAG, "key daemon started");
                    return;
                }
            }
            Log.w(TAG, "key daemon did not answer");
        }, "key-daemon-start");
        t.setDaemon(true);
        t.start();
    }

    private static boolean ping() {
        String r = talk("ping");
        return "pong".equals(r);
    }

    private static String talk(String line) {
        Socket s = null;
        try {
            s = new Socket();
            s.connect(new InetSocketAddress("127.0.0.1", DAEMON_PORT), 600);
            s.setSoTimeout(2000);
            PrintWriter pw = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            pw.println(line);
            return br.readLine();
        } catch (Exception e) {
            return null;
        } finally {
            if (s != null) {
                try {
                    s.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /** Inject a key by Android key code. Returns "daemon", "adb-keyevent" or null on failure. */
    public static String sendKey(Context ctx, int keyCode, boolean longPress) {
        String cmd = (longPress ? "l " : "k ") + keyCode;
        String r = talk(cmd);
        if ("ok".equals(r)) return "daemon";
        // start daemon (once or after reboot) and retry
        LocalAdb.exec(daemonCommand(ctx));
        for (int i = 0; i < 10; i++) {
            try {
                Thread.sleep(120);
            } catch (InterruptedException ignored) {
            }
            r = talk(cmd);
            if ("ok".equals(r)) {
                Log.i(TAG, "key daemon (re)started");
                return "daemon";
            }
        }
        // slow but reliable fallback: shell `input keyevent`
        String out = LocalAdb.exec("input keyevent " + (longPress ? "--longpress " : "") + keyCode);
        return out != null ? "adb-keyevent" : null;
    }

    // ------------------------------------------------------------------ daemon side
    // Invoked as: app_process /system/bin com.sentominh.qrremote.KeyInjector [port]

    private static Object sInputManager;
    private static Method sInject;

    public static void main(String[] args) {
        int port = DAEMON_PORT;
        try {
            if (args != null && args.length > 0) port = Integer.parseInt(args[0]);
            initInputManager();
        } catch (Throwable t) {
            log("init failed: " + t);
            return;
        }
        try (ServerSocket ss = new ServerSocket()) {
            ss.setReuseAddress(true);
            ss.bind(new InetSocketAddress("127.0.0.1", port));
            log("listening on 127.0.0.1:" + port);
            while (true) {
                Socket c = ss.accept();
                try {
                    handleClient(c);
                } catch (Throwable t) {
                    log("client error: " + t);
                } finally {
                    try {
                        c.close();
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Throwable t) {
            log("server stopped: " + t);
        }
    }

    private static void initInputManager() throws Exception {
        Class<?> imc = Class.forName("android.hardware.input.InputManager");
        Method getInstance = imc.getMethod("getInstance");
        sInputManager = getInstance.invoke(null);
        sInject = imc.getMethod("injectInputEvent", InputEvent.class, int.class);
    }

    private static void handleClient(Socket c) throws Exception {
        c.setSoTimeout(30000);
        BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
        PrintWriter out = new PrintWriter(new OutputStreamWriter(c.getOutputStream(), StandardCharsets.UTF_8), true);
        String line;
        while ((line = in.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) continue;
            if (line.equals("ping")) {
                out.println("pong");
            } else if (line.startsWith("k ") || line.startsWith("l ")) {
                boolean lng = line.charAt(0) == 'l';
                try {
                    int code = Integer.parseInt(line.substring(2).trim());
                    out.println(injectKey(code, lng) ? "ok" : "fail");
                } catch (Exception e) {
                    out.println("fail");
                }
            } else if (line.equals("q")) {
                out.println("ok");
                break;
            } else {
                out.println("fail");
            }
        }
    }

    private static boolean injectKey(int keyCode, boolean longPress) {
        try {
            long downTime = SystemClock.uptimeMillis();
            KeyEvent down = new KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, keyCode, 0);
            inject(down);
            if (longPress) {
                try {
                    Thread.sleep(750);
                } catch (InterruptedException ignored) {
                }
            }
            long upTime = SystemClock.uptimeMillis();
            KeyEvent up = new KeyEvent(downTime, upTime, KeyEvent.ACTION_UP, keyCode, 0);
            inject(up);
            return true;
        } catch (Throwable t) {
            log("inject " + keyCode + " failed: " + t);
            return false;
        }
    }

    private static void inject(InputEvent ev) throws Exception {
        // mode 0 = INJECT_INPUT_EVENT_MODE_ASYNC
        sInject.invoke(sInputManager, ev, 0);
    }

    private static void log(String s) {
        try {
            System.err.println("ProjInput: " + s);
            System.err.flush();
        } catch (Throwable ignored) {
        }
    }
}
