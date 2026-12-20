package com.sentominh.qrremote;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.util.Log;
import android.view.KeyEvent;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Direct phone remote HTTP server running inside the projector app (port 8090).
 * No PC needed. Key presses are injected straight into the IR input device;
 * text / media keys / fallbacks go through the local adbd (127.0.0.1:5555).
 */
public class RemoteHttpServer extends Thread {
    private static final String TAG = "ProjRemote";
    private final Context ctx;
    private final int port;
    private ServerSocket serverSocket;
    private volatile byte[] indexHtml;

    private static final Map<String, String> APPS = new LinkedHashMap<>();
    private static final Map<String, String> LAUNCH_COMPONENTS = new HashMap<>();
    private static final Map<String, Integer> FALLBACK_KEYS = new HashMap<>();

    static {
        // Bundled apps whose LAUNCHER activity is only a stub / web redirect.
        LAUNCH_COMPONENTS.put("com.amazon.avod.thirdpartyclient",
                "com.amazon.avod.client.activity.HomeScreenActivity");

        APPS.put("projectivy", "com.spocky.projengmenu");
        APPS.put("smarttube", "org.smarttube.stable");
        APPS.put("youtubetv", "com.google.android.youtube.tv");
        APPS.put("netflix", "com.netflix.mediaclient");
        APPS.put("disney", "com.disney.disneyplus");
        APPS.put("prime", "com.amazon.avod.thirdpartyclient");
        APPS.put("vlc", "org.videolan.vlc");
        APPS.put("moonlight", "com.limelight");
        APPS.put("aurora", "com.aurora.store");
        APPS.put("chrome", "com.android.chrome");
        APPS.put("settings", "com.android.tv.settings");
        APPS.put("googlesettings", "com.android.settings");
        APPS.put("activity", "de.szalkowski.activitylauncher");
        APPS.put("quickshare", "com.bozee.usbdisplay");

        FALLBACK_KEYS.put("RECENTS", KeyEvent.KEYCODE_APP_SWITCH);
        FALLBACK_KEYS.put("APP_SWITCH", KeyEvent.KEYCODE_APP_SWITCH);
        FALLBACK_KEYS.put("INFO", KeyEvent.KEYCODE_INFO);
        FALLBACK_KEYS.put("PLAY_PAUSE", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        FALLBACK_KEYS.put("NEXT", KeyEvent.KEYCODE_MEDIA_NEXT);
        FALLBACK_KEYS.put("PREV", KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        FALLBACK_KEYS.put("STOP", KeyEvent.KEYCODE_MEDIA_STOP);
        FALLBACK_KEYS.put("SEARCH", KeyEvent.KEYCODE_SEARCH);
        FALLBACK_KEYS.put("ENTER", KeyEvent.KEYCODE_ENTER);
        FALLBACK_KEYS.put("SETTINGS", KeyEvent.KEYCODE_SETTINGS);
        FALLBACK_KEYS.put("NOTIFICATION", KeyEvent.KEYCODE_NOTIFICATION);
        FALLBACK_KEYS.put("DEL", KeyEvent.KEYCODE_DEL);
    }

    public RemoteHttpServer(Context ctx, int port) {
        super("RemoteHttpServer");
        this.ctx = ctx;
        this.port = port;
    }

    @Override
    public void run() {
        try {
            serverSocket = new ServerSocket();
            serverSocket.setReuseAddress(true);
            serverSocket.bind(new InetSocketAddress(port));
            Log.i(TAG, "HTTP server listening on 0.0.0.0:" + port);
            while (!serverSocket.isClosed()) {
                final Socket client = serverSocket.accept();
                Thread t = new Thread(() -> handle(client), "http-client");
                t.setDaemon(true);
                t.start();
            }
        } catch (Exception e) {
            Log.e(TAG, "HTTP server stopped", e);
        }
    }

    private void handle(Socket sock) {
        try {
            sock.setSoTimeout(15000);
            BufferedInputStream in = new BufferedInputStream(sock.getInputStream());
            OutputStream out = sock.getOutputStream();

            String head = readHead(in);
            if (head == null || head.isEmpty()) return;
            String[] lines = head.split("\r\n");
            String[] requestLine = lines[0].split(" ");
            if (requestLine.length < 2) {
                respond(out, 400, "text/plain", "bad request".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String method = requestLine[0];
            String target = requestLine[1];
            String path = target;
            String query = "";
            int qi = target.indexOf('?');
            if (qi >= 0) {
                path = target.substring(0, qi);
                query = target.substring(qi + 1);
            }
            Map<String, String> headers = new HashMap<>();
            for (int i = 1; i < lines.length; i++) {
                int c = lines[i].indexOf(':');
                if (c > 0) headers.put(lines[i].substring(0, c).trim().toLowerCase(Locale.ROOT),
                        lines[i].substring(c + 1).trim());
            }
            Map<String, String> params = new HashMap<>();
            parseForm(query, params);
            // Raw image upload (phone -> projector home background). Kept outside the small
            // text-body parser below because phone photos can be several megabytes.
            if (method.equals("POST") && path.equals("/api/wallpaper")) {
                String json = handleWallpaper(in, headers);
                respond(out, 200, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
                return;
            }
            String cl = headers.get("content-length");
            if (cl != null) {
                int n = 0;
                try {
                    n = Integer.parseInt(cl.trim());
                } catch (Exception ignored) {
                }
                if (n > 0 && n <= 65536) {
                    byte[] body = readN(in, n);
                    String ct = headers.getOrDefault("content-type", "");
                    String bs = new String(body, StandardCharsets.UTF_8).trim();
                    if (ct.contains("json")) parseFlatJson(bs, params);
                    else parseForm(bs, params);
                }
            }

            if (method.equals("GET")) {
                if (path.equals("/") || path.equals("/index.html")) {
                    byte[] html = loadIndex();
                    respond(out, 200, "text/html; charset=utf-8", html);
                } else if (path.equals("/api/status")) {
                    String json = "{\"ok\":true,\"device\":\"direct\",\"ip\":\"" + jsonEsc(NetInfo.lanIp(ctx))
                            + "\",\"port\":" + port + ",\"url\":\"" + jsonEsc(NetInfo.remoteUrl(ctx)) + "\"}";
                    respond(out, 200, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
                } else if (path.equals("/api/apps")) {
                    respond(out, 200, "application/json; charset=utf-8", appsJson().getBytes(StandardCharsets.UTF_8));
                } else if (path.equals("/api/context")) {
                    respond(out, 200, "application/json; charset=utf-8", ContextState.snapshotJson().getBytes(StandardCharsets.UTF_8));
                } else if (path.equals("/api/wallpaper")) {
                    respond(out, 200, "application/json; charset=utf-8", WallpaperStore.statusJson(ctx).getBytes(StandardCharsets.UTF_8));
                } else {
                    respond(out, 404, "application/json; charset=utf-8", "{\"error\":\"not found\"}".getBytes(StandardCharsets.UTF_8));
                }
                return;
            }

            if (method.equals("POST")) {
                String json;
                if (path.equals("/api/key")) {
                    json = handleKey(params);
                } else if (path.equals("/api/app")) {
                    json = handleApp(params);
                } else if (path.equals("/api/text")) {
                    json = handleText(params);
                } else if (path.equals("/api/url")) {
                    json = handleUrl(params);
                } else if (path.equals("/api/click")) {
                    json = handleClick(params);
                } else {
                    json = "{\"ok\":false,\"out\":\"not found\"}";
                }
                respond(out, 200, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
                return;
            }

            respond(out, 405, "text/plain", "method not allowed".getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            Log.e(TAG, "handle request failed", e);
        } finally {
            try {
                sock.close();
            } catch (Exception ignored) {
            }
        }
    }

    private String handleWallpaper(BufferedInputStream in, Map<String, String> headers) {
        String cl = headers.get("content-length");
        int n = 0;
        try {
            n = Integer.parseInt(cl == null ? "" : cl.trim());
        } catch (Exception ignored) {
        }
        if (n <= 0) return "{\"ok\":false,\"out\":\"empty image upload\"}";
        if (n > WallpaperStore.MAX_UPLOAD_BYTES) {
            return "{\"ok\":false,\"out\":\"image too large (max 15 MB)\"}";
        }
        try {
            byte[] body = readN(in, n);
            if (body == null || body.length < n) return "{\"ok\":false,\"out\":\"upload interrupted\"}";
            return WallpaperStore.save(ctx, body);
        } catch (Throwable t) {
            return "{\"ok\":false,\"out\":\"image upload failed\"}";
        }
    }

    private String handleKey(Map<String, String> params) {
        String key = params.get("key");
        if (key == null) return result(false, "missing key");
        boolean lng = "1".equals(params.get("long")) || "true".equals(params.get("long"));
        String how = injectKey(key, lng);
        if (how != null) return result(true, how);
        return result(false, "key injection failed");
    }

    /** Inject a named key through the KeyInjector daemon. Returns how it was sent or null. */
    private String injectKey(String key, boolean lng) {
        Integer code = KeyInjector.androidKey(key);
        if (code == null) return null;
        return KeyInjector.sendKey(ctx, code, lng);
    }

    private String handleApp(Map<String, String> params) {
        String[] pkgBox = new String[1];
        boolean[] okBox = new boolean[1];
        String[] outBox = new String[1];
        pkgBox[0] = resolvePkg(params);
        outBox[0] = "";
        if (pkgBox[0] == null) return result(false, "unknown app");
        try {
            PackageManager pm = ctx.getPackageManager();
            Intent li = null;
            // Some bundled apps have a stub LAUNCHER activity and a real main screen:
            // Prime Video's .LauncherActivity only opens a claim web page, while
            // HomeScreenActivity starts the real Amazon sign-in / Prime Video UI.
            String component = LAUNCH_COMPONENTS.get(pkgBox[0]);
            if (component != null) {
                li = new Intent().setClassName(pkgBox[0], component);
            }
            if (li == null) li = pm.getLaunchIntentForPackage(pkgBox[0]);
            if (li == null) li = pm.getLeanbackLaunchIntentForPackage(pkgBox[0]);
            if (li != null) {
                li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                ctx.startActivity(li);
                okBox[0] = true;
                outBox[0] = component != null ? "startActivity(component)" : "startActivity";
            }
        } catch (Exception e) {
            outBox[0] = String.valueOf(e.getMessage());
        }
        if (!okBox[0]) {
            String out = LocalAdb.exec("monkey -p " + pkgBox[0] + " 1");
            okBox[0] = out != null && !out.contains("No activities found");
            outBox[0] = out != null ? out.trim() : "launch failed";
        }
        return result(okBox[0], outBox[0]);
    }

    private String resolvePkg(Map<String, String> params) {
        String pkg = params.get("pkg");
        if (pkg == null || pkg.isEmpty()) {
            String name = params.get("name");
            if (name != null) pkg = APPS.get(name.toLowerCase(Locale.ROOT));
        }
        if (pkg == null || !pkg.matches("[A-Za-z0-9_.]+")) return null;
        return pkg;
    }

    private String handleText(Map<String, String> params) {
        String text = params.get("text");
        if (text == null) return result(false, "empty text");
        text = text.trim();
        if (text.isEmpty()) return result(false, "empty text");
        if (text.length() > 200) text = text.substring(0, 200);
        HomeWatcherService svc = HomeWatcherService.getInstance();
        String fg = ContextState.foregroundPkg();
        boolean smarttube = "org.smarttube.stable".equals(fg);
        // SmartTube searches as you type, but only on its Search screen. If the user sends
        // text from the SmartTube home/player, open search (SEARCH key) first, wait for the
        // editable field to appear, then set the text directly with accessibility.
        if (smarttube && !ContextState.hasEditable()) {
            if (injectKey("SEARCH", false) == null) {
                return result(false, "Could not open SmartTube search");
            }
            long deadline = System.currentTimeMillis() + 2500;
            while (System.currentTimeMillis() < deadline) {
                if (ContextState.hasEditable() && "org.smarttube.stable".equals(ContextState.foregroundPkg())) break;
                try {
                    Thread.sleep(80);
                } catch (InterruptedException ignored) {
                }
            }
            if (!ContextState.hasEditable()) return result(false, "SmartTube search did not open");
        }
        // 1) direct accessibility ACTION_SET_TEXT - fast, supports unicode, no keyboard needed
        if (svc != null && ContextState.setText(svc, text)) {
            if (smarttube) {
                // SmartTube only shows autocomplete tags as you type; the real search starts when
                // the search button (magnifier orb) is pressed. Tap it via accessibility so Send
                // always lands on search results instead of leaving the keyboard/suggestions open.
                boolean submitted = false;
                long deadline = System.currentTimeMillis() + 1400;
                while (System.currentTimeMillis() < deadline) {
                    if (ContextState.clickViewId(svc, "lb_search_bar_search_orb")) {
                        submitted = true;
                        break;
                    }
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException ignored) {
                    }
                }
                return result(true, submitted ? "a11y+search" : "a11y");
            }
            return result(true, "a11y");
        }
        // 2) only when a real editable field exists: adb input text fallback (keyboard/focused field).
        // Never inject blind text into an app with no focused field (it would trigger random TV shortcuts).
        if (ContextState.hasEditable()) {
            String safe = text.replaceAll("[^A-Za-z0-9 .,_:/@#?&=+\\-]", "");
            if (safe.isEmpty()) return result(false, "text field rejected text and it has unsupported characters");
            String payload = safe.replace(" ", "%s");
            String out = LocalAdb.exec("input text " + payload);
            return result(out != null, out != null ? "adb" : "adb failed");
        }
        return result(false, "No text field on TV - open a search or input field first");
    }

    private String handleClick(Map<String, String> params) {
        String label = params.get("label");
        if (label == null || label.trim().isEmpty()) return result(false, "missing label");
        HomeWatcherService svc = HomeWatcherService.getInstance();
        if (svc == null) return result(false, "accessibility service not connected");
        boolean ok = ContextState.click(svc, label.trim());
        return result(ok, ok ? "a11y-click" : "button not found");
    }

    private String handleUrl(Map<String, String> params) {
        String url = params.get("url");
        if (url == null) return result(false, "missing url");
        url = url.trim();
        if (!url.matches("https?://[A-Za-z0-9:/?&=._%+\\-~#]+")) return result(false, "only http(s) URLs with basic characters");
        boolean ok = false;
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            ok = true;
        } catch (Exception ignored) {
        }
        if (!ok) {
            String out = LocalAdb.exec("am start -a android.intent.action.VIEW -d '" + url + "'");
            ok = out != null;
        }
        return result(ok, ok ? "ok" : "failed");
    }

    private String appsJson() {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, String> e : APPS.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            sb.append('"').append(e.getKey()).append("\":\"").append(jsonEsc(e.getValue())).append('"');
        }
        return sb.append('}').toString();
    }

    private byte[] loadIndex() {
        if (indexHtml != null) return indexHtml;
        try (InputStream is = ctx.getAssets().open("index.html")) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            indexHtml = bos.toByteArray();
        } catch (Exception e) {
            Log.e(TAG, "cannot load index.html asset", e);
            indexHtml = "<h1>Projector Remote</h1><p>index.html asset missing</p>".getBytes(StandardCharsets.UTF_8);
        }
        return indexHtml;
    }

    // ---------- HTTP helpers ----------

    private static String readHead(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        int state = 0;
        int c;
        while ((c = in.read()) != -1) {
            b.write(c);
            if (c == '\r') state = (state == 0 || state == 2) ? state + 1 : 0;
            else if (c == '\n') state = (state == 1 || state == 3) ? state + 1 : 0;
            else state = 0;
            if (state == 4) break;
            if (b.size() > 16384) break;
        }
        if (b.size() == 0) return null;
        return new String(b.toByteArray(), StandardCharsets.UTF_8);
    }

    private static byte[] readN(InputStream in, int n) throws IOException {
        byte[] buf = new byte[n];
        int off = 0;
        while (off < n) {
            int r = in.read(buf, off, n - off);
            if (r <= 0) break;
            off += r;
        }
        return buf;
    }

    private static void respond(OutputStream out, int code, String contentType, byte[] body) throws IOException {
        String status = code == 200 ? "OK" : code == 400 ? "Bad Request" : code == 404 ? "Not Found" : "Error";
        String hdr = "HTTP/1.1 " + code + " " + status + "\r\n"
                + "Content-Type: " + contentType + "\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Cache-Control: no-store\r\n"
                + "Connection: close\r\n\r\n";
        out.write(hdr.getBytes(StandardCharsets.UTF_8));
        out.write(body);
        out.flush();
    }

    private static void parseForm(String s, Map<String, String> out) {
        if (s == null || s.isEmpty()) return;
        for (String pair : s.split("&")) {
            if (pair.isEmpty()) continue;
            int e = pair.indexOf('=');
            String k = e >= 0 ? pair.substring(0, e) : pair;
            String v = e >= 0 ? pair.substring(e + 1) : "";
            try {
                k = URLDecoder.decode(k, "UTF-8");
                v = URLDecoder.decode(v, "UTF-8");
            } catch (Exception ignored) {
            }
            out.put(k, v);
        }
    }

    private static final Pattern JSON_STR = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern JSON_NUM = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?|true|false)");

    private static void parseFlatJson(String s, Map<String, String> out) {
        Matcher m = JSON_STR.matcher(s);
        while (m.find()) out.put(unescapeJson(m.group(1)), unescapeJson(m.group(2)));
        Matcher n = JSON_NUM.matcher(s);
        while (n.find()) out.put(unescapeJson(n.group(1)), n.group(2));
    }

    private static String unescapeJson(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                switch (n) {
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'u':
                        if (i + 4 < s.length()) {
                            try {
                                sb.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                                i += 4;
                            } catch (Exception e) {
                                sb.append('u');
                            }
                        }
                        break;
                    default: sb.append(n);
                }
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    static String jsonEsc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String result(boolean ok, String out) {
        return "{\"ok\":" + ok + ",\"out\":\"" + jsonEsc(out == null ? "" : out) + "\"}";
    }
}
