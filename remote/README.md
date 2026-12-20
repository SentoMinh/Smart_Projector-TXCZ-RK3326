# Direct phone remote (no PC required)

Lost the remote? The **projector itself serves the phone remote** on
`http://<projector-ip>:8090/`. Scan the QR code shown at the top-right of the Projectivy
home screen with your phone camera (same Wi-Fi) and use the browser as a full remote.
**The PC can be off** — it is only needed to install the app once over ADB.

```
[phone browser] --HTTP :8090--> [Projector Remote app on the projector]
                                  ├─ RemoteHttpServer (assets/index.html + /api/*)
                                  ├─ KeyInjector daemon (uid 2000, local adbd) -> InputManager.injectInputEvent
                                  ├─ LocalAdb (127.0.0.1:5555) for text / media keys / fallbacks
                                  └─ HomeWatcherService (AccessibilityService): QR overlay top-right on home
```

## Install & enable

The prebuilt APK is [`qr-app/PhoneRemoteQR.apk`](../qr-app/PhoneRemoteQR.apk)
(`com.sentominh.qrremote`, ~271 KB). `setup.bat` installs it automatically; manual steps:

```bash
adb connect <projector-ip>:5555
adb install -r qr-app/PhoneRemoteQR.apk

# allow the QR overlay (SYSTEM_ALERT_WINDOW appop)
adb shell appops set com.sentominh.qrremote SYSTEM_ALERT_WINDOW allow

# enable its accessibility service together with Projectivy's service
adb shell settings put secure enabled_accessibility_services \
  com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService:com.sentominh.qrremote/com.sentominh.qrremote.HomeWatcherService
adb shell settings put secure accessibility_enabled 1

# bring the home screen forward once so the QR attaches immediately
adb shell am start -n com.spocky.projengmenu/.ui.home.MainActivity
```

The app starts a foreground service on boot (`RemoteKeeperService` via `BootReceiver`),
so the server and QR come back automatically after reboots. Verified on the test unit:
after reboot the server answers on port 8090 and the QR overlay is on the home screen.

> Why does a normal app have these powers? The projector firmware is a `userdebug` build
> with `ro.adb.secure=0`; `adb` listens on `127.0.0.1:5555` and SELinux is permissive. The
> app connects to the device's own adbd and launches a tiny helper
> (`com.sentominh.qrremote.KeyInjector`) through `app_process` as uid 2000 (shell). That
> helper injects key events via `InputManager.injectInputEvent` — the same path as
> `adb shell input keyevent`, but with a persistent process so key presses are instant
> (~100 ms end-to-end from the phone, including HTTP).

## What the phone page can do

The page (`qr-app/assets/index.html`, `remote/index.html`) was designed with Codex:
touch-first dark glassmorphism UI with inline SVG icons, 56 px+ targets, hold-to-repeat
and haptic/toast feedback.

- **Top row**: Power (tap; hold 650 ms = power menu), Home, Recents
- **D-pad**: Up / Left / OK / Right / Down, Back, Menu, Info
- **Volume**: Vol+, Mute, Vol− · **Media**: Prev, Play/Pause, Next
- **Apps**: Projectivy, SmartTube, YouTube TV, Netflix, Disney+, Prime Video, VLC,
  Moonlight, Aurora Store, Chrome, Settings
- **Type / search** on the projector, **open a link** in Chrome
- **Home background**: pick a picture from the main menu (remote background + projector
  upload, see below)
- **App hubs**: SmartTube hub (Open search / Type to search) and Moonlight hub (Select /
  PC list / Back) replace the text box when those apps are in front

### Adaptive UI — live context from the projector screen

The accessibility service (`canRetrieveWindowContent=true`, events
`typeWindowStateChanged|typeWindowContentChanged`, flags
`flagDefault|flagRetrieveInteractiveWindows|flagReportViewIds`) scans the window tree
(throttled to ~3 scans/sec) and publishes a live context at `GET /api/context`:

```json
{"ok":true,"pkg":"org.smarttube.stable","cls":"...SearchTagsActivity","app":"SmartTube",
 "profile":"media","editable":true,"hint":"cats","dialog":[],"updatedAt":1797795308589}
```

- The phone page polls `/api/context` every 1.2 s and adapts in real time:
  - **Context bar** under the header shows the foreground app / profile tag
    (`Home`, `Search mode`, `Browser`, `Settings`, `System`, `App`) and lights amber when an
    editable text field is detected.
  - **SmartTube hub:** whenever SmartTube is in front the apps grid hides and the text box
    stays at the top as "Search / type in SmartTube", with hub actions **Open search** and
    **Type to search**. SmartTube only shows autocomplete tags while typing — its video
    search starts from the magnifier orb. So sending text from SmartTube's home/player first
    opens its search screen (`SEARCH` key), waits for the editable field, sets the text with
    `ACTION_SET_TEXT` (unicode OK) and then clicks `lb_search_bar_search_orb` (found by view
    id thanks to `flagReportViewIds`). Results appear even with the TV keyboard open;
    `/api/text` replies `{"ok":true,"out":"a11y+search"}`.
  - **Other media apps** (YouTube TV, Netflix, Disney+, Prime Video, VLC): the apps grid
    hides; the text box only appears when an editable field is actually detected (e.g.
    Prime Video's Amazon sign-in field). When there is no text field, `POST /api/text`
    returns `{"ok":false,"out":"No text field on TV …"}` instead of injecting random key
    events through `input text` (which on this ROM could open unrelated OEM dialogs).
  - **Moonlight hub:** replaces the text box with **Select** (OK) and **PC list / Back**
    buttons. Moonlight's prompts (`NO` / `YES`) appear in the "Action on projector" card and
    are clicked via `POST /api/click`. The full-screen stream exposes no accessibility
    nodes, so in-stream control uses the D-pad / OK / Back buttons.
  - **Soft keyboards (IME) are ignored:** window events from the input method
    (`SoftInputWindow`, `com.android.inputmethod.*`, anything in `InputMethodManager`) never
    replace the foreground app, and IME windows are skipped when scanning fields/dialogs —
    with the TV keyboard open the context still reports SmartTube, not `Latin`.
  - **Browser (Chrome):** link field is highlighted (and `/api/context` even reports the
    current address-bar text as `hint`).
  - **Dialogs (`dialog: ["OK"]`, `["Allow","Deny"]` ...):** a prominent **"Action on
    projector"** card appears above the remote with one big button per detected button;
    tapping it performs `ACTION_CLICK` on that exact node via `POST /api/click` — no D-pad
    guessing. Detected for system/permission dialogs (package/system window) and app dialogs
    with two+ strong labels (OK/Cancel, Yes/No, Allow/Deny, Wait/Close app, …).
- Context scanning is also what makes the projector's own dialogs (e.g. the long-press power
  dialog "Do you want to shut down? OK") show up on the phone.

### Moving to another location / changing Wi-Fi

Nothing is hardcoded: `NetInfo` reads the live IP from `ConnectivityManager`
(Wi-Fi/Ethernet networks preferred, active network boosted, VPN/link-local/loopback
excluded, `NetworkInterface` fallback) and `NetMonitor` listens for network changes
(default network + Wi-Fi + Ethernet requests; `onAvailable`, `onLost`,
`onLinkPropertiesChanged`, debounced 350 ms so DHCP has time to hand out the address).
When the projector joins another router, gets a new DHCP lease or reconnects after boot:

- the **QR overlay** on the Projectivy home screen re-renders with the new IP; while
  offline it shows a **"No Wi-Fi — Connect to a network"** card instead of a useless QR.
  If another app is in front, the next return to home draws the up-to-date QR.
- the **`RemoteKeeperService` notification** updates its address (or "Waiting for Wi-Fi /
  network").
- **`MainActivity`** on the projector screen shows the live URL and updates while open.
- **`GET /api/status`** computes `ip` / `url` on every request.

Only the LAN matters — **no internet access is required** (a phone hotspot works too).
The HTTP server binds `0.0.0.0:8090` and the key daemon / local adbd talk over
`127.0.0.1`, so they survive network switches. After connecting the projector to the new
network, rescan the QR with the phone (an old bookmarked IP will no longer answer).
Networks with **AP / client isolation** (guest Wi-Fi, some hotspots and routers) block
device-to-device traffic and cannot be used by any remote.

### Home background picture (Projectivy wallpaper-provider plugin)

The **Home background** button on the main menu opens an image picker. The chosen picture:

- is resized on the phone (max 1600 px JPEG) and kept in `localStorage`, so the remote page
  immediately uses it as its own main-menu background
  (`body.has-home-bg[data-profile="home"]`);
- is uploaded raw to the projector with `POST /api/wallpaper` (max 15 MB). `WallpaperStore`
  downsamples it to ≤2048 px, re-encodes JPEG, saves `home_wallpaper.jpg` in app storage and
  stores version / width / height in prefs. `WallpaperContentProvider` serves it read-only
  at `content://com.sentominh.qrremote.wallpaper/home?v=<version>`.

The same APK registers the official Projectivy wallpaper-provider plugin (API v1):
`WallpaperPluginService` with action `tv.projectivy.plugin.WALLPAPER_PROVIDER`, UUID
`8f2c5a1e-6b4d-4c3a-9e7f-2d1b8a6c4e90`, `updateMode=1`, `apiVersion=1`. After each upload a
broadcast `tv.projectivy.plugin.action.WALLPAPER_PROVIDER_UPDATED` (provider id + reason 2)
asks Projectivy to refresh; the service returns the current picture as a `Wallpaper`
(`IMAGE`, `CROP`). In Projectivy: **Settings → Projectivy settings → Appearance → Wallpaper
→ Launcher wallpaper → 🔌 Projector Remote**.

**Projectivy Premium is required to select custom/plugin wallpaper providers** — the
launcher shows its paywall when "Media file", "Folder" or a plugin provider is selected
(free choices are None, Wikimedia Commons, Dynamic colors, Default wallpaper). This repo
does not bypass that. Without Premium the remote-side background still works and the
picture stays stored on the projector ready for when Premium is active. The plugin needs the
`aidl/` sources and `aidl.exe` from build-tools; `build.ps1` generates `out/aidlgen` before
`javac`.

### Streaming apps already on the unit

Netflix (`com.netflix.mediaclient` 8.108.0), Prime Video (`com.amazon.avod.thirdpartyclient`
3.0.246.15341), Disney+ (`com.disney.disneyplus` 3.9.1), YouTube TV
(`com.google.android.youtube.tv` 2.03.06) and GetApps were already preinstalled in
`/oem/bundled_uninstall_back-app/` — nothing was installed again (no duplicates). Tested:

- **Netflix:** `UIWebViewActivity` → "New version of application found. Do you want to
  update?" dialog (detected as `dialog:["CANCEL","OK"]`) → CANCEL continues to the
  Netflix sign-in screen (`SignupNativeTabletActivity`).
- **Prime Video:** the default `.LauncherActivity` only opens `amazon.com/ax/claim` in
  Chrome; `POST /api/app {"name":"prime"}` now launches
  `com.amazon.avod.client.activity.HomeScreenActivity` directly → `AuthPortalUIActivity`
  (Amazon sign-in inside Prime Video). The email field is editable and `/api/text` fills it.
- **Disney+** (`MainActivity`) and **YouTube TV** (`MainActivity`) start normally.

## API (on the projector, port 8090)

| Endpoint | Body (JSON or form) | Action |
|---|---|---|
| `GET /` | – | remote UI (`assets/index.html`) |
| `GET /api/status` | – | `{"ok":true,"device":"direct","ip":"…","port":8090,"url":"…"}` |
| `POST /api/key` | `{"key":"HOME"}` (names: `UP DOWN LEFT RIGHT OK BACK HOME MENU INFO RECENTS POWER VOL_UP VOL_DOWN MUTE PLAY_PAUSE NEXT PREV STOP SEARCH ENTER DEL NOTIFICATION SETTINGS`, digits `0`-`9`; `"long":1` for long-press) | injects the key via the KeyInjector daemon (fallback: `input keyevent`) |
| `POST /api/app` | `{"name":"smarttube"}` or `{"pkg":"..."}` | `startActivity` of the launch intent (Prime Video is launched via `HomeScreenActivity`, see above); fallback `monkey -p` via local adb |
| `POST /api/text` | `{"text":"hello world"}` | sets the focused/first editable field via accessibility `ACTION_SET_TEXT` (unicode OK). In SmartTube it opens search first if needed and clicks the search orb → `out:"a11y+search"`. Without an editable field it returns `ok:false` (never injects blind `input text`); if a field exists but rejects the text it falls back to `input text` (ASCII) |
| `POST /api/click` | `{"label":"Allow"}` | clicks the visible clickable node with that label/content-desc via `ACTION_CLICK` (exact match first, then contains) |
| `GET /api/context` | – | live foreground app, profile, editable field + hint, detected dialog button labels |
| `POST /api/wallpaper` | raw image bytes (`Content-Type: image/*`, max 15 MB) | saves/resizes the home picture, stores it for the Projectivy provider plugin and notifies it → `{"ok":true,"out":"saved","version":…,"width":…,"height":…,"size":…}` |
| `GET /api/wallpaper` | – | `{"ok":true,"has":false}` or `{"ok":true,"has":true,"uri":"content://…","version":…,"width":…,"height":…,"size":…}` |
| `POST /api/url` | `{"url":"https://..."}` | opens the link (Chrome) |

Key events are injected into `com.android.input` through `InputManager`; this is why
Home/Back/Power work the same as with a real remote, unlike raw `/dev/input` writes
which the system ignored for HOME/BACK on this ROM.

## Build from source (Gradle-free)

Requirements: JDK 17+, Android build-tools (aapt2, aidl, d8, zipalign, apksigner) and a
platform `android.jar` (API 30 works). ZXing core 3.5.3 is downloaded automatically into
`libs/`. `aidl.exe` compiles `aidl/` into `out/aidlgen` (Projectivy wallpaper plugin API).

```powershell
powershell -ExecutionPolicy Bypass -File qr-app\build.ps1 -BuildTools <build-tools dir> -AndroidJar <android.jar>
# -> qr-app\out\PhoneRemoteQR.apk
```

- `HomeWatcherService` builds the QR bitmap at runtime with ZXing from
  `http://<current LAN IP>:8090/` (no hardcoded IP or PNG needed).
- The accessibility service needs `canRetrieveWindowContent=true` for context detection and
  `flagReportViewIds` for clicking SmartTube's search orb by view id. If you update the APK
  and `/api/context` stays empty, `dialog` never appears or SmartTube text lands without
  searching, reboot the projector once so the system binds the new service config (on the
  test unit toggling the service alone was not enough after an in-place `adb install -r`).
- The old `d8` in build-tools r34 crashes (`NullPointerException: String.length()` on
  `<parameter1>`) on anonymous inner classes and generic bridge methods compiled by recent
  JDKs; the Projectivy plugin API classes therefore use top-level raw `Creator` classes.
- JSON `dialog` labels come from clickable/short text nodes matching a curated list (OK,
  Cancel, Yes, No, Allow, Deny, Accept, Decline, Wait, Close app, Try again, Power off,
  Restart, Screenshot, …); system/permission windows accept one match, normal apps need two
  strong matches to avoid false positives.
- The QR overlay is non-focusable and non-touchable; it appears only while Projectivy is
  in front and disappears in other apps.
- `MainActivity` is an info screen (with links to accessibility/overlay settings). Tip:
  don't leave it in the foreground while switching apps on this ROM — the OEM kills the
  outgoing foreground app aggressively; the keeper service restarts with reboot or when
  the accessibility service rebinds.

## Legacy: PC relay server

`remote_server.py` + `start-remote.bat` in this folder are the older PC-relay version of
the same API (phone → PC → ADB). They are kept for reference/troubleshooting but **not
required** — the phone now talks directly to the projector. If you used it before,
remove the `ProjectorRemoteServer.vbs` Startup shortcut; it is no longer needed.
