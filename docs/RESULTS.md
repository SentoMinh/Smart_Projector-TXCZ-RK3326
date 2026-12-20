# Results (measured 2026-12-21)

Test unit: `Smart_Projector` / `rk3326_industry`, Android 11.0 (SDK 28), 1 GB RAM, 8 GB eMMC,
1024×600, firmware `eng.20241220.172930 test-keys`.

## Apps installed via ADB

| App | Package | Version | ABI / size | Source | Status |
|---|---|---|---|---|---|
| Projectivy Launcher | `com.spocky.projengmenu` | 4.74 (c101) | universal, 11.5 MB | GitHub `spocky/miproja1` | Installed, default HOME, onboarding done |
| SmartTube | `org.smarttube.stable` | 32.99 | armeabi-v7a, 25.7 MB | GitHub `yuliskov/SmartTube` | Installed, opens BrowseActivity |
| Moonlight | `com.limelight` | 12.2 | universal, 11.1 MB | GitHub `moonlight-stream/moonlight-android` | Installed, discovered PC, **paired** as `Project 1GB` |
| VLC for Android | `org.videolan.vlc` | 3.7.1 | armeabi-v7a, 47.1 MB | get.videolan.org (SHA-256 verified) | Installed |
| Aurora Store | `com.aurora.store` | 4.8.6 | 10.0 MB | auroraoss.com latest | Installed |
| Activity Launcher | `de.szalkowski.activitylauncher` | 1.9.2 | 347 KB | GitHub `ActivityLauncher` release 1.9.2 | Installed |
| Developer Tools | `com.roysolberg.android.developertools` | 2.1.2 | 2.3 MB | GitHub `roys/java-android-developertools` | Installed |

Failed attempt: VLC 3.7.0 from the F-Droid repo (`org.videolan.vlc_13070208.apk`) —
`INSTALL_FAILED_NO_MATCHING_ABIS`, the APK only contained `lib/x86_64`.

## Debloat

- 15 packages disabled with `pm disable-user --user 0` (see `DEBLOAT.md`):
  `com.sszztxr.oott`, `com.txcz.update`, `android.rockchip.update.service`,
  `com.rockchip.devicetest`, `com.cghs.stresstest`, `com.shzhtxcz.txcz.test`,
  `com.android.egg`, `com.android.bips`, `com.android.printspooler`,
  `com.android.printservice.recommendation`, `com.android.bookmarkprovider`,
  `com.sszztxr.app`, `com.simple.appstore.flymarket`, `com.shzhtxcz.txbox.launcher`
  (+ `com.android.mtp`, already disabled by the ROM).
- 3rd-party packages installed: 12 (incl. pre-installed Netflix, YouTube TV, Disney+, Prime Video).

## Memory

| State | MemTotal | MemFree | MemAvailable | Notes |
|---|---|---|---|---|
| Baseline (before changes, Chrome open) | 997,564 kB | 45,052 kB | 523,316 kB | `/proc/meminfo`, 622 MB of `/data` used |
| After setup, idle on Projectivy home | 997,564 kB | 153,852 kB | 569,268 kB | `dumpsys meminfo`: total RAM 997,564K, free ~422 MB incl. cache |

`dumpsys meminfo` still labels the state "critical" because the ROM keeps little RAM
free (`Free RAM` was 226,624K right after reboot; `MemAvailable` ≈ 569 MB).
The largest consumer in the session was Chrome (~75 MB PSS) and the Google services
stack (GMS UI + GMS + persistent ≈ 210 MB PSS) — both left enabled on purpose so
CH Play/Netflix keep working.

## Storage

| State | `/data` size | Used | Avail | Use% |
|---|---|---|---|---|
| Baseline | 3.8 GB | 622 MB | 3.1 GB | 17% |
| After all installs | 3.8 GB | 1.1 GB | 2.6 GB | 30% |

## Boot / persistence test

- Rebooted with `adb reboot`.
- `<projector-ip>:5555` reconnected automatically **~10 s after boot**
  (`adb_enabled=1`, `service.adb.tcp.port=5555`, `ro.adb.secure=0`).
- Projectivy Home opened directly (OEM launcher disabled), accessibility service setting
  `com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService`
  persisted.
- All installed apps remained; timezone `Asia/Ho_Chi_Minh` (+07) applied.

## Moonlight / Apollo streaming

- PC side: **Apollo** (Sunshine fork) already installed at `C:\Program Files\Apollo`,
  service `ApolloService` (Automatic, running), web UI `https://localhost:47990`,
  ports 47984/47989/47990/48010; NVENC HEVC encoding available (from `sunshine.log`).
- Projector: Moonlight 12.2 auto-discovered the PC at port 47989.
- Pairing: Moonlight showed a 4-digit PIN; one attempt failed (`Out of order call to
  getservercert`), then PIN entered in Apollo's web UI succeeded → Apollo
  `sunshine_state.json` gained a new client **`Project 1GB`**.
- (Streaming quality/FPS was not measured in this session.)

## Direct phone remote + QR overlay (final revision)

- App `com.sentominh.qrremote` ("Projector Remote", APK 270,876 bytes) now serves the phone
  remote **directly from the projector**: `http://192.168.50.128:8090/` — no PC server or
  Python needed. `GET /api/status` → `{"ok":true,"device":"direct","ip":"192.168.50.128","port":8090,"url":"http://192.168.50.128:8090/"}`.
- UI: 29 KB self-contained page designed with **Codex** (dark glassmorphism, inline SVG
  icons, 56 px+ targets). Codex verified it in Chromium against a mock API (17 keys, 11 app
  shortcuts, hold/repeat gestures, power long-press, text/link forms, status polling,
  five viewport widths).
- Key injection: the app connects to the device's own adbd (`127.0.0.1:5555`,
  `ro.adb.secure=0`) and starts `app_process /system/bin com.sentominh.qrremote.KeyInjector`
  as uid 2000. The persistent helper calls `InputManager.injectInputEvent`: ~107 ms per key
  end-to-end over HTTP (10 keys in 1.07 s), same path as `input keyevent`.
  Raw `/dev/input/event0` writes were tested and rejected: DPAD moved focus in VLC, but
  HOME/BACK/DPAD_CENTER reached WindowManager (`keycode=3/4/23`, `policyFlags=0x22000000`)
  without acting — so evdev injection was dropped.
- Local adbd shell start needs `nohup app_process ... </dev/null >log 2>&1 & sleep 2`;
  without the trailing sleep the adbd pty teardown kills the daemon before it detaches.
- QR overlay: ZXing 3.5.3 generates the QR at runtime from the current LAN IP
  (`http://192.168.50.128:8090/`); drawn top-right only while Projectivy is foreground.
- Reboot test: BOOT_COMPLETED → `RemoteKeeperService` restored the server on :8090 and the
  QR overlay returned on the home screen; the first key request auto-started the helper
  daemon (earlier attempt without `sleep 2` fell back to `input keyevent`).
- Tested: `/api/key` (daemon), `/api/app` (startActivity of SmartTube/VLC/Chrome),
  `/api/text` (`input text`), `/api/url` (opens Chrome) — all OK; overlay hides in apps and
  returns on Home; app process survived app switches while running as background service.
- The projector's platform certificate is not a public AOSP test key
  (SHA-1 `41:79:1C:…`), so a system-UID app was not possible; local-adbd route was used.

## Adaptive phone UI from live projector context (APK, 279,068 bytes)

The accessibility service now has `canRetrieveWindowContent=true`, listens to
`typeWindowStateChanged|typeWindowContentChanged` and (throttled) scans the visible window
tree into `ContextState`, exposed as `GET /api/context`. Measured on the unit:

- Projectivy home: `{"pkg":"com.spocky.projengmenu","app":"Projectivy home","profile":"home","editable":false,"dialog":[]}`.
- SmartTube browse: `profile:"media"`; after `SEARCH` key → class `…SearchTagsActivity`,
  `editable:true`, hint `"Search"`; `POST /api/text {"text":"cats"}` → `{"ok":true,"out":"a11y"}`
  and the context hint updated to `"cats"` (set directly with `ACTION_SET_TEXT`, no adb).
- Chrome: `profile:"browser"`, `editable:true`, hint is the current address-bar text.
- Long-press POWER (`{"key":"POWER","long":1}`): the system power dialog is detected as
  `{"pkg":"android","cls":"android.app.AlertDialog","dialog":["OK"]}`; dismiss with BACK.
- `POST /api/click {"label":"Settings"}` on Projectivy home → `{"ok":true,"out":"a11y-click"}`,
  class changed to `…settings.SettingsActivity`, BACK returned to `MainActivity`.
- Playwright mock-API test of the phone page: media profile → apps grid hidden, search box
  moved above the D-pad, label "Search / type in SmartTube", text POST sent; dialog
  `["Allow","Deny"]` → "Action on projector" card with 2 tappable buttons, tap sends
  `POST /api/click {"label":"Allow"}`; home profile → grid restored, dialog card hidden,
  0 JS errors.
- Install quirk: after `adb install -r` the system kept the old accessibility binding
  (capability `canRetrieveWindowContent` not active, empty context) until the device was
  rebooted. A reboot also proved the new config binds on boot.
- Limits: only apps exposing accessibility nodes are visible (SmartTube, Chrome, dialogs
  work); SurfaceView/canvas-drawn screens (Moonlight stream, some players) expose no nodes —
  those still get app/profile detection but no per-button context.

## Network change / new location (final APK, 283,164 bytes)

- `NetInfo` no longer returns the first interface it finds and never falls back to
  `127.0.0.1`: it scores the live `ConnectivityManager` link properties (Wi-Fi/Ethernet
  transport, active network, private IPv4; VPN/link-local/loopback excluded, `NetworkInterface`
  fallback) and returns `""` when offline. `NetMonitor` registers default + Wi-Fi +
  Ethernet `NetworkCallback`s with a 350 ms debounce so DHCP can finish first.
- Real test on the unit (Wi-Fi toggled off/on while the Projectivy home QR was showing;
  toggle done by a detached on-device script with auto re-enable and reboot fallback):
  - 02:50:43 `svc wifi disable` → 02:50:44 `network changed: overlay
    'http://192.168.50.128:8090/' -> ''`, overlay replaced by the "No Wi-Fi" card; keeper
    logged `network lost, waiting for Wi-Fi`.
  - 02:50:52 `svc wifi enable` → 02:51:00 `network changed: overlay '' ->
    'http://192.168.50.128:8090/'`, QR re-attached; keeper notification updated to the URL.
  - PC HTTP poll was unreachable during the test and answered again ~12 s after disable;
    `/api/status`, `/api/context` (Projectivy home), `/api/key` (HOME through the KeyInjector
    daemon) all worked after reconnecting, and the installed APK was rebuilt from the repo
    build script (283,164 bytes, same signing key).
- This router handed out the same IP again; a new DHCP address goes through the same
  callback and URL comparison, so the QR is re-rendered with the new address.

## Known quirks

- `screencap` on this ROM always returned a 0-byte PNG (`/data/local/tmp/s.png` empty),
  so no screenshots were taken over ADB.
- `uiautomator dump` can hang while a GPU/streaming surface (Moonlight AppView) or a
  system dialog is in front.
- `cmd package set-home-activity` did not survive a reboot until the OEM launcher was
  disabled.
- `com.android.mtp` is disabled by the factory ROM; left as-is.

## Restore checklist

```bash
# re-enable OEM packages
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch restore

# uninstall added apps
adb uninstall com.spocky.projengmenu
adb uninstall org.smarttube.stable
adb uninstall com.limelight
adb uninstall org.videolan.vlc
adb uninstall com.aurora.store
adb uninstall de.szalkowski.activitylauncher
adb uninstall com.roysolberg.android.developertools

# restore animation scales (1.0)
adb shell settings put global window_animation_scale 1.0
adb shell settings put global transition_animation_scale 1.0
adb shell settings put global animator_duration_scale 1.0
```
