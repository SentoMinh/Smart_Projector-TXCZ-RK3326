# Smart_Projector (TXCZ / Rockchip RK3326, Android 11) — Mở khóa ADB, tinh gọn & nâng cấp giao diện / streaming

[English](README.md) · **Tiếng Việt** · [Magyar](README.hu.md) · [中文](README.zh.md)

Hướng dẫn thực tế, **có thể hoàn tác toàn bộ**, để biến một chiếc máy chiếu không tên hiệu **TXCZ "Smart_Projector"** (Rockchip **RK3326**, Android **11.0 / SDK 28**, **1 GB RAM / 8 GB**, 1024×600) thành thiết bị Android TV mượt, sạch và xem streaming tốt — đã kiểm chứng trên firmware **`eng.20241220.172930`** (`userdebug`, `ro.adb.secure=0`).

> Tác giả: **Sento Minh** (2026) · Giấy phép MIT · mọi thay đổi đều hoàn tác được, không flash firmware, không root vĩnh viễn.

---

## Tóm tắt nhanh

| Bước | Đã làm | Kết quả |
|---|---|---|
| 1 | Mở **Tùy chọn nhà phát triển** ẩn (Cài đặt → Other settings → More settings → Device preferences → About → bấm **Version number** nhiều lần, hoặc trang trợ giúp trên Chrome) | Bật ADB qua Wi-Fi cổng **5555** |
| 2 | `adb connect <ip>:5555` từ PC Windows (`adb root` cũng chạy) | Toàn quyền shell, cài/gỡ ứng dụng, đổi cài đặt |
| 3 | Cài UI mới + ứng dụng streaming bằng ADB | **Projectivy Launcher 4.74** (Home mặc định), **SmartTube 32.99**, **Moonlight 12.2**, **VLC 3.7.1**, **Aurora Store 4.8.6**, **Activity Launcher 1.9.2**, **Developer Tools 2.1.2** |
| 4 | Tắt OTA, ứng dụng test nhà máy, store OEM, launcher OEM bằng `pm disable-user` (15 gói, hoàn tác được) | Ít rác hơn, không bị OTA tự động, Projectivy giữ Home sau reboot |
| 5 | Tinh chỉnh máy 1 GB RAM (animation 0.5×, tắt kiểm tra gói cài đặt, múi giờ...) | Mượt hơn, RAM trống tăng từ ~523 MB → **~569 MB** (MemAvailable lúc rảnh) |
| 6 | Ghép **Moonlight** với **Apollo (Sunshine)** trên PC | Nhận PC, ghép đôi với tên `Project 1GB` |

**Lưu ý quan trọng:** firmware ghi Android 11.0 nhưng SDK chỉ là **28 (Android 9)**, userspace **chỉ hỗ trợ 32-bit `armeabi-v7a`** → hãy dùng APK 32-bit/phiên bản cũ phù hợp. Cổng 5555 đóng cho tới khi bật USB debugging. Chỉ `cmd package set-home-activity` không sống sót sau reboot — phải tắt launcher OEM. `screencap` trên ROM này trả file rỗng.

---

## Cài đặt một cú nhấp (Windows)

Nháy đúp **`setup.bat`** ở thư mục gốc repo và chỉ cần nhập **địa chỉ IP của máy chiếu** — mọi thứ còn lại tự động:

1. Tìm ADB (`platform-tools\adb.exe` cạnh repo, trên PATH, hoặc tự tải Android platform-tools).
2. Chạy `adb connect <ip>:5555` và chờ máy chiếu phản hồi (`device`).
3. Lưu baseline (`baseline\`), áp dụng cài đặt (cho cài ngoài store, tắt kiểm tra gói, animation 0.5×, đồng hồ 24 h, tự động giờ/múi giờ).
4. Cài ứng dụng từ `apks\` — APK nào thiếu sẽ tự tải từ URL chính thức; ứng dụng đã cài sẽ được bỏ qua. Đồng thời cài `qr-app\PhoneRemoteQR.apk` (ứng dụng điều khiển từ xa trực tiếp + lớp phủ QR).
5. Chạy danh sách debloat hoàn tác được, đặt **Projectivy** làm Home (tắt desktop OEM) và bật các dịch vụ trợ năng.
6. Cấp quyền phủ màn hình cho ứng dụng điều khiển; **mã QR xuất hiện ở góc trên bên phải màn hình chính**. Trang điều khiển do **chính máy chiếu** phục vụ tại `http://<IP-máy-chieu>:8090/` — không cần server PC, không cần Python, PC có thể tắt.

`remote\start-remote.bat` (bản PC trung gian cũ) vẫn dùng được như phương án dự phòng và hỏi IP máy chiếu.

Điều kiện: máy chiếu đã bật USB debugging (Bước 1 bên dưới) và điện thoại cùng mạng Wi-Fi với máy chiếu.

---

## Thông tin thiết bị

| Mục | Giá trị |
|---|---|
| Model (`ro.product.model`) | `Smart_Projector` |
| Device | `rk3326_industry` (`ro.txcz.model=rk3326_en_PaoTong`) |
| SoC | **Rockchip RK3326** — 4× Cortex-A35 (ARMv8, userspace 32-bit) |
| GPU | ARM Mali-G31 |
| RAM / Bộ nhớ | 1 GB (`MemTotal 997,564 kB`) / 8 GB eMMC (`/data` 3.8 GB) |
| Màn hình | 1024×600, density 160 |
| OS | Android **11.0**, `ro.build.version.sdk=28` |
| Build | `11 PI eng.20241220.172930 test-keys`, `rk3326_industry-userdebug` |
| Cờ bảo mật | `ro.debuggable=1`, `ro.adb.secure=0`, `service.adb.tcp.port=5555` |
| OEM | **TXCZ** — Shenzhen Tian Xing Chuang Zhan Electronic Co., Ltd. (OUI `CC:F3:05`) |
| Chiếu màn hình | QuickShare (Bozee) `com.bozee.usbdisplay`; AirPlay `QuickShare_xxxx`, `AppleTV3,2`, `AirTunes/211.3` (RTSP 42167, HTTP 38400) |

Chi tiết + quét cổng + danh sách gói gốc: **[`docs/DEVICE_INFO.md`](docs/DEVICE_INFO.md)**

---

## Cấu trúc kho

```
README.md (EN) · README.vi.md · README.hu.md · README.zh.md
LICENSE
docs/     DEVICE_INFO.md · ADB_UNLOCK.md · DEBLOAT.md · RESULTS.md · QNA.md
pc-helper/  start-server.bat · server.py · site/index.html  (trang trợ giúp ADB, credit Sento Minh)
scripts/    debloat.ps1 · adb_ui.py
```
Không phân phối lại APK của bên thứ ba; trang trợ giúp dẫn link nguồn chính thức.

---

## Bước 1 — Bật Tùy chọn nhà phát triển & ADB

**Cách của hãng (đã kiểm chứng):** Trên máy chiếu vào **Settings → Other settings → More settings → Device preferences → About** → bấm **Version number / Build number** nhiều lần (7–20 lần). Máy báo *"already a developer"* (bản eng đã bật sẵn). Quay lại mở **Developer options**, bật **USB debugging** và **Network debugging / ADB debugging** nếu có.

Một số bản firmware khác có thể khác tên/menu:
- **Settings → Other → Developer options**
- Android gốc: **Settings → System → About → Build number ×7 → System → Developer options → USB debugging / Wireless debugging**

**Hoặc dùng trang trợ giúp trên PC:** Android không có autorun qua USB. Trang web mở trong Chrome máy chiếu có thể mở màn hình Cài đặt ẩn nhờ các link `intent://` khi được **bấm** bằng remote:

```powershell
cd pc-helper
start-server.bat        # hoặc: python server.py
```
Mở URL được in ra (`http://<IP-PC>:8080`) trong **Chrome** trên máy chiếu, bấm các nút:
- **Open Android TV Settings** → `intent://com.android.tv.settings/#Intent;scheme=android-app;end`
- **Open TvSettings (explicit)** → `com.android.tv.settings/.MainSettings`
- **Open Developer Options (action)** → `android.settings.APPLICATION_DEVELOPMENT_SETTINGS`
- **Open Developer Options (AOSP class)** → `com.android.settings/.Settings$DevelopmentSettingsDashboardActivity`
- **Install unknown apps** → `android.settings.MANAGE_UNKNOWN_APP_SOURCES`

**Kiểm tra ADB:**
```bash
adb connect <ip-máy-chieu>:5555
adb devices            # <ip-máy-chieu>:5555   device
adb shell getprop ro.product.model     # Smart_Projector
adb root               # bản userdebug cho phép
```
ADB tự kết nối lại ~10 giây sau khi khởi động lại. Chi tiết + bảng lỗi: **[`docs/ADB_UNLOCK.md`](docs/ADB_UNLOCK.md)**

---

## Bước 2 — Cài ứng dụng bằng ADB

Cài từ PC: `adb install -r file.apk`. Với APK lớn bị treo ở *"Performing Streamed Install"*:
```bash
adb push app.apk /data/local/tmp/app.apk
adb shell pm install -r /data/local/tmp/app.apk
adb shell rm /data/local/tmp/app.apk
```

| Ứng dụng | Gói | Phiên bản | Nguồn chính thức |
|---|---|---|---|
| Projectivy Launcher | `com.spocky.projengmenu` | 4.74 | `github.com/spocky/miproja1/releases` |
| SmartTube (*armeabi-v7a*) | `org.smarttube.stable` | 32.99 | `github.com/yuliskov/SmartTube/releases` |
| Moonlight | `com.limelight` | 12.2 | `github.com/moonlight-stream/moonlight-android/releases` |
| VLC (*armeabi-v7a*) | `org.videolan.vlc` | 3.7.1 | `get.videolan.org/vlc-android/3.7.1/VLC-Android-3.7.1-armeabi-v7a.apk` |
| Aurora Store | `com.aurora.store` | 4.8.6 | `auroraoss.com/downloads/AuroraStore/Latest/latest.apk` |
| Activity Launcher | `de.szalkowski.activitylauncher` | **1.9.2** (bản cũ) | `github.com/ActivityLauncher/ActivityLauncher/releases` |
| Developer Tools | `com.roysolberg.android.developertools` | 2.1.2 | `github.com/roys/java-android-developertools` → `misc/release/` |

**Cảnh báo ABI:** máy chỉ chạy 32-bit `armeabi-v7a`. APK VLC 3.7.0 trên F-Droid (`org.videolan.vlc_13070208.apk`) bị lỗi `INSTALL_FAILED_NO_MATCHING_ABIS` vì chỉ có `lib/x86_64`; bản `armeabi-v7a` chính thức từ VideoLAN thì chạy tốt. Activity Launcher 2.5.1 (target SDK 37) báo *"problem parsing the package"* — hãy dùng 1.9.2.

---

## Bước 3 — Tinh gọn & thay launcher (hoàn tác được)

```powershell
adb shell pm list packages -f > packages-baseline.txt
adb shell getprop > getprop-baseline.txt

powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch 1        # OTA + test nhà máy
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch print    # in ấn/bookmark
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch 2        # AppStore OEM + Flymarket
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch launcher # desktop OEM
```

Các gói đã tắt (`pm disable-user --user 0`):

| Nhóm | Gói | Vai trò |
|---|---|---|
| 1 | `com.sszztxr.oott`, `com.txcz.update`, `android.rockchip.update.service` | OTA / System Upgrade / System Update |
| 1 | `com.rockchip.devicetest`, `com.cghs.stresstest`, `com.shzhtxcz.txcz.test`, `com.android.egg` | Test nhà máy + easter egg |
| print | `com.android.bips`, `com.android.printspooler`, `com.android.printservice.recommendation`, `com.android.bookmarkprovider` | In ấn / bookmark |
| 2 | `com.sszztxr.app`, `com.simple.appstore.flymarket` | AppStore OEM (UID hệ thống) và Flymarket |
| launcher | `com.shzhtxcz.txbox.launcher` | Launcher "desktop" OEM |

**Cố ý giữ lại:** `com.shzhtxcz.txbox`, `com.bozee.usbdisplay` (QuickShare/AirPlay), `com.android.tv.settings`, Google Play/GMS, Netflix, YouTube TV, Disney+, Prime Video.

Home mới + quyền:
```bash
adb shell cmd package set-home-activity --user 0 com.spocky.projengmenu/.ui.home.MainActivity
adb shell settings put secure enabled_accessibility_services com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell settings put secure enabled_notification_listeners com.spocky.projengmenu/com.spocky.projengmenu.services.notification.NotificationListener
adb shell pm disable-user --user 0 com.shzhtxcz.txbox.launcher
```

Tinh chỉnh hệ thống:
```bash
adb shell settings put global install_non_market_apps 1
adb shell settings put secure install_non_market_apps 1
adb shell settings put global package_verifier_enable 0
adb shell settings put global verifier_verify_adb_installs 0
adb shell settings put global package_verifier_user_consent -1
adb shell settings put global window_animation_scale 0.5
adb shell settings put global transition_animation_scale 0.5
adb shell settings put global animator_duration_scale 0.5
adb shell settings put global auto_time 1
adb shell settings put global auto_time_zone 1
adb shell settings put system time_12_24 24
adb shell setprop persist.sys.timezone Asia/Ho_Chi_Minh
```
Bảng đầy đủ + cách hoàn tác: **[`docs/DEBLOAT.md`](docs/DEBLOAT.md)**

---

## Bước 4 — Moonlight + Apollo (Sunshine) trên PC

1. Trên PC: cài/chạy **Apollo** (bản fork của Sunshine: `sunshine.exe`, service `ApolloService`, web UI `https://localhost:47990`, cổng 47984/47989/47990/48010). Có NVENC HEVC.
2. Trên máy chiếu: mở **Moonlight** → tự tìm thấy PC → chọn PC → hiện **mã PIN 4 số**.
3. Trên PC: mở `https://localhost:47990/pin`, đăng nhập Apollo, nhập PIN (tên máy khách ví dụ `Project 1GB`).
4. Hoàn tất — Moonlight phát desktop/ứng dụng/game từ PC.

Nếu nhập PIN quá trễ/đã đóng hộp thoại sẽ gặp lỗi `Out of order call to getservercert` — chỉ cần ghép đôi lại từ đầu.

---

## Bước 5 — Điều khiển bằng điện thoại trực tiếp kèm mã QR trên màn hình chính (không cần PC)

Một ứng dụng nhỏ (`com.sentominh.qrremote`, "Projector Remote") chạy **ngay trên máy chiếu** và hiển thị **mã QR ở góc trên bên phải** màn hình chính Projectivy. Quét mã bằng camera điện thoại (cùng Wi-Fi) → trình duyệt mở `http://<IP-máy-chieu>:8090/` do **chính máy chiếu** phục vụ:

- D-pad (giữ để lặp), OK, Back, Home, Recents, Menu, Info
- Nguồn (nhấn; giữ = menu nguồn), Âm lượng +/−, Mute, media Trước/Phát-Tạm dừng/Sau
- Phím tắt ứng dụng: Projectivy, SmartTube, YouTube TV, Netflix, Disney+, Prime Video, VLC, Moonlight, Aurora Store, Chrome, Settings
- Gõ chữ lên máy chiếu, mở liên kết trong Chrome
- **UI thích ứng theo ngữ cảnh:** trang điện thoại hỏi `/api/context` mỗi 1,2 giây — khi mở ứng dụng media (SmartTube, YouTube TV, Netflix, Disney+, Prime, VLC, Moonlight) lưới ứng dụng ẩn đi và ô tìm kiếm/nhập chữ được đưa lên trên, tự đánh dấu "Search / type in <app>" khi phát hiện ô nhập liệu (đặt chữ trực tiếp bằng `ACTION_SET_TEXT`, hỗ trợ tiếng Việt có dấu); khi có hộp thoại (Allow/Deny, OK/Cancel, hộp thoại nguồn…) thẻ **"Action on projector"** hiện các nút lớn để bấm thẳng vào nút đó bằng `POST /api/click`; thanh ngữ cảnh dưới tiêu đề hiển thị ứng dụng đang mở.

**SmartTube & Moonlight (đã kiểm thử trên máy):**
- **Nút Send trên SmartTube giờ tìm kiếm thật:** SmartTube chỉ gợi ý từ khoá khi gõ; tìm video bắt đầu từ nút kính lúp. Gửi chữ từ điện thoại giờ tự mở màn hình tìm kiếm (kể cả từ trang chủ/trình phát), đặt chữ rồi bấm nút tìm kiếm — kết quả hiện ngay cả khi bàn phím TV đang mở. Thẻ **SmartTube hub** có thêm "Open search" / "Type to search".
- **Moonlight hub:** thay ô gõ chữ bằng nút **Select** (OK) và **PC list / Back**; hộp thoại Moonlight ("NO / YES") hiện thành nút lớn trong "Action on projector". Bàn phím ảo (IME) không còn làm sai ứng dụng đang phát hiện. (Nếu stream báo "Failed to start Desktop (403)", cấp quyền **Launch Apps** cho thiết bị đã ghép trong Apollo → Clients.)
- **Home background:** nút **Home background** ở menu chính cho chọn ảnh làm nền trang điều khiển trên điện thoại và tải lên máy chiếu (`POST /api/wallpaper`) cho Projectivy qua plugin **"🔌 Projector Remote"** (Cài đặt → Projectivy settings → Appearance → Wallpaper → Launcher wallpaper). Chọn wallpaper tùy chỉnh/plugin là tính năng **Projectivy Premium**; không có Premium thì nền phía điện thoại vẫn hoạt động.
- **Ứng dụng có sẵn:** Netflix, Prime Video, Disney+, YouTube TV đã được cài sẵn trên máy — không cài trùng. Netflix chạy (CANCEL hộp thoại cập nhật → đăng nhập), Prime Video mở màn hình đăng nhập thật thay vì trang claim, Disney+ và YouTube TV khởi động bình thường.

**Chuyển sang vị trí khác / Wi-Fi khác?** Không cần cấu hình lại. Ứng dụng tự nhận mạng mới: mã QR tự vẽ lại theo IP mới của máy chiếu (hoặc hiện ô "No Wi-Fi" khi mất mạng), thông báo nền cập nhật địa chỉ, máy chủ HTTP vẫn lắng nghe trên mọi giao diện. Chỉ cần điện thoại và máy chiếu cùng mạng LAN/hotspot — **không cần Internet**. Kết nối máy chiếu vào Wi-Fi mới (Cài đặt → Mạng) rồi quét lại mã QR bằng điện thoại. Wi-Fi khách / AP isolation chặn thiết bị nói chuyện với nhau thì mọi tay điều khiển từ xa đều không dùng được.

Mã QR chỉ hiện khi Projectivy đang mở, không chặn cảm ứng, tự tạo lại theo IP hiện tại và tự hoạt động lại sau khi khởi động lại (AccessibilityService + quyền `SYSTEM_ALERT_WINDOW` + dịch vụ nền). Điều khiển phím đi qua một tiến trình trợ giúp nhỏ chạy bằng `app_process` (uid shell) gọi `InputManager.injectInputEvent`, nên Home/Back/Power hoạt động như phím thật. **PC có thể tắt.** Cài đặt nhanh bằng `setup.bat` hoặc `adb install -r qr-app/PhoneRemoteQR.apk`. Hướng dẫn đầy đủ: [`remote/README.md`](remote/README.md).

---

## Kết quả

| Chỉ số | Trước | Sau |
|---|---|---|
| RAM khả dụng (`MemAvailable`, lúc rảnh) | ~523 MB | **~569 MB** |
| MemFree (lúc rảnh) | 45 MB | ~154 MB |
| `/data` đã dùng | 622 MB (17%) | 1.1 GB (30%) |
| Ứng dụng bên thứ ba | 5 | 12 (6 ứng dụng mới + Developer Tools) |
| Gói OEM bị tắt | 1 (`com.android.mtp`, có sẵn) | 15 |
| ADB sau reboot | không có | tự kết nối lại ~10 giây |
| Home mặc định | desktop OEM | Projectivy Launcher |

Chi tiết, phiên bản, thời gian và danh sách hoàn tác: **[`docs/RESULTS.md`](docs/RESULTS.md)**

---

## An toàn, hoàn tác & miễn trừ

- Không flash firmware, không ghi phân vùng hệ thống, không root vĩnh viễn. Mọi thứ qua ADB + `pm disable-user` + `settings put` và đều có thể hoàn tác (`debloat.ps1 -Batch restore`, `adb uninstall`, animation về 1.0).
- **Tuyệt đối không flash firmware của model/phiên bản khác** — tên "HY300/HY320" dùng cho nhiều SoC khác nhau (Allwinner H713/H726, RK3326...).
- Tắt launcher OEM vẫn hoàn tác được: `adb shell pm enable com.shzhtxcz.txbox.launcher`.
- Nên sao lưu baseline trước khi thay đổi.
- Cung cấp nguyên trạng, không bảo hành — bạn tự chịu trách nhiệm với thiết bị của mình.

## Ghi công

**Sento Minh** — tác giả dự án (thiết lập, kiểm thử, script, tài liệu).

Ứng dụng/công cụ bên thứ ba thuộc về tác giả tương ứng: Projectivy Launcher (Spocky), SmartTube (yuliskov), Moonlight (moonlight-stream), VLC (VideoLAN), Aurora Store (AuroraOSS), Activity Launcher (ActivityLauncher), Developer Tools (Roy Solberg), Apollo/Sunshine (LizardByte & contributors).

## Hỏi & Đáp

**Có dùng AI không?** Có — AI được dùng làm trợ lý nghiên cứu, tự động hóa kiểm thử và soạn tài liệu. Mọi bước đều được thực hiện và kiểm chứng trên thiết bị thật.

Xem thêm: **[`docs/QNA.md`](docs/QNA.md)**
