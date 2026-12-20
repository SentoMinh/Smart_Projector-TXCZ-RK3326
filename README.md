# Smart_Projector (TXCZ / Rockchip RK3326, Android 11) — Setup, ADB Unlock, Debloat & Streaming Mod

**English** · [Tiếng Việt](README.vi.md) · [Magyar](README.hu.md) · [中文](README.zh.md)

A practical, fully reversible guide to turning a no-name **TXCZ "Smart_Projector"** (Rockchip **RK3326**, Android **11.0 / SDK 28**, **1 GB RAM / 8 GB**, 1024×600) into a fast, clean, streaming-capable Android TV device — tested on firmware **`eng.20241220.172930`** (`userdebug`, `ro.adb.secure=0`).

> Created by **Sento Minh** (2026) · MIT License · every change is reversible, no firmware flashing, no permanent root.

---

## TL;DR

| Step | What we did | Result |
|---|---|---|
| 1 | Opened hidden **Developer options** on the projector (vendor Settings path *Other settings → More settings → Device preferences → About → tap Version number*, or the PC helper page in Chrome) | ADB over Wi-Fi on port **5555** |
| 2 | `adb connect <ip>:5555` from the Windows PC (`adb root` also works) | Full shell, install/uninstall, settings control |
| 3 | Installed a new UI + streaming apps with ADB | **Projectivy Launcher 4.74** (default Home), **SmartTube 32.99**, **Moonlight 12.2**, **VLC 3.7.1**, **Aurora Store 4.8.6**, **Activity Launcher 1.9.2**, **Developer Tools 2.1.2** |
| 4 | Disabled OEM OTA / factory test / OEM stores / OEM launcher with `pm disable-user` (15 packages, reversible) | Less bloat, no accidental OTA, Projectivy stays Home after reboot |
| 5 | Tuned 1 GB RAM device (0.5× animations, no package verifier, time zone, etc.) | Smoother UI, free RAM improved from ~523 MB → **~569 MB** (MemAvailable, idle) |
| 6 | Paired **Moonlight** with **Apollo (Sunshine)** on the PC | PC discovered, paired as `Project 1GB` |
| 7 | Added a **direct phone remote**: QR overlay on the home screen + web remote served **by the projector itself** on port 8090 | Scan with phone camera → D-pad, OK, Back, Home, Power, Volume, app shortcuts, text input — **works with the PC off** |

**Main caveats:** the firmware reports Android 11.0 but its SDK is **28 (Android 9)** and the userspace is **armeabi-v7a only** — use 32-bit/older APKs. Port 5555 was closed until USB debugging was enabled. `cmd package set-home-activity` alone did not survive a reboot; disabling the OEM launcher fixed it. `screencap` returns empty files on this ROM.

---

## One-click setup (Windows)

Double-click **`setup.bat`** in the repo root and type **only the projector IP address** — everything else is automatic:

1. Finds ADB (`platform-tools\adb.exe` next to the repo, on PATH, or downloads Android platform-tools automatically).
2. Runs `adb connect <ip>:5555` and waits until the projector answers (`device`).
3. Saves a baseline (`baseline\`), applies the settings (sideloading allowed, package verifier off, 0.5× animations, 24 h clock, auto time/zone).
4. Installs the apps from `apks\` — any missing APK is downloaded automatically from its official URL; already-installed apps are skipped. It also installs `qr-app\PhoneRemoteQR.apk` (the direct phone remote / QR overlay app).
5. Runs the reversible debloat list, sets **Projectivy** as Home (OEM desktop disabled) and enables the accessibility services.
6. Grants the overlay permission to the remote app; the QR code appears at the projectors's home screen top-right. The remote is served **by the projector** at `http://<projector-ip>:8090/` — no PC server, no Python, PC can be off.

`remote\start-remote.bat` (older PC-relay version) still works as an optional fallback and asks for the projector IP.

Prerequisites: the projector must already have USB debugging enabled (Step 1 below) and the phone on the same Wi-Fi as the projector for the remote.

---

## Hardware & firmware

| Item | Value |
|---|---|
| Model (`ro.product.model`) | `Smart_Projector` |
| Device (`ro.product.device`) | `rk3326_industry` (`ro.txcz.model=rk3326_en_PaoTong`) |
| SoC | **Rockchip RK3326** — 4× ARM Cortex-A35 (ARMv8, 32-bit userspace) |
| GPU | ARM Mali-G31 |
| RAM / Storage | 1 GB (`MemTotal 997,564 kB`) / 8 GB eMMC (`/data` 3.8 GB) |
| Display | 1024×600, density 160 |
| OS | Android **11.0**, `ro.build.version.sdk=28` |
| Build | `11 PI eng.20241220.172930 test-keys`, `rk3326_industry-userdebug`, host `txcz-host2` |
| Security flags | `ro.debuggable=1`, `ro.adb.secure=0`, `service.adb.tcp.port=5555` |
| OEM | **TXCZ** — Shenzhen Tian Xing Chuang Zhan Electronic Co., Ltd. (MAC OUI `CC:F3:05`) |
| Casting | QuickShare (Bozee) `com.bozee.usbdisplay`; AirPlay advertises `QuickShare_xxxx`, `AppleTV3,2`, `AirTunes/211.3` (RTSP 42167, HTTP 38400) |

More details, full port scan and baseline package list: **[`docs/DEVICE_INFO.md`](docs/DEVICE_INFO.md)**

---

## Repository contents

```
Smart_Projector-TXCZ-RK3326/
├─ setup.bat              Windows one-click setup (asks only for the projector IP)
├─ README.md · README.vi.md · README.hu.md · README.zh.md
├─ LICENSE
├─ docs/
│  ├─ DEVICE_INFO.md      hardware, firmware, ports, baseline software
│  ├─ ADB_UNLOCK.md       how to enable Developer options + ADB, troubleshooting
│  ├─ DEBLOAT.md          every disabled package, why, and how to restore
│  ├─ RESULTS.md          measurements, installed versions, restore checklist
│  └─ QNA.md              common questions
├─ pc-helper/
│  ├─ start-server.bat    one-click local web server (Windows, needs Python 3)
│  ├─ server.py           tiny HTTP server, prints the URL to open on the projector
│  └─ site/index.html     helper page with intent:// buttons + app links (by Sento Minh)
├─ remote/
│  ├─ start-remote.bat    launches the phone remote server (port 8090)
│  ├─ remote_server.py    HTTP API -> ADB (key events, app launch, text, URL)
│  ├─ index.html          phone web remote UI (D-pad, power, volume, app shortcuts)
│  └─ README.md           setup, API reference, auto-start on Windows logon
├─ qr-app/
│  ├─ PhoneRemoteQR.apk   prebuilt direct phone remote + QR overlay (install via ADB)
│  ├─ AndroidManifest.xml · java/... · res/... · assets/index.html   app source + Codex-designed UI
│  └─ build.ps1           Gradle-free build (aapt2 + javac + d8 + apksigner + ZXing)
└─ scripts/
   ├─ setup.ps1          payload for setup.bat (apps, debloat, home, remote server)
   ├─ debloat.ps1        batch disable / restore / list (no files in /system touched)
   └─ adb_ui.py          small ADB UI helper (tap / key / dump UI)
```

Third-party APKs are **not** redistributed here; the helper page links to their official sources.

---

## Step 1 — Enable Developer options & ADB

### Vendor path (confirmed on this firmware)
On the projector: **Settings → Other settings → More settings → Device preferences → About** → click **Version number / Build number** repeatedly (7–20 times). On this unit it says *"already a developer"* (eng build). Go back, open **Developer options**, enable **USB debugging** and **Network debugging / ADB debugging** if listed.

Other firmware revisions may differ slightly — also try:
- **Settings → Other settings → Developer options**
- Stock Android: **Settings → System → About → Build number ×7 → System → Developer options → USB debugging / Wireless debugging**

### Or use the PC helper page in Chrome
Android has **no USB autorun**. Instead, a local web page in the projector's Chrome can open hidden Settings screens using **clicked `intent://` links**:

```powershell
cd pc-helper
start-server.bat            # or: python server.py
```
Then open the printed URL (`http://<PC-IP>:8080`) in the projector's **Chrome** and press the buttons:
- **Open Android TV Settings** → `intent://com.android.tv.settings/#Intent;scheme=android-app;end`
- **Open TvSettings (explicit)** → `com.android.tv.settings/.MainSettings`
- **Open Developer Options (action)** → `android.settings.APPLICATION_DEVELOPMENT_SETTINGS`
- **Open Developer Options (AOSP class)** → `com.android.settings/.Settings$DevelopmentSettingsDashboardActivity`
- **Install unknown apps** → `android.settings.MANAGE_UNKNOWN_APP_SOURCES`

Chrome only follows these links when they are **tapped** with the remote (not typed in the address bar). If one does nothing, try the next button.

### Verify ADB
```bash
adb connect <projector-ip>:5555
adb devices            # <projector-ip>:5555   device
adb shell getprop ro.product.model     # Smart_Projector
adb root               # works on this userdebug build
```
ADB reconnects automatically ~10 s after a reboot. Detailed steps & error table: **[`docs/ADB_UNLOCK.md`](docs/ADB_UNLOCK.md)**

---

## Step 2 — Install apps (ADB)

Install from the PC with `adb install -r file.apk`, or for big APKs that hang at *"Performing Streamed Install"*:
```bash
adb push app.apk /data/local/tmp/app.apk
adb shell pm install -r /data/local/tmp/app.apk
adb shell rm /data/local/tmp/app.apk
```

| App | Package | Version | Download (official) |
|---|---|---|---|
| Projectivy Launcher | `com.spocky.projengmenu` | 4.74 | `github.com/spocky/miproja1/releases` |
| SmartTube (*armeabi-v7a*) | `org.smarttube.stable` | 32.99 | `github.com/yuliskov/SmartTube/releases` |
| Moonlight | `com.limelight` | 12.2 | `github.com/moonlight-stream/moonlight-android/releases` |
| VLC (*armeabi-v7a*) | `org.videolan.vlc` | 3.7.1 | `get.videolan.org/vlc-android/3.7.1/VLC-Android-3.7.1-armeabi-v7a.apk` |
| Aurora Store | `com.aurora.store` | 4.8.6 | `auroraoss.com/downloads/AuroraStore/Latest/latest.apk` |
| Activity Launcher | `de.szalkowski.activitylauncher` | **1.9.2** (old build) | `github.com/ActivityLauncher/ActivityLauncher/releases` |
| Developer Tools | `com.roysolberg.android.developertools` | 2.1.2 | `github.com/roys/java-android-developertools` → `misc/release/` |

**ABI warning:** the device is 32-bit `armeabi-v7a` only. The F-Droid VLC 3.7.0 APK (`org.videolan.vlc_13070208.apk`) failed with `INSTALL_FAILED_NO_MATCHING_ABIS` because it only contained `lib/x86_64`; the official `armeabi-v7a` APK works. Activity Launcher 2.5.1 (target SDK 37) fails with *"problem parsing the package"* — use 1.9.2.

---

## Step 3 — Debloat & replace the launcher (reversible)

```powershell
# optional: back up lists first
adb shell pm list packages -f > packages-baseline.txt
adb shell getprop > getprop-baseline.txt

powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch 1        # OTA + factory test tools
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch print    # printing leftovers
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch 2        # OEM AppStore + Flymarket
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch launcher # OEM desktop
```

Disabled packages (all via `pm disable-user --user 0`):

| Batch | Packages | What they are |
|---|---|---|
| 1 | `com.sszztxr.oott`, `com.txcz.update`, `android.rockchip.update.service` | OTA / "System Upgrade" / "System Update" |
| 1 | `com.rockchip.devicetest`, `com.cghs.stresstest`, `com.shzhtxcz.txcz.test`, `com.android.egg` | Factory tests + easter egg |
| print | `com.android.bips`, `com.android.printspooler`, `com.android.printservice.recommendation`, `com.android.bookmarkprovider` | Printing/bookmarks |
| 2 | `com.sszztxr.app`, `com.simple.appstore.flymarket` | OEM "AppStore" (system UID) and Flymarket |
| launcher | `com.shzhtxcz.txbox.launcher` | OEM "desktop" launcher |

**Kept on purpose:** `com.shzhtxcz.txbox` (system service), `com.bozee.usbdisplay` (QuickShare AirPlay), `com.android.tv.settings` (OEM Settings), Google Play/GMS, Netflix, YouTube TV, Disney+, Prime Video.

New Home + permissions:
```bash
adb shell cmd package set-home-activity --user 0 com.spocky.projengmenu/.ui.home.MainActivity
adb shell settings put secure enabled_accessibility_services com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell settings put secure enabled_notification_listeners com.spocky.projengmenu/com.spocky.projengmenu.services.notification.NotificationListener
adb shell pm disable-user --user 0 com.shzhtxcz.txbox.launcher
```
Projectivy onboarding: answer **No** to telemetry, then **Get started**.

System tuning:
```bash
adb shell settings put global install_non_market_apps 1
adb shell settings put secure install_non_market_apps 1
adb shell settings put global package_verifier_enable 0
adb shell settings put global verifier_verify_adb_installs 0
adb shell settings put global package_verifier_user_consent -1
adb shell settings put global window_animation_scale 0.5
adb shell settings put global transition_animation_scale 0.5
adb shell settings put global animator_duration_scale 0.5
adb shell settings put system time_12_24 24
adb shell settings put global auto_time 1
adb shell settings put global auto_time_zone 1
adb shell setprop persist.sys.timezone Asia/Ho_Chi_Minh
```
Full tables, rationale and restore commands: **[`docs/DEBLOAT.md`](docs/DEBLOAT.md)**

---

## Step 4 — Moonlight + Apollo (Sunshine) on the PC

1. On the PC: install/start **Apollo** (a Sunshine fork, `sunshine.exe` + `ApolloService`; web UI `https://localhost:47990`, ports 47984/47989/47990/48010). NVENC HEVC works.
2. On the projector: open **Moonlight** → it auto-discovers the PC → select it → a 4-digit **PIN** appears.
3. On the PC: open `https://localhost:47990/pin`, log in to Apollo, enter the PIN (client name becomes e.g. `Project 1GB`).
4. Pairing done — Moonlight can now launch desktop/apps/games streamed from the PC.

The pair request fails with `Out of order call to getservercert` if the PIN is entered too late/after the dialog was closed — just start pairing again.

---

## Step 5 — Direct phone remote with a QR code on the home screen (no PC needed)

A small app (`com.sentominh.qrremote`, "Projector Remote", [`qr-app/PhoneRemoteQR.apk`](qr-app/PhoneRemoteQR.apk))
runs **on the projector** and shows a **QR code at the top-right of the Projectivy home
screen**. Scan it with your phone camera (same Wi-Fi) → the phone browser opens
`http://<projector-ip>:8090/`, served directly by the projector:

- D-pad (hold to repeat), OK, Back, Home, Recents, Menu, Info
- Power (tap; hold = power menu), Volume +/−, Mute, media Prev/Play/Next
- App shortcuts: Projectivy, SmartTube, YouTube TV, Netflix, Disney+, Prime Video, VLC, Moonlight, Aurora Store, Chrome, Settings
- Type text on the projector, open a link in Chrome

**Adaptive live context:** the phone page polls `/api/context` every 1.2 s and adapts in
real time to what is on the projector screen:
- **Media apps** (SmartTube, YouTube TV, Netflix, Disney+, Prime Video, VLC, Moonlight):
  the apps grid hides and the **search/type box moves to the top**; when an editable field
  is detected (e.g. SmartTube search) the box lights up as "Search / type in SmartTube" and
  text is set with accessibility `ACTION_SET_TEXT` (unicode works, no keyboard relay).
- **Dialogs** (e.g. "Allow / Deny", "OK / Cancel", the power dialog "Do you want to shut
  down? OK"): an **"Action on projector"** card shows big buttons for the detected dialog
  labels; tapping one performs `ACTION_CLICK` on that exact button via `POST /api/click`.
- A **context bar** under the header shows the foreground app + profile (`Home`,
  `Search mode`, `Browser`, `Settings`, `System`, `App`) and an amber dot when a text field
  is ready.

**SmartTube & Moonlight hub (tested on the unit):**
- **SmartTube Send really searches now.** SmartTube only shows autocomplete tags while you
  type; the video search starts from its magnifier button. Sending text from the phone now
  opens SmartTube search when needed (from home or player), sets the text with
  accessibility and taps the search button — results appear even with the TV keyboard open.
  A **SmartTube hub** card adds "Open search" / "Type to search".
- **Moonlight hub:** the text box is replaced by **Select** (OK) and **PC list / Back**
  buttons; Moonlight's prompts (`NO / YES`) appear as big buttons in "Action on projector".
  Soft keyboards (IME) no longer replace the detected app. If streaming stops with
  "Failed to start Desktop (403)", grant **Launch Apps** to the paired client in Apollo's
  web UI → Clients.
- Sending text in an app without a text field is rejected with a message instead of
  injecting random keys.

**Home background from the phone:** the **Home background** button on the main menu lets
you pick a picture. It becomes the remote page's main-menu background immediately and is
uploaded to the projector (`POST /api/wallpaper`) for Projectivy Launcher through its
wallpaper-provider plugin (**"🔌 Projector Remote"** in Settings → Projectivy settings →
Appearance → Wallpaper → Launcher wallpaper). Choosing custom/plugin wallpaper providers
is a **Projectivy Premium** feature; without Premium the remote background still works and
the picture stays ready on the projector.

**Bundled streaming apps:** Netflix, Prime Video, Disney+ and YouTube TV were already
preinstalled on the unit — nothing was duplicated. Netflix runs (CANCEL its "new version"
prompt → sign-in), Prime Video now opens its real sign-in screen instead of the stub claim
page, Disney+ and YouTube TV start normally.

**Moved to another location / different Wi-Fi?** Nothing to reconfigure. The app
re-detects the network automatically: the QR overlay re-renders with the new projector IP
(or shows a "No Wi-Fi" card while offline), the persistent notification updates, and the
HTTP server keeps listening on all interfaces. Only the LAN matters — **no internet
connection is required**. Join the new network on the projector (Settings → Network), then
rescan the QR with the phone. Guest Wi-Fi / AP isolation that blocks device-to-device
traffic still blocks every remote.

**How it works:** the app runs an HTTP server on port 8090 (UI in `qr-app/assets/index.html`,
designed with Codex). A foreground service keeps it alive across reboots (BootReceiver). Key
events go through a tiny helper process started via the projector's own adbd
(`app_process` as uid 2000 → `InputManager.injectInputEvent`), so they behave like real
`input keyevent` presses — including Home/Back/Power — while remaining fast (~100 ms per key).
The QR overlay uses an AccessibilityService + `SYSTEM_ALERT_WINDOW` appop: it appears only
while Projectivy is in front, never blocks touches, and is regenerated at runtime with ZXing
from the projector's current IP. **The PC can be off.**

Quick install (full details + API in [`remote/README.md`](remote/README.md)):

```bash
adb install -r qr-app/PhoneRemoteQR.apk
adb shell appops set com.sentominh.qrremote SYSTEM_ALERT_WINDOW allow
adb shell settings put secure enabled_accessibility_services \
  com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService:com.sentominh.qrremote/com.sentominh.qrremote.HomeWatcherService
adb shell settings put secure accessibility_enabled 1
adb shell am start -n com.spocky.projengmenu/.ui.home.MainActivity
```

`setup.bat` does all of this for you. The older PC-relay server (`remote/remote_server.py`)
is still in the repo as an optional fallback, but is no longer required.

---

## Results

| Metric | Before | After |
|---|---|---|
| Available RAM (`MemAvailable`, idle) | ~523 MB | **~569 MB** |
| MemFree (idle) | 45 MB | ~154 MB |
| `/data` used | 622 MB (17%) | 1.1 GB (30%) |
| Third-party apps | 5 (preinstalled streaming + store) | 12 (6 added + Developer Tools) |
| Disabled OEM packages | 1 (`com.android.mtp`, factory) | 15 |
| ADB after reboot | not available | reconnects in ~10 s |
| Default Home | OEM desktop | Projectivy Launcher |

Details, app versions, timings and restore checklist: **[`docs/RESULTS.md`](docs/RESULTS.md)**

---

## Safety, revert & disclaimer

- No firmware flashing, no partition writes, no permanent root. Everything uses ADB + `pm disable-user` + `settings put` and is reversible (`debloat.ps1 -Batch restore`, `adb uninstall`, animation scale back to 1.0).
- **Never flash firmware from another model/variant** — "HY300/HY320" covers several different SoCs (Allwinner H713/H726, RK3326) and boards.
- Disabling the OEM launcher is reversible: `adb shell pm enable com.shzhtxcz.txbox.launcher`.
- Back up your baseline (`packages-baseline.txt`, `getprop-baseline.txt`, settings dumps) before changing anything.
- Provided as-is, no warranty — you are responsible for your device.

## Credits

**Sento Minh** — author of this project (device setup, testing, scripts, documentation).

Third-party apps and tools belong to their authors: Projectivy Launcher (Spocky), SmartTube (yuliskov), Moonlight (moonlight-stream), VLC (VideoLAN), Aurora Store (AuroraOSS), Activity Launcher (ActivityLauncher), Developer Tools (Roy Solberg), Apollo/Sunshine (LizardByte and contributors).

## Q&A

**Was AI used?** Yes — AI was used as an assistant for research, test automation and drafting the documentation. All steps were performed and verified on the real device.

See **[`docs/QNA.md`](docs/QNA.md)** for more questions (device identity, Developer options paths, 32-bit/ABI issues, parse errors, HOME chooser after reboot, root, undo).
