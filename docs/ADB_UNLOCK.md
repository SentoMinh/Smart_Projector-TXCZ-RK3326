# Enabling Developer options & ADB on TXCZ / RK3326 `Smart_Projector`

Tested firmware: `eng.20241220.172930 test-keys`, Android 11.0 (SDK 28), model `Smart_Projector`,
device `rk3326_industry`, OEM TXCZ.

## Method A — vendor Settings path (confirmed on this unit)

Settings → **Other settings** → **More settings** → **Device preferences** → **About**

- Click **Version number / Build number** many times (7–20). On this unit it answers
  *"already a developer"* (developer mode is already on in this eng build).
- Go back and open **Developer options**; enable:
  - **USB debugging**
  - **Network debugging / ADB debugging** if shown separately
- The menu names can differ between firmware versions; other TXCZ builds may use
  `Settings → Other → Developer options` or `Settings → System → Developer options`.

## Method B — stock Android route

If the stock Settings app is reachable (the firmware has `com.android.settings`,
`/system/priv-app/Settings/Settings.apk`, though some pages show
*"This feature is not available on this device"*):

1. Stock Settings → **System → About** (or **About device**)
2. Tap **Build number** 7 times → *"You are now a developer"*
3. Back → **System → Developer options** → enable **USB debugging** / **Wireless debugging**

## Method C — PC helper page opened from the projector's Chrome

Android does not allow USB autorun scripts. Instead, a web page opened in Chrome can
launch hidden Settings screens through clicked `intent://` links (Chrome only follows
them on an actual tap/OK, not when typed in the address bar).

1. On the PC: `cd pc-helper` → run `start-server.bat` (needs Python 3) or `python server.py`.
2. On the projector: open **Chrome** and browse to `http://<PC-IP>:8080`.
3. Press the buttons with the remote:
   - **Open Android TV Settings** — `intent://com.android.tv.settings/#Intent;scheme=android-app;end`
   - **Open TvSettings (explicit)** — `component=com.android.tv.settings/.MainSettings`
   - **Open Developer Options (action)** — `action=android.settings.APPLICATION_DEVELOPMENT_SETTINGS`
   - **Open Developer Options (AOSP class)** — `com.android.settings/.Settings$DevelopmentSettingsDashboardActivity`
   - **Install unknown apps** — `action=android.settings.MANAGE_UNKNOWN_APP_SOURCES`
4. If a Settings page opens, use Method A/B to enable debugging.

The helper page also links to the APKs used in this guide.

## Connecting ADB

This firmware is a `userdebug` build with:

```
ro.build.type=userdebug
ro.debuggable=1
ro.adb.secure=0
service.adb.tcp.port=5555
```

So after enabling debugging:

```bash
adb connect <projector-ip>:5555
adb devices            # <projector-ip>:5555   device
adb shell id           # uid=2000(shell) ...
adb root               # restarts adbd as root on userdebug builds
adb shell id           # uid=0(root) ...
```

- No "Allow USB debugging?" RSA prompt appeared (`ro.adb.secure=0`).
- ADB comes back automatically after a reboot (~10 s after boot) because
  `service.adb.tcp.port=5555` is set and USB debugging stays enabled.
- `adb root` gives a root shell on this userdebug build; after a reboot adbd starts as
  `shell` again until you run `adb root`.

## Troubleshooting from our session

| Symptom | Cause / fix |
|---|---|
| Port 5555 accepts then immediately closes, `adb devices` shows `offline` | `adbd` is not enabled in Android yet. Enable USB debugging (Method A/B/C above). |
| Chrome page says "can't connect" | PC and projector must be on the same LAN; allow TCP 8080 through the PC firewall; check the URL/IP printed by the server window. |
| Tapping an intent button does nothing | Some actions/activities are absent on this ROM. Try the next button; explicit `component=` buttons work best. |
| `uiautomator dump` hangs while a game/stream or dialog is on screen | Use regular ADB commands; avoid `uiautomator` during GPU/streaming surfaces. |
| `screencap` returns an empty file on this ROM | Known quirk of this firmware; not needed for the guide. |
| "There was a problem parsing the package" installing a modern APK | Old package parser (SDK 28). Use older builds, e.g. Activity Launcher **1.9.2** instead of 2.5.1 (target SDK 37), and VLC **armeabi-v7a** instead of x86_64. |
| `INSTALL_FAILED_NO_MATCHING_ABIS` | Device is 32-bit `armeabi-v7a`; download the `armeabi-v7a` APK. Example: F-Droid VLC 3.7.0 APK contained only `lib/x86_64`; the VideoLAN mirror `VLC-Android-3.7.1-armeabi-v7a.apk` works. |
| `adb install` of a 50 MB APK hangs at "Performing Streamed Install" | Push then install on device: `adb push app.apk /data/local/tmp/a.apk` then `adb shell pm install -r /data/local/tmp/a.apk`. |
| OEM installer shows "Action not allowed … contact administrator" when opening an APK on the device | Vendor lockdown. Install via `adb install` / `pm install` instead, or fix package-verifier settings (see `DEBLOAT.md`). |
