"""Smart_Projector phone remote server.

Serves a mobile-friendly web remote at http://<PC-IP>:8090/ that sends Android key
events and app launches to the projector over ADB.

Usage (on the PC on the same LAN as the projector):
    set ADB_DEVICE=<projector-ip>:5555
    set ADB_PATH=C:\\path\\to\\adb.exe      (optional, default: adb on PATH)
    python remote_server.py [port]          (default port: 8090)
"""
import http.server
import json
import os
import re
import socket
import subprocess
import sys
import time
import urllib.parse

ROOT = os.path.dirname(os.path.abspath(__file__))
CFG = {}
try:
    with open(os.path.join(ROOT, "config.json"), encoding="utf-8-sig") as _f:
        CFG = json.load(_f)
except Exception:
    CFG = {}

PORT = int(sys.argv[1]) if len(sys.argv) > 1 else int(CFG.get("port", 8090))
ADB = os.environ.get("ADB_PATH") or CFG.get("adb_path") or "adb"
DEVICE = os.environ.get("ADB_DEVICE") or CFG.get("device") or ""

KEYS = {
    "UP": 19, "DOWN": 20, "LEFT": 21, "RIGHT": 22, "OK": 23, "CENTER": 23,
    "BACK": 4, "HOME": 3, "MENU": 82, "RECENTS": 187, "APP_SWITCH": 187,
    "VOL_UP": 24, "VOL_DOWN": 25, "MUTE": 164, "POWER": 26,
    "PLAY_PAUSE": 85, "NEXT": 87, "PREV": 88, "STOP": 86,
    "ENTER": 66, "DEL": 67, "SEARCH": 84, "SETTINGS": 176,
    "INFO": 358, "CHANNEL_UP": 166, "CHANNEL_DOWN": 167,
}

APPS = {
    "projectivy": "com.spocky.projengmenu",
    "smarttube": "org.smarttube.stable",
    "youtubetv": "com.google.android.youtube.tv",
    "netflix": "com.netflix.mediaclient",
    "disney": "com.disney.disneyplus",
    "prime": "com.amazon.avod.thirdpartyclient",
    "vlc": "org.videolan.vlc",
    "moonlight": "com.limelight",
    "aurora": "com.aurora.store",
    "chrome": "com.android.chrome",
    "settings": "com.android.tv.settings",
    "activity": "de.szalkowski.activitylauncher",
    "googlesettings": "com.android.settings",
    "quickshare": "com.bozee.usbdisplay",
}


LOG = os.path.join(ROOT, "remote.log")


def log(msg):
    try:
        with open(LOG, "a", encoding="utf-8") as f:
            f.write("%s %s\n" % (time.strftime("%Y-%m-%d %H:%M:%S"), msg))
    except Exception:
        pass


def adb(args, timeout=20, retries=1):
    if not DEVICE:
        return False, "ADB_DEVICE not set"
    for attempt in range(retries + 1):
        try:
            p = subprocess.run([ADB, "-s", DEVICE] + args, capture_output=True, text=True,
                               encoding="utf-8", errors="replace", timeout=timeout)
            out = ((p.stdout or "") + (p.stderr or "")).strip()
            if p.returncode == 0:
                return True, out
            last = out or ("exit code %d" % p.returncode)
        except Exception as e:
            last = str(e)
        if attempt < retries:
            ensure_connected()
            time.sleep(0.5)
    return False, last


def ensure_connected():
    """Try to reconnect if the transport is not ready."""
    ok, out = adb(["get-state"])
    if ok and "device" in out:
        return True
    dbg = os.environ.get("ADB_PATH", "adb")
    try:
        subprocess.run([dbg, "connect", DEVICE], capture_output=True, text=True, timeout=10)
    except Exception:
        pass
    ok, out = adb(["get-state"])
    return ok and "device" in out


def send_key(name, longpress=False):
    code = KEYS.get(name.upper())
    if code is None:
        return False, "unknown key"
    cmd = f"input keyevent {'--longpress ' if longpress else ''}{code}"
    return adb(["shell", cmd])


def launch_app(pkg):
    if not re.fullmatch(r"[A-Za-z0-9_.]+", pkg or ""):
        return False, "bad package"
    # try LEANBACK/LAUNCHER monkey first, then generic
    ok, out = adb(["shell", f"monkey -p {pkg} -c android.intent.category.LEANBACK_LAUNCHER 1"])
    if ok and "No activities found" not in out:
        return True, out
    ok, out = adb(["shell", f"monkey -p {pkg} 1"])
    return ok, out


def send_text(text):
    text = (text or "").strip()
    if not text:
        return False, "empty text"
    safe = re.sub(r"[^A-Za-z0-9 .,_:/@#?&=+\-]", "", text)[:200]
    if not safe:
        return False, "only letters, digits and simple punctuation are supported"
    payload = safe.replace(" ", "%s").replace("'", "")
    return adb(["shell", f"input text {payload}"])


def open_url(url):
    if not re.match(r"^https?://", url or ""):
        return False, "only http(s) URLs"
    if not re.fullmatch(r"[A-Za-z0-9:/?&=._%+\-~#]+", url):
        return False, "URL has unsupported characters"
    return adb(["shell", f"am start -a android.intent.action.VIEW -d '{url}'"])


class Handler(http.server.BaseHTTPRequestHandler):
    server_version = "ProjectorRemote/1.0"

    def log_message(self, fmt, *args):
        print("%s  %s  %s" % (time.strftime("%H:%M:%S"), self.client_address[0], fmt % args), flush=True)

    def _send(self, code, body, ctype="application/json; charset=utf-8"):
        if isinstance(body, str):
            body = body.encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def _json(self, data, code=200):
        self._send(code, json.dumps(data))

    def _params(self):
        parsed = urllib.parse.urlparse(self.path)
        q = urllib.parse.parse_qs(parsed.query)
        params = {k: v[0] for k, v in q.items()}
        if self.command == "POST":
            n = int(self.headers.get("Content-Length", "0") or 0)
            raw = self.rfile.read(n).decode("utf-8", "replace") if n else ""
            ct = self.headers.get("Content-Type", "")
            if "application/json" in ct:
                try:
                    params.update(json.loads(raw or "{}"))
                except Exception:
                    pass
            else:
                params.update({k: v[0] for k, v in urllib.parse.parse_qs(raw).items()})
        return params

    def do_GET(self):
        path = urllib.parse.urlparse(self.path).path
        if path in ("/", "/index.html"):
            try:
                with open(os.path.join(ROOT, "index.html"), "rb") as f:
                    self._send(200, f.read(), "text/html; charset=utf-8")
            except Exception as e:
                self._send(500, "index.html missing: %s" % e, "text/plain")
        elif path == "/api/status":
            ok = ensure_connected()
            self._json({"ok": ok, "device": DEVICE})
        elif path == "/api/apps":
            self._json(APPS)
        else:
            self._send(404, '{"error":"not found"}')

    def do_POST(self):
        path = urllib.parse.urlparse(self.path).path
        p = self._params()
        if not ensure_connected():
            log("POST %s %s -> ADB not connected" % (path, p))
            self._json({"ok": False, "out": "ADB not connected - check the projector and PC network"})
            return
        ok = False
        if path == "/api/key":
            ok, out = send_key(str(p.get("key", "")), str(p.get("long", "0")) in ("1", "true"))
            self._json({"ok": ok, "out": out[:200]})
        elif path == "/api/app":
            pkg = APPS.get(str(p.get("name", "")).lower()) or str(p.get("pkg", ""))
            ok, out = launch_app(pkg)
            self._json({"ok": ok, "out": out[:200]})
        elif path == "/api/text":
            ok, out = send_text(str(p.get("text", "")))
            self._json({"ok": ok, "out": out[:200]})
        elif path == "/api/url":
            ok, out = open_url(str(p.get("url", "")))
            self._json({"ok": ok, "out": out[:200]})
        else:
            self._send(404, '{"error":"not found"}')
            return
        log("POST %s %s -> ok=%s out=%r" % (path, p, ok, out[:120]))


def lan_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        return s.getsockname()[0]
    except Exception:
        return "127.0.0.1"
    finally:
        s.close()


if __name__ == "__main__":
    ip = lan_ip()
    print("=" * 64)
    print(" Smart_Projector remote server")
    print(" Phone controller URL :  http://%s:%d" % (ip, PORT))
    print(" Projector ADB target :  %s" % (DEVICE or "(ADB_DEVICE not set!)"))
    print(" ADB binary           :  %s" % ADB)
    print(" Ctrl+C to stop")
    print("=" * 64)
    srv = http.server.ThreadingHTTPServer(("0.0.0.0", PORT), Handler)
    srv.serve_forever()
