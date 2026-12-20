# Q&A

### Which projector is this?
A no-name Android projector sold under many names. The system identifies itself as
`Smart_Projector` (`ro.product.model`), device `rk3326_industry`, vendor model
`rk3326_en_PaoTong`, built by **TXCZ** (Shenzhen Tian Xing Chuang Zhan Electronic Co., Ltd.)
on a **Rockchip RK3326** SoC with Android 11.0 (SDK 28), 1 GB RAM, 8 GB storage and a
1024×600 display. Firmware build: `eng.20241220.172930 test-keys`.

### Will these steps work on my HY300 / HY320 / other cheap projector?
Code-named models are often unrelated: "HY300" units exist with Allwinner H713, Rockchip
RK3326 or Allwinner H726 SoCs, and the firmwares differ. Use this guide if your device
reports the same model/build/SoC; otherwise treat it as a reference only.
**Never flash files from another model.**

### How do I open Developer options on this firmware?
Settings → Other settings → More settings → Device preferences → About → click
**Version number / Build number** many times (7–20). On this unit a toast said
*"already a developer"* because it is an eng/userdebug build. Go back and open
**Developer options**. Names/paths can differ on other firmware versions; the stock
Android route is Settings → System → About → tap **Build number** 7 times.

### Do I need to install any app first?
No. Android 10+ lets Chrome (and apps) launch hidden Settings screens through
`intent://` links on a web page. The PC helper page (`pc-helper/start-server.bat`)
provides buttons for those intents and can be opened from the projector's Chrome.
An alternative is installing *Activity Launcher* or *Developer Tools* from CH Play
or via ADB.

### Why was there no "Allow USB debugging" prompt?
This firmware has `ro.adb.secure=0`; once debugging is enabled the device accepts ADB
on port 5555 from the LAN without a confirmation dialog.

### Why does the guide say the projector is 32-bit?
`ro.product.cpu.abilist` reports only `armeabi-v7a,armeabi`. Use `armeabi-v7a` APKs.
For example, the F-Droid VLC APK we tried was x86_64-only; the official VideoLAN
`VLC-Android-3.7.1-armeabi-v7a.apk` works.

### Why did a modern APK fail with "There was a problem parsing the package"?
The ROM is API 28 underneath. Prefer older/leaner builds (Activity Launcher 1.9.2,
Developer Tools 2.1.2) and APKs targeting Android 11 or lower.

### Why did pressing Home show a chooser after reboot?
The ROM ignored the default-home preference after reboot. Disabling the OEM launcher
(`com.shzhtxcz.txbox.launcher`) with `pm disable-user` leaves Projectivy as the only
HOME app. Re-enable with `pm enable com.shzhtxcz.txbox.launcher` if you want it back.

### How do I undo everything?
Every change is reversible: `pm enable <package>`, `adb uninstall <package>`,
and restoring the default animation scales to 1.0. See `docs/RESULTS.md` → Restore checklist.
No firmware was flashed and no system partition was modified.

### Is the projector rooted?
No permanent root or su was installed. The stock build is `userdebug` and
`ro.debuggable=1`, so `adb root` gives a root shell on demand; after a reboot adbd
starts as `shell` again until you run `adb root`.

### Was AI used for this project?
Yes — AI was used as an assistant for research, test automation and drafting the
documentation. Every step was executed and verified on the real device by Sento Minh.

### Does the phone remote need the PC / Python?
No. The current version runs the HTTP server **inside the projector** (`http://<projector-ip>:8090/`,
app `com.sentominh.qrremote`) and injects keys through a small helper started via the
projector's own adbd. The PC is only needed to install the APK over ADB. The older
`remote/remote_server.py` PC relay is kept as an optional fallback.

### Can the remote adapt to what is on the projector screen? Is that possible?
Yes. The remote's accessibility service reads the visible window tree
(`canRetrieveWindowContent=true`) and publishes `GET /api/context` with the foreground
app, whether an editable text field is present and which dialog buttons are showing. The
phone page polls it every 1.2 s: media apps hide the app grid and move the search box to
the top, a detected text field is highlighted and filled directly via `ACTION_SET_TEXT`
(unicode works), and any detected dialog (`Allow/Deny`, `OK/Cancel`, the power-off prompt…)
appears as big buttons that click that exact node via `POST /api/click`.
Limitation: screens drawn only to a Surface/canvas (e.g. a Moonlight stream) expose no
accessibility nodes, so those still get app-level adaptation only.

### What happens if I move the projector to another location with a different Wi-Fi?
Nothing to reconfigure. The app detects the new network automatically and redraws the QR
overlay (plus the persistent notification and `GET /api/status`) with the new IP, shows a
"No Wi-Fi" card while offline, and works on any LAN or phone hotspot without internet.
Just connect the projector to the new Wi-Fi once (Settings → Network) and rescan the QR
code with the phone. Guest/isolated Wi-Fi that blocks device-to-device traffic won't work.

### Why did SmartTube's Send not search (clicked a video / only showed suggestions)?
SmartTube only refreshes autocomplete tags while text changes; its search starts from the
magnifier button, and with the TV keyboard (IME) open it skips video search entirely.
Also the phone used to fall back to `adb input text` when no text field was focused, which
typed random keys into SmartTube's home screen. Now: the IME window is ignored by context
detection (SmartTube stays the detected app), sending text on SmartTube opens search if
needed, sets the text with `ACTION_SET_TEXT`, then clicks `lb_search_bar_search_orb` — so
results always appear. In any other app without a text field, `/api/text` returns a clear
error instead of injecting keys.

### Why does Moonlight show "Failed to start Desktop (error 403)"?
That comes from Apollo on the PC, not from the projector remote: the paired client
("Project 1GB") lacks the **Launch Apps** permission. Open Apollo's web UI → Clients →
Project 1GB and enable Launch Apps (other paired devices have `perm` `0x07…`; the projector
had `0x03000000`). The remote itself works in Moonlight (D-pad/OK navigation, PC list,
`Select`, and dialog buttons like NO/YES on the Action card).

### Are Netflix, Prime Video, Disney+ and YouTube TV installed?
Yes — they were already preinstalled in `/oem/bundled_uninstall_back-app/`, so nothing was
installed again. Netflix starts (dismiss its "new version" prompt with CANCEL, then sign
in); Prime Video's stub launcher is bypassed and the remote opens its real sign-in screen;
Disney+ and YouTube TV start normally. All four have shortcuts in the phone remote.

### How do I set my own picture for the home menu?
Use the **Home background** button on the remote's main menu: the picture becomes the
remote page's home background immediately (stored on the phone) and is uploaded to the
projector for the Projectivy wallpaper-provider plugin **"🔌 Projector Remote"**. To show it
on the Projectivy home screen, select it in Settings → Projectivy settings → Appearance →
Wallpaper → Launcher wallpaper — note that Projectivy requires **Premium** for custom or
plugin wallpaper providers; the remote-side background works without Premium.

### Credits
Created by **Sento Minh** (2026).
All third-party apps and tools belong to their respective authors:
Projectivy Launcher (Spocky), SmartTube (yuliskov), Moonlight (moonlight-stream),
VLC (VideoLAN), Aurora Store (AuroraOSS), Activity Launcher (ActivityLauncher),
Developer Tools (Roy Solberg), Apollo/Sunshine (LizardByte/Apollo contributors).
