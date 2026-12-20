# One-click payload for setup.bat - assumes ADB is already connected to $Device.
# Applies settings, installs apps (downloads missing APKs), installs the direct phone
# remote app (if an APK is present / built), sets Projectivy as home and enables the
# accessibility services. No PC server is needed for the phone remote.
param(
  [Parameter(Mandatory = $true)][string]$Device,
  [string]$Adb = "adb",
  [string]$RepoRoot = (Split-Path -Parent $PSScriptRoot),
  [switch]$SkipRemoteApp
)

$ErrorActionPreference = "Continue"
if (Test-Path $RepoRoot) { $RepoRoot = (Resolve-Path $RepoRoot).Path }

function Say([string]$msg, [string]$color = "Gray") { Write-Host $msg -ForegroundColor $color }

function Run-Adb([string[]]$CmdArgs) {
  $out = & $Adb -s $Device @CmdArgs 2>&1 | Out-String
  return $out.Trim()
}

function Get-Packages() {
  $set = @{}
  $out = Run-Adb @("shell", "pm list packages")
  foreach ($line in ($out -split "`r?`n")) {
    if ($line -match "^package:(.+)$") { $set[$Matches[1].Trim()] = $true }
  }
  return $set
}

function Install-Apk([string]$path, [string]$label) {
  Say "    [*] Installing $label..."
  Run-Adb @("push", $path, "/data/local/tmp/setup.apk") | Out-Null
  $r = Run-Adb @("shell", "pm install -r /data/local/tmp/setup.apk")
  Run-Adb @("shell", "rm -f /data/local/tmp/setup.apk") | Out-Null
  if ($r -match "Success") { Say "        OK" "Green"; return $true }
  Say "        FAILED: $r" "Red"
  return $false
}

if ((& $Adb -s $Device get-state 2>&1 | Out-String).Trim() -notmatch "device") {
  Say "[!] ADB device $Device is not connected." "Red"
  exit 1
}

$apksDir = Join-Path $RepoRoot "apks"
$baseDir = Join-Path $RepoRoot "baseline"
$qrApk = Join-Path $RepoRoot "qr-app\PhoneRemoteQR.apk"
$qrApk2 = Join-Path $RepoRoot "qr-app\out\PhoneRemoteQR.apk"
New-Item -ItemType Directory -Force -Path $apksDir, $baseDir | Out-Null

Say "[1/6] Saving baseline (packages, properties, settings)..." "Cyan"
Run-Adb @("shell", "pm list packages -f") | Set-Content -Path (Join-Path $baseDir "packages.txt") -Encoding UTF8
Run-Adb @("shell", "getprop") | Set-Content -Path (Join-Path $baseDir "getprop.txt") -Encoding UTF8
Run-Adb @("shell", "settings list secure") | Set-Content -Path (Join-Path $baseDir "settings_secure.txt") -Encoding UTF8
Run-Adb @("shell", "settings list global") | Set-Content -Path (Join-Path $baseDir "settings_global.txt") -Encoding UTF8

Say "[2/6] Applying system settings (sideloading, animations 0.5x, 24h clock)..." "Cyan"
$settings = @(
  "settings put global install_non_market_apps 1",
  "settings put secure install_non_market_apps 1",
  "settings put global package_verifier_enable 0",
  "settings put global verifier_verify_adb_installs 0",
  "settings put global package_verifier_user_consent -1",
  "settings put global window_animation_scale 0.5",
  "settings put global transition_animation_scale 0.5",
  "settings put global animator_duration_scale 0.5",
  "settings put system time_12_24 24",
  "settings put global auto_time 1",
  "settings put global auto_time_zone 1"
)
foreach ($s in $settings) { Run-Adb @("shell", $s) | Out-Null }

$installed = Get-Packages

Say "[3/6] Installing apps (skips already installed, downloads missing APKs)..." "Cyan"
$apps = @(
  @{ Name = "Projectivy Launcher"; Pkg = "com.spocky.projengmenu"; File = "ProjectivyLauncher-4.74.apk"; Url = "https://github.com/spocky/miproja1/releases/download/4.74/ProjectivyLauncher-4.74-c101-xda-release.apk" },
  @{ Name = "SmartTube"; Pkg = "org.smarttube.stable"; File = "SmartTube-32.99-armeabi-v7a.apk"; Url = "https://github.com/yuliskov/SmartTube/releases/download/32.99s/SmartTube_stable_32.99_armeabi-v7a.apk" },
  @{ Name = "Moonlight"; Pkg = "com.limelight"; File = "Moonlight-12.2.apk"; Url = "https://github.com/moonlight-stream/moonlight-android/releases/download/v12.2/app-nonRoot-release.apk" },
  @{ Name = "VLC 3.7.1 (armeabi-v7a)"; Pkg = "org.videolan.vlc"; File = "VLC-3.7.1-armeabi-v7a.apk"; Url = "https://get.videolan.org/vlc-android/3.7.1/VLC-Android-3.7.1-armeabi-v7a.apk" },
  @{ Name = "Aurora Store"; Pkg = "com.aurora.store"; File = "AuroraStore-latest.apk"; Url = "https://auroraoss.com/downloads/AuroraStore/Latest/latest.apk" },
  @{ Name = "Activity Launcher 1.9.2"; Pkg = "de.szalkowski.activitylauncher"; File = "ActivityLauncher-1.9.2.apk"; Url = "https://github.com/ActivityLauncher/ActivityLauncher/releases/download/1.9.2/ActivityLauncherApp-release.apk" },
  @{ Name = "Developer Tools 2.1.2"; Pkg = "com.roysolberg.android.developertools"; File = "DeveloperTools-2.1.2.apk"; Url = "https://raw.githubusercontent.com/roys/java-android-developertools/master/misc/release/developertools-2.1.2.apk" }
)
foreach ($app in $apps) {
  if ($installed.ContainsKey($app.Pkg)) { Say "    [=] $($app.Name) already installed" "DarkGray"; continue }
  $path = Join-Path $apksDir $app.File
  if (-not (Test-Path $path) -or (Get-Item $path).Length -lt 100000) {
    Say "    [*] Downloading $($app.Name)..." "DarkGray"
    try { Invoke-WebRequest -Uri $app.Url -OutFile $path -UseBasicParsing -TimeoutSec 300 }
    catch { Say "    [!] Download failed: $($_.Exception.Message)" "Red"; continue }
  }
  if (Install-Apk $path $app.Name) { $installed[$app.Pkg] = $true }
}

# Direct phone remote app (optional APK shipped in qr-app\PhoneRemoteQR.apk or built to qr-app\out\)
if (-not $SkipRemoteApp) {
  $qrPath = $null
  if (Test-Path $qrApk) { $qrPath = $qrApk } elseif (Test-Path $qrApk2) { $qrPath = $qrApk2 }
  if ($qrPath) {
    if (-not $installed.ContainsKey("com.sentominh.qrremote")) {
      if (Install-Apk $qrPath "Projector Remote (direct phone remote + QR overlay)") {
        $installed["com.sentominh.qrremote"] = $true
      }
    } else {
      Say "    [=] Projector Remote (direct phone remote) already installed" "DarkGray"
    }
    if ($installed.ContainsKey("com.sentominh.qrremote")) {
      Run-Adb @("shell", "appops set com.sentominh.qrremote SYSTEM_ALERT_WINDOW allow") | Out-Null
    }
  } elseif ($installed.ContainsKey("com.sentominh.qrremote")) {
    Run-Adb @("shell", "appops set com.sentominh.qrremote SYSTEM_ALERT_WINDOW allow") | Out-Null
  } else {
    Say "    [!] qr-app\PhoneRemoteQR.apk not found - build it with qr-app\build.ps1 (see remote\README.md)" "Yellow"
  }
}

Say "[4/6] Reversible debloat (OEM OTA / factory tests / unused stores)..." "Cyan"
$debloat = @(
  "com.sszztxr.oott", "com.txcz.update", "android.rockchip.update.service",
  "com.rockchip.devicetest", "com.cghs.stresstest", "com.shzhtxcz.txcz.test", "com.android.egg",
  "com.android.bips", "com.android.printspooler", "com.android.printservice.recommendation", "com.android.bookmarkprovider",
  "com.sszztxr.app", "com.simple.appstore.flymarket"
)
foreach ($p in $debloat) { $r = Run-Adb @("shell", "pm disable-user --user 0 $p"); Say "    $p -> $r" }

Say "[5/6] Setting Projectivy as home / launcher + accessibility services..." "Cyan"
$homeOk = $false
if ($installed.ContainsKey("com.spocky.projengmenu")) {
  Run-Adb @("shell", "cmd package set-home-activity --user 0 com.spocky.projengmenu/.ui.home.MainActivity") | Out-Null
  $want = @("com.spocky.projengmenu/com.spocky.projengmenu.services.ProjectivyAccessibilityService")
  if ($installed.ContainsKey("com.sentominh.qrremote")) {
    $want += "com.sentominh.qrremote/com.sentominh.qrremote.HomeWatcherService"
  }
  $cur = Run-Adb @("shell", "settings get secure enabled_accessibility_services")
  if ($cur -eq "null") { $cur = "" }
  $have = @($cur -split ":" | Where-Object { $_ })
  $merged = @($have + ($want | Where-Object { $have -notcontains $_ }) | Select-Object -Unique)
  $mergedStr = $merged -join ":"
  if ($mergedStr -ne $cur) {
    Run-Adb @("shell", "settings put secure enabled_accessibility_services $mergedStr") | Out-Null
    Say "    Accessibility services updated."
  } else {
    Say "    Accessibility services already configured (left unchanged)."
  }
  Run-Adb @("shell", "settings put secure accessibility_enabled 1") | Out-Null
  Run-Adb @("shell", "settings put secure enabled_notification_listeners com.spocky.projengmenu/com.spocky.projengmenu.services.notification.NotificationListener") | Out-Null
  if ($installed.ContainsKey("com.shzhtxcz.txbox.launcher")) {
    $r = Run-Adb @("shell", "pm disable-user --user 0 com.shzhtxcz.txbox.launcher")
    Say "    com.shzhtxcz.txbox.launcher -> $r"
  }
  # relaunch home so the QR overlay attaches right away on a fresh install
  if ($installed.ContainsKey("com.sentominh.qrremote")) {
    Run-Adb @("shell", "am start -n com.spocky.projengmenu/.ui.home.MainActivity") | Out-Null
  }
  $r = Run-Adb @("shell", "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1")
  Say "    Current HOME: $r"
  $homeOk = $true
} else {
  Say "    [!] Projectivy Launcher is not installed - skipping home switch." "Yellow"
}

Say "[6/6] Phone remote summary..." "Cyan"
$lanIp = (Run-Adb @("shell", "ip -4 addr show wlan0 2>/dev/null | grep inet | head -1"))
$prjIp = ($lanIp -replace ".*inet\s+", "" -replace "/.*$", "").Trim()
if (-not $prjIp) { $prjIp = ($Device -replace ":.*$", "") }
Say "    Direct remote : http://${prjIp}:8090/   (served by the projector itself - no PC needed)"
Say "    QR overlay    : top-right of Projectivy home (scan with phone camera, same Wi-Fi)"

Say ""
Say "============================================================" "Green"
Say " SETUP FINISHED" "Green"
Say "============================================================" "Green"
Say " Projector ADB : $Device"
Say " Phone remote  : http://${prjIp}:8090/"
Say " Helper page   : run pc-helper\start-server.bat if you still need Developer Options"
Say " Revert        : powershell -File scripts\debloat.ps1 -Device $Device -Batch restore"
Say "============================================================" "Green"
