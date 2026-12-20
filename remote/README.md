# Phone remote (PC server + QR overlay)

Lost the remote? Scan the QR code on the projector's home screen with your phone camera and use the browser as a full remote.

```
[Phone browser] --HTTP :8090--> [PC remote_server.py] --ADB :5555--> [Smart_Projector]
                                        |
[Projector home top-right QR] ---------+ (overlay APK: com.sentominh.qrremote)
```

## 1. Start the remote server on the PC

**Easiest — `start-remote.bat`:** double-click it, type the **projector IP address** when asked
(the IP is saved to `config.json`, ADB is auto-detected, then the server starts and prints the
phone URL). Or run the full **`..\setup.bat`** once — it installs everything and starts this
server for you (plus a logon auto-start shortcut).

Manual way — edit `config.json` (or set `ADB_DEVICE` / `ADB_PATH` environment variables):

```json
{
  "adb_path": "C:\\path\\to\\adb.exe",
  "device": "192.168.1.50:5555",
  "port": 8090
}
```

Then run `python remote_server.py`.
It prints `http://<PC-IP>:8090` — open that on the phone (same Wi-Fi/LAN as the PC).
Keep the window open (or use the logon auto-start below).

## 2. What the phone page can do

- **D-pad** (hold to repeat), **OK**, **Back**, **Home**, **Recents**, **Menu**, **Info**
- **Power** (tap = KEYCODE_POWER, hold 0.65 s = long-press power menu)
- **Volume + / − / Mute**, media Previous / Play-Pause / Next
- **App shortcuts**: Projectivy, SmartTube, YouTube TV, Netflix, Disney+, Prime Video, VLC, Moonlight, Aurora Store, Chrome, OEM Settings, Stock Settings
- **Type text** into the focused field on the projector (`input text`, ASCII letters/digits + simple punctuation)
- **Open a link** in Chrome

API (used by `index.html`):

| Endpoint | Body (JSON or form) | Action |
|---|---|---|
| `POST /api/key` | `{"key":"HOME"}` (`UP DOWN LEFT RIGHT OK BACK HOME MENU RECENTS VOL_UP VOL_DOWN MUTE POWER PLAY_PAUSE NEXT PREV STOP INFO ...`, `"long":1` for long-press) | `input keyevent` |
| `POST /api/app` | `{"name":"smarttube"}` or `{"pkg":"..."}` | `monkey -p <pkg>` |
| `POST /api/text` | `{"text":"hello world"}` | `input text` |
| `POST /api/url` | `{"url":"https://..."}` | `am start -a VIEW -d <url>` |
| `GET /api/status` | – | `{ok:true}` if ADB is connected (auto-runs `adb connect`) |
| `GET /api/apps` | – | shortcut map |

Notes:
- The server runs `adb connect <device>` automatically when a POST arrives while the projector is disconnected (e.g., after a reboot).
- Every action and error is appended to `remote.log`.

## 3. QR code on the projector home screen

The **`qr-app/`** folder contains a tiny Android app (`com.sentominh.qrremote`, "Phone Remote QR"):

- an **AccessibilityService** (`HomeWatcherService`) watches window changes; when the
  Projectivy launcher (`com.spocky.projengmenu`) is in front it adds a small QR overlay
  (`TYPE_APPLICATION_OVERLAY`) at the **top-right**; when any other app opens it removes it;
- the overlay is non-focusable and non-touchable, so it never blocks the home screen;
- it comes back automatically after reboots/app switches because the accessibility
  service is re-bound by the system.

### Build

1. Set your PC remote URL in `qr-app/java/com/sentominh/qrremote/RemoteConfig.java`.
2. Create `qr-app/res/drawable-nodpi/qr.png` encoding the same URL, e.g.:

```powershell
python -m pip install "qrcode[pil]"
python -c "import qrcode; qrcode.make('http://192.168.1.2:8090/', box_size=12, border=2).save(r'qr-app\res\drawable-nodpi\qr.png')"
```

3. Install JDK 17+ and Android build-tools + a platform `android.jar` (no Gradle needed).
   Then run `build.ps1` with your paths (edit the two default parameters at the top):

```powershell
powershell -ExecutionPolicy Bypass -File qr-app\build.ps1
# -> qr-app\out\PhoneRemoteQR.apk
```

The build runs: `aapt2 compile/link` → `javac` → `d8` → add `classes.dex` → `zipalign` →
`apksigner` (debug keystore generated on first build).

### Install & enable with ADB

```bash
adb connect <projector-ip>:5555
adb install -r qr-app/out/PhoneRemoteQR.apk

# allow the overlay (SYSTEM_ALERT_WINDOW appop)
adb shell appops set com.sentominh.qrremote SYSTEM_ALERT_WINDOW allow

# enable the accessibility service together with Projectivy's own service
adb shell settings put secure enabled_accessibility_services \
  com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService:com.sentominh.qrremote/com.sentominh.qrremote.HomeWatcherService
adb shell settings put secure accessibility_enabled 1
```

If you reinstall the APK and the QR does not appear, toggle the setting off and on again
(or clear the service entry and re-set the full string) so the system re-binds the service.

Test: press **Home** → QR appears top-right (`dumpsys window windows | grep qrremote`);
open an app → QR disappears; **Home** → QR returns.

### Auto-start the remote server on Windows logon

Create `%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup\ProjectorRemoteServer.vbs`:

```vbscript
Set sh = CreateObject("WScript.Shell")
sh.Run """pythonw.exe"" ""C:\path\to\remote\remote_server.py""", 0, False
```
