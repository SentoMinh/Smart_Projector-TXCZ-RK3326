# Device & firmware information

Collected on the test unit (personal identifiers replaced with placeholders).

## Hardware / firmware summary

| Item | Value |
|---|---|
| Product model | `Smart_Projector` |
| Vendor model prop | `rockchip` / `rk3326_industry` (`ro.txcz.model=rk3326_en_PaoTong`) |
| SoC | Rockchip **RK3326** — 4x ARM Cortex-A35 (`CPU part 0xd04`, ARMv8 `v8l`) |
| GPU | ARM Mali-G31 (from Moonlight diagnostics) |
| ABI | `armeabi-v7a` only (32-bit userspace) |
| RAM | 1 GB (`MemTotal: 997,564 kB`) |
| Storage | 8 GB eMMC; `/data` partition 3.8 GB |
| Display | Physical 1024×600, density 160 (`persist.sys.hwrotation=90`) |
| Android version | 11.0 (`ro.build.version.release`), API level **28** (`ro.build.version.sdk`) |
| Build ID | `11 PI eng.20241220.172930 test-keys` |
| Build flavour | `rk3326_industry-userdebug`, `ro.build.type=userdebug`, `ro.debuggable=1`, `ro.build.host=txcz-host2` |
| Fingerprint (spoofed) | `google/sailfish/sailfish:9/PQ1A.190105.004/5148680:user/release-keys` |
| ADB | `ro.adb.secure=0`, `service.adb.tcp.port=5555`, `persist.sys.usb.config=mtp,adb` |
| OEM | TXCZ — Shenzhen Tian Xing Chuang Zhan Electronic Co., Ltd. (MAC OUI `CC:F3:05`) |
| OEM packages | `com.shzhtxcz.*`, `com.sszztxr.*`, `com.android.tv.settings` = `TxczSetting.apk` (OEM Settings) |
| Casting | QuickShare (Bozee) — `com.bozee.usbdisplay`; AirPlay receiver advertises as `QuickShare_52d2`, `AppleTV3,2`, `AirTunes/211.3` |
| Serial / MAC / LAN IP | redacted in this repository |

Notes:
- The ROM reports Android 11.0 but the SDK/API level is 28 (Android 9 base) — typical for this class of OEM firmware.
- `ro.build.fingerprint` is a generic `sailfish` string; do not use it to identify the device.

## Open TCP ports (full 1–65535 scan before modifications)

| Port | Service |
|---|---|
| 5555 | ADB (initially accepted then closed until USB debugging was enabled) |
| 42167 | AirPlay RTSP (`AirTunes/211.3`, `GET /info` returns Apple binary plist, name `QuickShare_52d2`) |
| 38400 | AirPlay HTTP server |
| 11022, 11101–11104, 11106, 11110 | QuickShare (Bozee) casting services |
| 45445, 45741, 46695 | High ports that accepted then immediately closed (QuickShare helpers) |

Full list of TCP ports that accepted a connection: `5555, 11022, 11101, 11102, 11103,
11104, 11106, 11110, 38400, 42167, 45445, 45741, 46695`.

No web UI, no PJLink (4352), no Epson ESC/VP21 (3629), no Crestron (41794), no mDNS/SSDP response.

## Pre-installed third-party apps (baseline)

| Package | App |
|---|---|
| `com.netflix.mediaclient` | Netflix |
| `com.google.android.youtube.tv` | YouTube TV (2.12.08) |
| `com.disney.disneyplus` | Disney+ |
| `com.amazon.avod.thirdpartyclient` | Prime Video |
| `com.simple.appstore.flymarket` | Flymarket "GetApp" store |
| `com.sszztxr.app` | OEM "AppStore" (system UID) |
| `com.sszztxr.oott` | "System Upgrade" (OTA) |
| `com.txcz.update` | FotaUpdate "System Update" |
| `android.rockchip.update.service` | Rockchip "System Update" |
| `com.rockchip.devicetest` | DeviceTest |
| `com.cghs.stresstest` | StressTest |
| `com.shzhtxcz.txcz.test` | txcz_produce (factory test) |
| `com.shzhtxcz.txbox` | TXbox (system service — kept) |
| `com.shzhtxcz.txbox.launcher` | OEM "desktop" launcher |
| `com.android.tv.settings` | OEM Settings (`/system/app/TxczSetting/TxczSetting.apk`, 3.7.1123.rk9) |
| `com.bozee.usbdisplay` | QuickShare casting receiver (kept) |
| `com.android.vending` | Google Play Store (updated copy in `/data/app`) |
| `com.google.android.gms` | Google Play Services |

## Source files on the device (readable)

- `/system/app/txcz_launcher/txcz_launcher.apk` — OEM desktop
- `/system/app/TxczSetting/TxczSetting.apk` — OEM Settings (also declares package `com.android.tv.settings`)
- `/system/app/txcz_app/txcz_app.apk` — AppStore
- `/system/app/txczota/txczota.apk` — System Upgrade
- `/system/app/txczbox/txczbox.apk` — TXbox service
- `/system/app/txcztest/txcztest.apk` — factory test
- `/system/app/RKDeviceTest2.apk`, `/system/priv-app/StressTest/StressTest.apk`
- `/system/product/priv-app/FotaUpdate/FotaUpdate.apk`, `/system/app/RKUpdateService/RKUpdateService.apk`
- `/oem/bundled_persist-app/QuickShare-Projector-Tianxing-3326-A-release-3.5.9/...apk`
