# Smart_Projector (TXCZ RK3326, Android 11) - reversible debloat / setup script
# Tested on: ro.product.model=Smart_Projector, ro.build.display.id=eng.20241220.172930,
#            ro.product.device=rk3326_industry, Android 11 (SDK 28), 1 GB RAM / 8 GB
#
# Requires: adb connected ->  adb connect <projector-ip>:5555
# Pass -Device <projector-ip>:5555  (or set the ADB_DEVICE environment variable).
#
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\debloat.ps1 -Device <projector-ip>:5555 -Batch 1
#   powershell -ExecutionPolicy Bypass -File .\debloat.ps1 -Device <projector-ip>:5555 -Batch 2
#   powershell -ExecutionPolicy Bypass -File .\debloat.ps1 -Device <projector-ip>:5555 -Batch launcher
#   powershell -ExecutionPolicy Bypass -File .\debloat.ps1 -Device <projector-ip>:5555 -Batch print
#   powershell -ExecutionPolicy Bypass -File .\debloat.ps1 -Device <projector-ip>:5555 -Batch restore
#
# Every change is `pm disable-user --user 0 <package>` -> fully reversible with `pm enable`.
# Nothing is uninstalled or erased.

param(
  [string]$Device = $env:ADB_DEVICE,
  [string]$Adb = $(if ($env:ADB_PATH) { $env:ADB_PATH } else { "adb" }),
  [ValidateSet("1","2","launcher","print","restore","list")]
  [string]$Batch = "1"
)

if (-not $Device) {
  Write-Error "Pass -Device <projector-ip>:5555 or set the ADB_DEVICE environment variable."
  exit 1
}

$batches = @{
  # OTA updaters + factory test tools (safe to disable)
  "1" = @(
    "com.sszztxr.oott",                 # "System Upgrade" - OTA splash (system UID)
    "com.txcz.update",                  # FotaUpdate - "System Update" 5.28
    "android.rockchip.update.service",  # Rockchip "System Update" 1.8.2
    "com.rockchip.devicetest",          # "DeviceTest" factory app
    "com.cghs.stresstest",              # "Stresstest for rockchip"
    "com.shzhtxcz.txcz.test",           # "txcz_produce" factory test
    "com.android.egg"                   # Android easter egg
  )
  # OEM app stores (CH Play / Aurora Store / adb install remain available)
  "2" = @(
    "com.sszztxr.app",                  # OEM "AppStore" (txcz_app, runs as system UID)
    "com.simple.appstore.flymarket"     # Flymarket "GetApp" third-party store
  )
  # Replace the OEM launcher with Projectivy as the only HOME app
  "launcher" = @(
    "com.shzhtxcz.txbox.launcher"       # OEM "desktop" launcher
  )
  # Printing/bookmark leftovers that no projector needs
  "print" = @(
    "com.android.bips",
    "com.android.printspooler",
    "com.android.printservice.recommendation",
    "com.android.bookmarkprovider"
  )
}

function Invoke-Adb([string[]]$CmdArgs) {
  & $Adb -s $Device @CmdArgs 2>&1 | Out-String
}

if ($Batch -eq "restore") {
  $all = $batches.Values | ForEach-Object { $_ } | Select-Object -Unique
  foreach ($p in $all) {
    $r = Invoke-Adb @("shell", "pm enable $p")
    "{0,-38} {1}" -f $p, $r.Trim()
  }
  "NOTE: if you re-enable com.shzhtxcz.txbox.launcher, run: adb shell cmd package set-home-activity --user 0 com.spocky.projengmenu/.ui.home.MainActivity"
  return
}

if ($Batch -eq "list") {
  Invoke-Adb @("shell", "pm list packages -d; echo ---; pm list packages -3")
  return
}

foreach ($p in $batches[$Batch]) {
  $r = Invoke-Adb @("shell", "pm disable-user --user 0 $p")
  "{0,-38} {1}" -f $p, $r.Trim()
}
