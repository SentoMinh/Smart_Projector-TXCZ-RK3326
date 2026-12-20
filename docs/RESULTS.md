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
