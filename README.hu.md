# Smart_Projector (TXCZ / Rockchip RK3326, Android 11) — ADB feloldás, tisztítás és streaming / UI frissítés

[English](README.md) · [Tiếng Việt](README.vi.md) · **Magyar** · [中文](README.zh.md)

Gyakorlati, **teljesen visszafordítható** útmutató, amivel egy névtelen **TXCZ „Smart_Projector”** projektorból (Rockchip **RK3326**, Android **11.0 / SDK 28**, **1 GB RAM / 8 GB**, 1024×600) gyors, tiszta, streamingre képes Android TV eszközt csinálunk — tesztelt firmware: **`eng.20241220.172930`** (`userdebug`, `ro.adb.secure=0`).

> Készítette: **Sento Minh** (2026) · MIT licenc · minden lépés visszafordítható, nincs firmware-flash, nincs állandó root.

---

## Rövid összefoglaló

| Lépés | Mit tettünk | Eredmény |
|---|---|---|
| 1 | Megnyitottuk a rejtett **Fejlesztői beállításokat** (Beállítások → Other settings → More settings → Device preferences → About → **Version number** többszöri kattintás, vagy a PC-s segédoldal a Chrome-ban) | ADB Wi-Fi-n az **5555** porton |
| 2 | `adb connect <ip>:5555` a Windows PC-ről (`adb root` is működik) | Teljes shell, telepítés/törlés, beállítások |
| 3 | Új UI + streaming appok telepítése ADB-vel | **Projectivy Launcher 4.74** (alap Home), **SmartTube 32.99**, **Moonlight 12.2**, **VLC 3.7.1**, **Aurora Store 4.8.6**, **Activity Launcher 1.9.2**, **Developer Tools 2.1.2** |
| 4 | OEM OTA / gyári teszt / OEM áruházak / OEM launcher kikapcsolása `pm disable-user`-rel (15 csomag, visszafordítható) | Kevesebb szemét, nincs véletlen OTA, a Projectivy újraindítás után is Home marad |
| 5 | 1 GB RAM-ra hangolás (0,5× animációk, csomagellenőrzés ki, időzóna stb.) | Simább UI, szabad RAM ~523 MB → **~569 MB** (MemAvailable, idle) |
| 6 | **Moonlight** párosítása a PC-n futó **Apollo (Sunshine)** szerverrel | PC megtalálva, párosítva `Project 1GB` néven |

**Fontos:** a firmware Android 11.0-t ír, de az SDK valójában **28 (Android 9)**, és csak **32 bites `armeabi-v7a`** userspace van → 32 bites / régebbi APK-kat használj. Az 5555-ös port csak USB debugging bekapcsolása után nyílt meg. A `cmd package set-home-activity` önmagában nem maradt meg reboot után — az OEM launcher letiltása oldotta meg. A `screencap` ezen a ROM-on üres fájlt ad.

---

## Egykattintásos telepítés (Windows)

Nyisd meg duplán a repo gyökerében lévő **`setup.bat`** fájlt, és csak a **projektor IP-címét** kell beírni — minden más automatikus:

1. Megkeresi az ADB-t (`platform-tools\adb.exe` a repo mellett, PATH-on, vagy automatikusan letölti az Android platform-tools-t).
2. Lefuttatja az `adb connect <ip>:5555` parancsot, és megvárja, hogy a projektor válaszoljon (`device`).
3. Kiinduló állapot mentése (`baseline\`), beállítások alkalmazása (oldalsó telepítés engedélyezve, csomagellenőrző ki, 0,5× animációk, 24 órás óra, automatikus idő/időzóna).
4. Telepíti az appokat az `apks\` mappából — a hiányzó APK-kat automatikusan letölti a hivatalos URL-ről; a már telepített appokat kihagyja. Telepíti a `qr-app\PhoneRemoteQR.apk` alkalmazást is (közvetlen távirányító + QR-átlap).
5. Lefuttatja a visszafordítható debloat listát, a **Projectivy**-t állítja be Home-nak (OEM desktop letiltva), és engedélyezi a kisegítő szolgáltatásokat.
6. Megadja az átlap engedélyt; a **QR-kód megjelenik a főképernyő jobb felső sarkában**. A távirányító weboldalt **maga a projektor** szolgálja ki: `http://<projektor-ip>:8090/` — nem kell PC-s szerver, nem kell Python, a PC kikapcsolható.

A `remote\start-remote.bat` (régi PC-s közvetítő) opcionális tartalékként továbbra is működik, és bekéri a projektor IP-jét.

Feltétel: a projektoron már be van kapcsolva az USB debugging (1. lépés lent), és a telefon ugyanazon a Wi-Fi-n van, mint a projektor.

---

## Eszköz adatai

| Elem | Érték |
|---|---|
| Model (`ro.product.model`) | `Smart_Projector` |
| Device | `rk3326_industry` (`ro.txcz.model=rk3326_en_PaoTong`) |
| SoC | **Rockchip RK3326** — 4× Cortex-A35 (ARMv8, 32 bites userspace) |
| GPU | ARM Mali-G31 |
| RAM / tárhely | 1 GB (`MemTotal 997,564 kB`) / 8 GB eMMC (`/data` 3,8 GB) |
| Kijelző | 1024×600, sűrűség 160 |
| OS | Android **11.0**, `ro.build.version.sdk=28` |
| Build | `11 PI eng.20241220.172930 test-keys`, `rk3326_industry-userdebug` |
| Biztonsági kapcsolók | `ro.debuggable=1`, `ro.adb.secure=0`, `service.adb.tcp.port=5555` |
| OEM | **TXCZ** — Shenzhen Tian Xing Chuang Zhan Electronic Co., Ltd. (OUI `CC:F3:05`) |
| Tükrözés | QuickShare (Bozee) `com.bozee.usbdisplay`; AirPlay: `QuickShare_xxxx`, `AppleTV3,2`, `AirTunes/211.3` (RTSP 42167, HTTP 38400) |

Részletek, portszkennelés, gyári csomaglista: **[`docs/DEVICE_INFO.md`](docs/DEVICE_INFO.md)**

---

## Repó tartalma

```
README.md (EN) · README.vi.md · README.hu.md · README.zh.md
LICENSE
docs/      DEVICE_INFO.md · ADB_UNLOCK.md · DEBLOAT.md · RESULTS.md · QNA.md
pc-helper/ start-server.bat · server.py · site/index.html  (ADB segédoldal, készítette: Sento Minh)
scripts/   debloat.ps1 · adb_ui.py
```
Harmadik felek APK-it nem terjesztjük; a segédoldal a hivatalos letöltési oldalakra mutat.

---

## 1. lépés — Fejlesztői beállítások és ADB bekapcsolása

**Gyári útvonal (ezen a firmware-en működik):** a kivetítőn: **Settings → Other settings → More settings → Device preferences → About** → kattints a **Version number / Build number** sorra sokszor (7–20). Ezen az egységen ezt írja: *„already a developer”* (az eng build már fejlesztői módban van). Lépj vissza, nyisd meg a **Developer options** menüt, kapcsold be az **USB debugging** és a **Network debugging / ADB debugging** opciókat.

Más firmware-verziókon eltérhet a menü neve; próbáld még:
- **Settings → Other → Developer options**
- Gyári Android: **Settings → System → About → Build number ×7 → System → Developer options → USB debugging / Wireless debugging**

**Vagy használd a PC-s segédoldalt:** Az Androidon nincs USB autorun. Egy Chrome-ban megnyitott helyi weboldal kattintható `intent://` linkekkel nyitja meg a rejtett Beállításokat:

```powershell
cd pc-helper
start-server.bat        # vagy: python server.py
```
Nyisd meg a kiírt címet (`http://<PC-IP>:8080`) a kivetítő **Chrome** böngészőjében, és nyomd meg a gombokat:
- **Open Android TV Settings** → `intent://com.android.tv.settings/#Intent;scheme=android-app;end`
- **Open TvSettings (explicit)** → `com.android.tv.settings/.MainSettings`
- **Open Developer Options (action)** → `android.settings.APPLICATION_DEVELOPMENT_SETTINGS`
- **Open Developer Options (AOSP class)** → `com.android.settings/.Settings$DevelopmentSettingsDashboardActivity`
- **Install unknown apps** → `android.settings.MANAGE_UNKNOWN_APP_SOURCES`

**ADB ellenőrzése:**
```bash
adb connect <projektor-ip>:5555
adb devices            # <projektor-ip>:5555   device
adb shell getprop ro.product.model     # Smart_Projector
adb root               # userdebug builden működik
```
ADB újraindítás után ~10 másodperccel automatikusan újracsatlakozik. Részletek és hibaelhárítás: **[`docs/ADB_UNLOCK.md`](docs/ADB_UNLOCK.md)**

---

## 2. lépés — Appok telepítése ADB-vel

PC-ről: `adb install -r file.apk`. Ha egy nagy APK elakad a *„Performing Streamed Install”* üzenetnél:
```bash
adb push app.apk /data/local/tmp/app.apk
adb shell pm install -r /data/local/tmp/app.apk
adb shell rm /data/local/tmp/app.apk
```

| App | Csomag | Verzió | Hivatalos letöltés |
|---|---|---|---|
| Projectivy Launcher | `com.spocky.projengmenu` | 4.74 | `github.com/spocky/miproja1/releases` |
| SmartTube (*armeabi-v7a*) | `org.smarttube.stable` | 32.99 | `github.com/yuliskov/SmartTube/releases` |
| Moonlight | `com.limelight` | 12.2 | `github.com/moonlight-stream/moonlight-android/releases` |
| VLC (*armeabi-v7a*) | `org.videolan.vlc` | 3.7.1 | `get.videolan.org/vlc-android/3.7.1/VLC-Android-3.7.1-armeabi-v7a.apk` |
| Aurora Store | `com.aurora.store` | 4.8.6 | `auroraoss.com/downloads/AuroraStore/Latest/latest.apk` |
| Activity Launcher | `de.szalkowski.activitylauncher` | **1.9.2** (régi build) | `github.com/ActivityLauncher/ActivityLauncher/releases` |
| Developer Tools | `com.roysolberg.android.developertools` | 2.1.2 | `github.com/roys/java-android-developertools` → `misc/release/` |

**ABI figyelmeztetés:** az eszköz csak 32 bites `armeabi-v7a`. Az F-Droid-os VLC 3.7.0 APK (`org.videolan.vlc_13070208.apk`) `INSTALL_FAILED_NO_MATCHING_ABIS` hibával elhasalt, mert csak `lib/x86_64`-et tartalmazott; a hivatalos VideoLAN `armeabi-v7a` APK működik. Az Activity Launcher 2.5.1 (target SDK 37) *„problem parsing the package”* hibát ad — használd az 1.9.2-t.

---

## 3. lépés — Tisztítás és launcher csere (visszafordítható)

```powershell
adb shell pm list packages -f > packages-baseline.txt
adb shell getprop > getprop-baseline.txt

powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch 1        # OTA + gyári tesztek
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch print    # nyomtatás/könyvjelzők
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch 2        # OEM AppStore + Flymarket
powershell -ExecutionPolicy Bypass -File scripts/debloat.ps1 -Batch launcher # OEM desktop
```

Kikapcsolt csomagok (`pm disable-user --user 0`):

| Csoport | Csomagok | Szerep |
|---|---|---|
| 1 | `com.sszztxr.oott`, `com.txcz.update`, `android.rockchip.update.service` | OTA / System Upgrade / System Update |
| 1 | `com.rockchip.devicetest`, `com.cghs.stresstest`, `com.shzhtxcz.txcz.test`, `com.android.egg` | Gyári tesztek + easter egg |
| print | `com.android.bips`, `com.android.printspooler`, `com.android.printservice.recommendation`, `com.android.bookmarkprovider` | Nyomtatás / könyvjelzők |
| 2 | `com.sszztxr.app`, `com.simple.appstore.flymarket` | OEM „AppStore” (system UID) és Flymarket |
| launcher | `com.shzhtxcz.txbox.launcher` | OEM „desktop” launcher |

**Szándékosan megtartva:** `com.shzhtxcz.txbox`, `com.bozee.usbdisplay` (QuickShare/AirPlay), `com.android.tv.settings`, Google Play/GMS, Netflix, YouTube TV, Disney+, Prime Video.

Új Home + engedélyek:
```bash
adb shell cmd package set-home-activity --user 0 com.spocky.projengmenu/.ui.home.MainActivity
adb shell settings put secure enabled_accessibility_services com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService
adb shell settings put secure accessibility_enabled 1
adb shell settings put secure enabled_notification_listeners com.spocky.projengmenu/com.spocky.projengmenu.services.notification.NotificationListener
adb shell pm disable-user --user 0 com.shzhtxcz.txbox.launcher
```

Rendszerhangolás:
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
adb shell setprop persist.sys.timezone Europe/Budapest
```
Teljes táblázatok és visszaállítás: **[`docs/DEBLOAT.md`](docs/DEBLOAT.md)**

---

## 4. lépés — Moonlight + Apollo (Sunshine) a PC-n

1. PC-n telepítsd/indítsd az **Apollo**-t (a Sunshine fork: `sunshine.exe`, `ApolloService`, web UI `https://localhost:47990`, portok 47984/47989/47990/48010, NVENC HEVC).
2. A kivetítőn nyisd meg a **Moonlight**-ot → megtalálja a PC-t → válaszd ki → megjelenik egy **4 jegyű PIN**.
3. A PC-n nyisd meg a `https://localhost:47990/pin` oldalt, jelentkezz be, írd be a PIN-t (az eszköz neve pl. `Project 1GB`).
4. Kész — a Moonlight streameli a PC asztalát/alkalmazásait/játékait.

Ha a PIN túl későn érkezik, vagy a párbeszédablak bezárult: `Out of order call to getservercert` hiba — indítsd újra a párosítást.

---

## 5. lépés — Közvetlen telefonos távirányító QR-kóddal a főképernyőn (PC nélkül)

Egy kis alkalmazás (`com.sentominh.qrremote`, „Projector Remote”) **magán a projekktoron fut**, és **QR-kódot jelenít meg a Projectivy főképernyő jobb felső sarkában**. Olvasd be a telefon kamerájával (azonos Wi-Fi) → a telefon böngészője megnyitja a `http://<projektor-ip>:8090/` címet, amit **maga a projektor** szolgál ki:

- D-pad (nyomva tartás ismétel), OK, Back, Home, Recents, Menu, Info
- Power (koppintás; hosszan = bekapcsolási menü), hangerő +/−, némítás, média előző/lejátszás/következő
- App gyorsgombok: Projectivy, SmartTube, YouTube TV, Netflix, Disney+, Prime Video, VLC, Moonlight, Aurora Store, Chrome, Settings
- Szövegbevitel a kivetítőn, link megnyitása Chrome-ban
- **Adaptív, élő kontextus:** a telefon oldal 1,2 másodpercenként lekéri a `/api/context` végpontot — média appokban (SmartTube, YouTube TV, Netflix, Disney+, Prime, VLC, Moonlight) az apprács eltűnik, a kereső/szövegbevitel a tetejére kerül, és ha szerkeszthető mező van (pl. SmartTube keresés), „Search / type in <app>" felirattal kiemelődik (a szöveget `ACTION_SET_TEXT`-tel írja be, ékezetekkel is); párbeszédablaknál (Allow/Deny, OK/Cancel, kikapcsolási kérdés…) egy **„Action on projector"** kártya jeleníti meg a felismert gombokat, amelyekre koppintva `POST /api/click` közvetlenül az adott gombot nyomja meg; a fejléc alatti sáv mutatja az aktív alkalmazást és profilt.

**SmartTube és Moonlight (a készüléken tesztelve):**
- **A SmartTube Send most valóban keres:** gépeléskor csak a címkejavaslatok frissülnek, a videókeresést a nagyító gomb indítja. A telefonos küldés most szükség esetén megnyitja a SmartTube keresőt (főképernyőről vagy lejátszóból is), beírja a szöveget és megnyomja a kereső gombot — az eredmények a TV billentyűzetével is megjelennek. A **SmartTube hub** kártyán „Open search" / „Type to search" gombok vannak.
- **Moonlight hub:** a szövegmezőt **Select** (OK) és **PC list / Back** gombok váltják; a Moonlight kérdései („NO / YES") nagy gombokként jelennek meg az „Action on projector" kártyán. A képernyő-billentyűzet (IME) már nem írja felül az észlelt alkalmazást. (Ha a stream „Failed to start Desktop (403)" hibát ad, adj **Launch Apps** jogot a párosított kliensnek az Apollo webes felületén → Clients.)
- **Home background:** a főmenü **Home background** gombjával választott kép azonnal a telefonos távirányító főmenüjének háttere lesz, és feltöltődik a projekktorra (`POST /api/wallpaper`) a Projectivy **„🔌 Projector Remote"** wallpaper-pluginjához (Beállítások → Projectivy settings → Appearance → Wallpaper → Launcher wallpaper). Egyéni/plugin háttérkép választása **Projectivy Premium** funkció; Premium nélkül a távirányító háttere akkor is működik.
- **Előtelepített appok:** a Netflix, Prime Video, Disney+, YouTube TV már gyárilag fent van — nem telepítettünk duplikátumot. A Netflix fut (CANCEL az update kérdésre → bejelentkezés), a Prime Video a valódi bejelentkező képernyőt nyitja a stub claim oldal helyett, a Disney+ és a YouTube TV rendben indul.

**Másik helyszín / másik Wi-Fi?** Semmit sem kell újrabeállítani. Az alkalmazás automatikusan felismeri az új hálózatot: a QR-átlátszó réteg újrarajzolódik az új projekktor-IP-vel (offline állapotban „No Wi-Fi" kártyát mutat), az állandó értesítés is frissül, a HTTP-szerver pedig tovább figyel minden interfészen. Csak arra van szükség, hogy a telefon és a projektor ugyanazon a LAN-on/hotspot-on legyen — **internetkapcsolat nem kell**. Csatlakoztass a projektort az új Wi-Fi-hez (Beállítások → Hálózat), majd olvasd be újra a QR-kódot a telefonnal. A vendég Wi-Fi / AP-isolation (amely tiltja az eszközök közötti forgalmat) minden távirányítót blokkol.

A QR csak a Projectivy főképernyőn látszik, nem fogad érintést, a saját IP-jéből generálódik, és újraindítás után automatikusan visszatér (AccessibilityService + `SYSTEM_ALERT_WINDOW` + előtér-szolgáltatás). A gombok egy `app_process` segéden (shell uid) keresztül `InputManager.injectInputEvent`-tel mennek, így a Home/Back/Power is úgy működik, mint a valódi távirányítón. **A PC kikapcsolható.** Telepítés: `setup.bat` vagy `adb install -r qr-app/PhoneRemoteQR.apk`. Részletek: [`remote/README.md`](remote/README.md).

---

## Eredmények

| Mutató | Előtte | Utána |
|---|---|---|
| Szabad RAM (`MemAvailable`, idle) | ~523 MB | **~569 MB** |
| MemFree (idle) | 45 MB | ~154 MB |
| `/data` használt | 622 MB (17%) | 1,1 GB (30%) |
| Harmadik féltől származó app | 5 | 12 (6 új + Developer Tools) |
| Kikapcsolt OEM csomag | 1 (`com.android.mtp`, gyári) | 15 |
| ADB reboot után | nem volt | ~10 mp alatt újracsatlakozik |
| Alap Home | OEM desktop | Projectivy Launcher |

Részletek, verziók, időzítések, visszaállítási lista: **[`docs/RESULTS.md`](docs/RESULTS.md)**

---

## Biztonság, visszaállítás és felelősségkizárás

- Nincs firmware-flash, nincs rendszerpartíció-írás, nincs állandó root. Minden ADB-vel, `pm disable-user`-rel és `settings put`-tal történik, és visszafordítható (`debloat.ps1 -Batch restore`, `adb uninstall`, animációk vissza 1.0-ra).
- **Soha ne flashelj más modellhez/variánshoz tartozó firmware-t** — a „HY300/HY320” név több különböző SoC-ot (Allwinner H713/H726, RK3326) és alaplapot takar.
- Az OEM launcher letiltása visszafordítható: `adb shell pm enable com.shzhtxcz.txbox.launcher`.
- Előtte mentsd el a kiinduló állapotot.
- Semmilyen garancia nincs; a módosításokat saját felelősségedre alkalmazod.

## Köszönet

**Sento Minh** — a projekt szerzője (beállítás, tesztelés, scriptek, dokumentáció).

A harmadik féltől származó appok a szerzőik tulajdonai: Projectivy Launcher (Spocky), SmartTube (yuliskov), Moonlight (moonlight-stream), VLC (VideoLAN), Aurora Store (AuroraOSS), Activity Launcher (ActivityLauncher), Developer Tools (Roy Solberg), Apollo/Sunshine (LizardByte és közreműködők).

## Kérdések és válaszok

**Használtatok AI-t?** Igen — az AI asszisztensként segített a kutatásban, a tesztelés automatizálásában és a dokumentáció megírásában. Minden lépést a valódi eszközön hajtottunk végre és ellenőriztünk.

További kérdések: **[`docs/QNA.md`](docs/QNA.md)**
