# Debloat & system tuning (all reversible)

No system partition was modified and no firmware was flashed. Everything here uses
`pm disable-user --user 0 <package>` (or `settings put ...`) and can be undone with
`pm enable <package>`.

Ready-made script: `scripts/debloat.ps1` (see usage at the top of the file).

```powershell
# list current state
powershell -ExecutionPolicy Bypass -File .\scripts\debloat.ps1 -Batch list

# apply batches
powershell -ExecutionPolicy Bypass -File .\scripts\debloat.ps1 -Batch 1
powershell -ExecutionPolicy Bypass -File .\scripts\debloat.ps1 -Batch print
powershell -ExecutionPolicy Bypass -File .\scripts\debloat.ps1 -Batch 2
powershell -ExecutionPolicy Bypass -File .\scripts\debloat.ps1 -Batch launcher

# undo everything
powershell -ExecutionPolicy Bypass -File .\scripts\debloat.ps1 -Batch restore
```

Or raw ADB:

```bash
adb shell pm disable-user --user 0 com.txcz.update     # disable one
adb shell pm enable com.txcz.update                    # restore one
adb shell pm list packages -d                          # list disabled packages
adb shell cmd package install-existing --user 0 <pkg>  # if it was uninstalled for user 0
```

## Batch 1 — OTA updaters + factory test tools (safe)

| Package | App label | Notes |
|---|---|---|
| `com.sszztxr.oott` | System Upgrade | OTA splash, runs as system UID (1000) |
| `com.txcz.update` | System Update | FotaUpdate 5.28 (Firebase) |
| `android.rockchip.update.service` | System Update | Rockchip updater 1.8.2 |
| `com.rockchip.devicetest` | DeviceTest | Factory hardware test |
| `com.cghs.stresstest` | Stresstest for rockchip | Factory stress test |
| `com.shzhtxcz.txcz.test` | txcz_produce | Factory test receiver |
| `com.android.egg` | Android easter egg | Cosmetic |

## Batch "print" — printing / bookmarks leftovers

`com.android.bips`, `com.android.printspooler`, `com.android.printservice.recommendation`,
`com.android.bookmarkprovider`.

## Batch 2 — OEM app stores

| Package | App label | Notes |
|---|---|---|
| `com.sszztxr.app` | AppStore | `txcz_app.apk`, system UID (1000), holds `DELETE_PACKAGES` / `REBOOT` / `RECOVERY` permissions |
| `com.simple.appstore.flymarket` | Flymarket / GetApp | Third-party store in `/oem/bundled_uninstall_back-app/GetApp` |

After this batch, use Google Play Store (already present), Aurora Store, or `adb install`.

## Batch "launcher" — replace the OEM desktop

| Package | App label | Notes |
|---|---|---|
| `com.shzhtxcz.txbox.launcher` | desktop | OEM launcher (`/system/app/txcz_launcher`). Disable only after Projectivy is installed and set as HOME. |

Switching HOME:

```bash
adb shell cmd package set-home-activity --user 0 com.spocky.projengmenu/.ui.home.MainActivity
adb shell settings put secure enabled_accessibility_services com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell settings put secure enabled_notification_listeners com.spocky.projengmenu/com.spocky.projengmenu.services.notification.NotificationListener
adb shell pm disable-user --user 0 com.shzhtxcz.txbox.launcher
```

Why disable the OEM launcher: on this ROM `cmd package set-home-activity` alone did not
survive a reboot — pressing Home showed the Android chooser (`ResolverActivity`).
With the OEM launcher disabled, Projectivy is the only HOME app and opens directly
after reboot. Reverting: `pm enable com.shzhtxcz.txbox.launcher` (and
`set-home-activity ...` to choose again).

## Kept on purpose (do NOT disable)

| Package | Why |
|---|---|
| `com.shzhtxcz.txbox` | System UID service (BT/remote/system glue) |
| `com.bozee.usbdisplay` | QuickShare AirPlay / casting receiver |
| `com.android.tv.settings` | OEM Settings (`TxczSetting.apk`) — projector settings |
| `com.android.vending`, `com.google.android.gms`, `com.google.android.gsf` | Google Play Store + services |
| `com.netflix.mediaclient`, `com.google.android.youtube.tv`, `com.disney.disneyplus`, `com.amazon.avod.thirdpartyclient` | Pre-installed streaming apps |

Note: package names and behaviour differ between TXCZ firmware batches. Dump your own
list before disabling: `adb shell pm list packages -f > packages-baseline.txt`.

## System settings applied

```bash
adb shell settings put global install_non_market_apps 1
adb shell settings put secure install_non_market_apps 1
adb shell settings put global package_verifier_enable 0
adb shell settings put global verifier_verify_adb_installs 0
adb shell settings put global package_verifier_user_consent -1

# snappier UI for 1 GB RAM (0.5x; use 0 to turn animations off completely)
adb shell settings put global window_animation_scale 0.5
adb shell settings put global transition_animation_scale 0.5
adb shell settings put global animator_duration_scale 0.5

# clock / time zone
adb shell settings put global auto_time 1
adb shell settings put global auto_time_zone 1
adb shell settings put system time_12_24 24
adb shell setprop persist.sys.timezone Asia/Ho_Chi_Minh   # use your zone
```

`settings list global/secure/system` baseline dumps were saved before changes.
