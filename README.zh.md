# Smart_Projector（TXCZ / Rockchip RK3326，Android 11）— ADB 解锁、精简与 UI / 串流改造

[English](README.md) · [Tiếng Việt](README.vi.md) · [Magyar](README.hu.md) · **简体中文**

一份实用、**完全可逆**的改造指南：把一台无牌 **TXCZ "Smart_Projector"** 投影仪（Rockchip **RK3326**、Android **11.0 / SDK 28**、**1 GB 内存 / 8 GB 存储**、1024×600）变成流畅、干净、可串流的 Android TV 设备。测试固件：**`eng.20241220.172930`**（`userdebug`，`ro.adb.secure=0`）。

> 作者：**Sento Minh**（2026）· MIT 许可 · 所有修改均可还原，不刷固件，不永久 root。

---

## 速览

| 步骤 | 做了什么 | 结果 |
|---|---|---|
| 1 | 打开隐藏的**开发者选项**（设置 → Other settings → More settings → Device preferences → About → 连续点击 **Version number**，或在投屏 Chrome 中打开电脑端辅助网页） | 开启 Wi-Fi ADB（端口 **5555**） |
| 2 | 从 Windows 电脑执行 `adb connect <ip>:5555`（`adb root` 也可用） | 完整 shell 权限，可安装/卸载应用、改系统设置 |
| 3 | 通过 ADB 安装新桌面与串流应用 | **Projectivy Launcher 4.74**（默认桌面）、**SmartTube 32.99**、**Moonlight 12.2**、**VLC 3.7.1**、**Aurora Store 4.8.6**、**Activity Launcher 1.9.2**、**Developer Tools 2.1.2** |
| 4 | 用 `pm disable-user` 禁用 OEM OTA / 工厂测试 / OEM 商店 / OEM 桌面（15 个包，可还原） | 更干净、不误更新、重启后 Projectivy 仍为默认桌面 |
| 5 | 针对 1 GB 内存调优（动画 0.5×、关闭安装校验、时区等） | 界面更顺滑，空闲可用内存 ~523 MB → **~569 MB**（MemAvailable） |
| 6 | 将 **Moonlight** 与电脑端 **Apollo（Sunshine 分支）** 配对 | 自动发现电脑，配对名 `Project 1GB` |

**重要提示：** 系统显示 Android 11.0，但 SDK 实际是 **28（Android 9）**，用户空间仅支持 **32 位 `armeabi-v7a`**，请使用 32 位 / 较旧版本的 APK。端口 5555 在开启 USB 调试前处于关闭状态。仅执行 `cmd package set-home-activity` 重启后会失效，需要禁用 OEM 桌面。该 ROM 的 `screencap` 输出为空文件。

---

## 一键安装（Windows）

双击仓库根目录的 **`setup.bat`**，只需手动输入**投影仪 IP 地址**，其余全自动：

1. 自动寻找 ADB（仓库旁的 `platform-tools\adb.exe`、PATH，或自动下载 Android platform-tools）。
2. 执行 `adb connect <ip>:5555` 并等待投影仪进入 `device` 状态。
3. 保存基线（`baseline\`），应用设置（允许侧载、关闭安装校验、0.5× 动画、24 小时制、自动时间/时区）。
4. 从 `apks\` 安装应用 — 缺失的 APK 自动从官方地址下载；已安装的应用会跳过。同时安装 `qr-app\PhoneRemoteQR.apk`（直连手机遥控 + 二维码悬浮层应用）。
5. 执行可逆精简列表，将 **Projectivy** 设为默认桌面（禁用 OEM 桌面），并启用无障碍服务。
6. 授予悬浮窗权限；**二维码显示在主屏幕右上角**。遥控网页由**投影仪自身**提供：`http://<投影仪IP>:8090/` — 不需要 PC 服务器、不需要 Python，电脑可以关机。

`remote\start-remote.bat`（旧版 PC 中转）仍可作为备用方案，会提示输入投影仪 IP。

前提：投影仪已开启 USB 调试（见下方第 1 步），手机与投影仪连接同一 Wi-Fi。

---

## 设备信息

| 项目 | 值 |
|---|---|
| 型号（`ro.product.model`） | `Smart_Projector` |
| 设备（`ro.product.device`） | `rk3326_industry`（`ro.txcz.model=rk3326_en_PaoTong`） |
| SoC | **Rockchip RK3326** — 4× Cortex-A35（ARMv8，32 位用户空间） |
| GPU | ARM Mali-G31 |
| 内存 / 存储 | 1 GB（`MemTotal 997,564 kB`）/ 8 GB eMMC（`/data` 3.8 GB） |
| 显示 | 1024×600，密度 160 |
| 系统 | Android **11.0**，`ro.build.version.sdk=28` |
| 构建 | `11 PI eng.20241220.172930 test-keys`，`rk3326_industry-userdebug` |
| 安全属性 | `ro.debuggable=1`，`ro.adb.secure=0`，`service.adb.tcp.port=5555` |
| OEM | **TXCZ** — 深圳市天兴创展电子有限公司（MAC OUI `CC:F3:05`） |
| 投屏 | QuickShare（Bozee）`com.bozee.usbdisplay`；AirPlay 广播名 `QuickShare_xxxx`、`AppleTV3,2`、`AirTunes/211.3`（RTSP 42167，HTTP 38400） |

更多信息、端口扫描与出厂软件列表：**[`docs/DEVICE_INFO.md`](docs/DEVICE_INFO.md)**

---

## 仓库结构

```
README.md (EN) · README.vi.md · README.hu.md · README.zh.md
LICENSE
docs/      DEVICE_INFO.md · ADB_UNLOCK.md · DEBLOAT.md · RESULTS.md · QNA.md
pc-helper/ start-server.bat · server.py · site/index.html  （ADB 辅助网页，作者 Sento Minh）
scripts/   debloat.ps1 · adb_ui.py
```
本仓库不重新分发第三方 APK；辅助网页只链接官方下载页。

---

## 第 1 步 — 开启开发者选项与 ADB

**厂商菜单路径（本固件实测）：** 投影仪上依次进入 **Settings → Other settings → More settings → Device preferences → About** → 连续点击 **Version number / Build number** 7–20 次。本机提示 *"already a developer"*（eng 版本已开启开发者模式）。返回后打开 **Developer options**，开启 **USB debugging** 以及 **Network debugging / ADB debugging**（如有）。

其他固件版本菜单名称可能不同，也可以尝试：
- **Settings → Other → Developer options**
- 原生 Android：**Settings → System → About → Build number ×7 → System → Developer options → USB debugging / Wireless debugging**

**或使用电脑端辅助网页：** Android 不支持 U 盘自动运行脚本。在投影仪 Chrome 中打开本地网页，用遥控器**点击** `intent://` 链接即可打开隐藏的设置页面：

```powershell
cd pc-helper
start-server.bat        # 或: python server.py
```
在投影仪 **Chrome** 中打开终端显示的地址 `http://<PC-IP>:8080`，点击按钮：
- **Open Android TV Settings** → `intent://com.android.tv.settings/#Intent;scheme=android-app;end`
- **Open TvSettings (explicit)** → `com.android.tv.settings/.MainSettings`
- **Open Developer Options (action)** → `android.settings.APPLICATION_DEVELOPMENT_SETTINGS`
- **Open Developer Options (AOSP class)** → `com.android.settings/.Settings$DevelopmentSettingsDashboardActivity`
- **Install unknown apps** → `android.settings.MANAGE_UNKNOWN_APP_SOURCES`

**验证 ADB：**
```bash
adb connect <投影仪IP>:5555
adb devices            # <投影仪IP>:5555   device
adb shell getprop ro.product.model     # Smart_Projector
adb root               # userdebug 版本可用
```
重启后约 10 秒 ADB 会自动重连。详细步骤与排错：**[`docs/ADB_UNLOCK.md`](docs/ADB_UNLOCK.md)**

---

## 第 2 步 — 用 ADB 安装应用

在电脑执行 `adb install -r file.apk`。若大 APK 卡在 *"Performing Streamed Install"*：
```bash
adb push app.apk /data/local/tmp/app.apk
adb shell pm install -r /data/local/tmp/app.apk
adb shell rm /data/local/tmp/app.apk
```

| 应用 | 包名 | 版本 | 官方下载 |
|---|---|---|---|
| Projectivy Launcher | `com.spocky.projengmenu` | 4.74 | `github.com/spocky/miproja1/releases` |
| SmartTube（*armeabi-v7a*） | `org.smarttube.stable` | 32.99 | `github.com/yuliskov/SmartTube/releases` |
| Moonlight | `com.limelight` | 12.2 | `github.com/moonlight-stream/moonlight-android/releases` |
| VLC（*armeabi-v7a*） | `org.videolan.vlc` | 3.7.1 | `get.videolan.org/vlc-android/3.7.1/VLC-Android-3.7.1-armeabi-v7a.apk` |
| Aurora Store | `com.aurora.store` | 4.8.6 | `auroraoss.com/downloads/AuroraStore/Latest/latest.apk` |
| Activity Launcher | `de.szalkowski.activitylauncher` | **1.9.2**（旧版） | `github.com/ActivityLauncher/ActivityLauncher/releases` |
| Developer Tools | `com.roysolberg.android.developertools` | 2.1.2 | `github.com/roys/java-android-developertools` → `misc/release/` |

**ABI 提醒：** 设备仅支持 32 位 `armeabi-v7a`。F-Droid 的 VLC 3.7.0（`org.videolan.vlc_13070208.apk`）只含 `lib/x86_64`，安装报 `INSTALL_FAILED_NO_MATCHING_ABIS`；VideoLAN 官方的 `armeabi-v7a` APK 正常。Activity Launcher 2.5.1（target SDK 37）会报 *"problem parsing the package"*，请用 1.9.2。

---

## 第 3 步 — 精简与替换桌面（可逆）

```powershell
adb shell pm list packages -f > packages-baseline.txt
adb shell getprop > getprop-baseline.txt

powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch 1        # OTA + 工厂测试
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch print    # 打印/书签
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch 2        # OEM 商店 + Flymarket
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch launcher # OEM 桌面
```

已禁用包（`pm disable-user --user 0`）：

| 批次 | 包名 | 作用 |
|---|---|---|
| 1 | `com.sszztxr.oott`、`com.txcz.update`、`android.rockchip.update.service` | OTA / 系统升级 |
| 1 | `com.rockchip.devicetest`、`com.cghs.stresstest`、`com.shzhtxcz.txcz.test`、`com.android.egg` | 工厂测试 + 彩蛋 |
| print | `com.android.bips`、`com.android.printspooler`、`com.android.printservice.recommendation`、`com.android.bookmarkprovider` | 打印 / 书签 |
| 2 | `com.sszztxr.app`、`com.simple.appstore.flymarket` | OEM "AppStore"（系统 UID）与 Flymarket |
| launcher | `com.shzhtxcz.txbox.launcher` | OEM "desktop" 桌面 |

**特意保留：** `com.shzhtxcz.txbox`、`com.bozee.usbdisplay`（QuickShare/AirPlay）、`com.android.tv.settings`、Google Play/GMS、Netflix、YouTube TV、Disney+、Prime Video。

新桌面与权限：
```bash
adb shell cmd package set-home-activity --user 0 com.spocky.projengmenu/.ui.home.MainActivity
adb shell settings put secure enabled_accessibility_services com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell settings put secure enabled_notification_listeners com.spocky.projengmenu/com.spocky.projengmenu.services.notification.NotificationListener
adb shell pm disable-user --user 0 com.shzhtxcz.txbox.launcher
```

系统调优：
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
完整说明与还原：**[`docs/DEBLOAT.md`](docs/DEBLOAT.md)**

---

## 第 4 步 — Moonlight + 电脑端 Apollo（Sunshine）

1. 电脑安装/启动 **Apollo**（Sunshine 分支：`sunshine.exe`、服务 `ApolloService`、Web UI `https://localhost:47990`、端口 47984/47989/47990/48010，支持 NVENC HEVC）。
2. 投影仪打开 **Moonlight** → 自动发现电脑 → 选择电脑 → 屏幕显示 **4 位 PIN**。
3. 电脑打开 `https://localhost:47990/pin`，登录 Apollo，输入该 PIN（客户端名称如 `Project 1GB`）。
4. 配对完成，可用 Moonlight 串流电脑桌面 / 应用 / 游戏。

若 PIN 输入过晚或对话框已关闭，会报 `Out of order call to getservercert`，重新开始配对即可。

---

## 第 5 步 — 投影仪直连手机遥控器：主屏幕右上角二维码（无需电脑）

小应用（`com.sentominh.qrremote`，"Projector Remote"）直接**运行在投影仪上**，在 Projectivy 主屏幕**右上角显示二维码**。用手机相机扫描（同一 Wi-Fi）即可打开由**投影仪自身**提供的 `http://<投影仪IP>:8090/` 遥控网页：

- 方向键（长按连发）、OK、返回、Home、最近任务、菜单、信息
- 电源（短按；长按 = 电源菜单）、音量 +/−、静音、媒体 上一曲/播放暂停/下一曲
- 应用快捷方式：Projectivy、SmartTube、YouTube TV、Netflix、Disney+、Prime Video、VLC、Moonlight、Aurora Store、Chrome、设置
- 在投影仪上输入文字、在 Chrome 中打开链接
- **实时自适应界面：** 手机页面每 1.2 秒轮询 `/api/context` — 打开媒体应用（SmartTube、YouTube TV、Netflix、Disney+、Prime、VLC、Moonlight）时隐藏应用网格并将搜索/输入框移到顶部，检测到可编辑输入框（如 SmartTube 搜索）时高亮显示 "Search / type in <app>" 并用 `ACTION_SET_TEXT` 直接写入（支持中文/Unicode）；出现对话框（Allow/Deny、OK/Cancel、关机确认等）时在上方显示 **"Action on projector"** 卡片，点击即通过 `POST /api/click` 直接点击对应按钮；标题下方的状态条显示当前前台应用与模式。

**SmartTube 与 Moonlight（已在设备上测试）：**
- **SmartTube 的 Send 现在会真正搜索：** 输入时 SmartTube 只更新联想词，视频搜索由放大镜按钮发起。手机发送文本时会在需要时自动打开 SmartTube 搜索（主页/播放器均可），写入文字并点击搜索按钮 — 即使电视键盘打开也能显示结果。**SmartTube hub** 卡片提供 "Open search" / "Type to search"。
- **Moonlight hub：** 用 **Select**（OK）和 **PC list / Back** 取代无用的文本框；Moonlight 的 "NO / YES" 等对话框会显示为 "Action on projector" 大按钮。软键盘（IME）不再覆盖检测到的应用。（若串流提示 "Failed to start Desktop (403)"，请在 Apollo 网页 → Clients 中为已配对客户端勾选 **Launch Apps** 权限。）
- **Home background：** 主菜单的 **Home background** 按钮可选择图片，立即作为手机遥控主页背景，并上传到投影仪（`POST /api/wallpaper`），通过 Projectivy 壁纸插件 **"🔌 Projector Remote"** 使用（设置 → Projectivy settings → Appearance → Wallpaper → Launcher wallpaper）。选择自定义/插件壁纸属于 **Projectivy Premium** 功能；没有 Premium 时手机端背景仍可使用。
- **预装应用：** Netflix、Prime Video、Disney+、YouTube TV 已预装在设备上 — 未重复安装。Netflix 可运行（在新版本提示中选择 CANCEL → 登录），Prime Video 现在打开真正的登录页而不是 stub claim 页面，Disney+ 与 YouTube TV 正常启动。

**搬到别处 / 更换 Wi-Fi？** 无需重新配置。应用会自动感知新网络：二维码浮层自动重绘为投影仪的新 IP（断网时显示 "No Wi-Fi" 提示卡片），常驻通知同步更新，HTTP 服务器继续监听所有网卡。只需手机和投影仪在同一个局域网/热点下 — **不需要互联网连接**。在投影仪上连接新 Wi-Fi（设置 → 网络）后，用手机重新扫描二维码即可。若访客 Wi-Fi 开启了 AP 隔离（禁止设备间互访），任何遥控方式都无法连接。

二维码仅在 Projectivy 主屏幕显示，不拦截触摸，按当前 IP 动态生成，重启后自动恢复（AccessibilityService + `SYSTEM_ALERT_WINDOW` + 前台服务）。按键通过 `app_process`（shell 权限）辅助进程调用 `InputManager.injectInputEvent` 注入，Home/Back/Power 与真实遥控一致。**电脑可以关机。** 使用 `setup.bat` 或 `adb install -r qr-app/PhoneRemoteQR.apk` 安装。完整说明见 [`remote/README.md`](remote/README.md)。

---

## 结果

| 指标 | 之前 | 之后 |
|---|---|---|
| 可用内存（`MemAvailable`，空闲） | ~523 MB | **~569 MB** |
| MemFree（空闲） | 45 MB | ~154 MB |
| `/data` 已用 | 622 MB（17%） | 1.1 GB（30%） |
| 第三方应用 | 5 | 12（新增 6 个 + Developer Tools） |
| 已禁用 OEM 包 | 1（`com.android.mtp`，出厂即禁用） | 15 |
| 重启后 ADB | 不可用 | 约 10 秒自动重连 |
| 默认桌面 | OEM desktop | Projectivy Launcher |

详细版本、耗时与还原清单：**[`docs/RESULTS.md`](docs/RESULTS.md)**

---

## 安全、还原与免责声明

- 不刷固件、不写系统分区、不永久 root。全部通过 ADB + `pm disable-user` + `settings put` 完成，均可还原（`debloat.ps1 -Batch restore`、`adb uninstall`、动画恢复 1.0）。
- **切勿刷入其他型号/版本的固件** —— "HY300/HY320" 涵盖多种不同 SoC（Allwinner H713/H726、RK3326）与主板。
- 禁用 OEM 桌面可还原：`adb shell pm enable com.shzhtxcz.txbox.launcher`。
- 修改前请备份基线数据。
- 按现状提供，无任何担保；操作风险由你自行承担。

## 致谢

**Sento Minh** — 项目作者（设备配置、测试、脚本与文档）。

第三方应用归各自作者所有：Projectivy Launcher（Spocky）、SmartTube（yuliskov）、Moonlight（moonlight-stream）、VLC（VideoLAN）、Aurora Store（AuroraOSS）、Activity Launcher（ActivityLauncher）、Developer Tools（Roy Solberg）、Apollo/Sunshine（LizardByte 及贡献者）。

## 问答

**是否使用了 AI？** 是 —— AI 被用作研究、测试自动化和文档撰写的助手。所有步骤均在真实设备上执行并验证。

更多问答见 **[`docs/QNA.md`](docs/QNA.md)**。
