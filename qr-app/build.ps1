# Build PhoneRemoteQR.apk without Gradle (aapt2 + javac + d8 + zipalign + apksigner)
#
# Requirements:
#   - JDK 17+ on PATH (javac, jar, keytool)
#   - Android SDK build-tools r34 (aapt2, d8.bat, zipalign, apksigner) -> -BuildTools
#   - Android platform android.jar (API 30 works)                        -> -AndroidJar
#   - ZXing core 3.5.3 jar is downloaded automatically into libs\ if missing
#
# The app is a direct phone remote for the projector:
#   - HTTP server inside the app on port 8090 (serves assets/index.html + /api/*)
#   - keys injected through a tiny persistent helper started via the device's own adbd
#   - accessibility service draws a QR (ZXing) of http://<projector-ip>:8090/ on the
#     Projectivy home screen
param(
  [string]$BuildTools = $env:ANDROID_BUILD_TOOLS,
  [string]$AndroidJar = $env:ANDROID_JAR
)
$ErrorActionPreference = "Stop"
if (-not $BuildTools -or -not (Test-Path "$BuildTools\aapt2.exe")) {
  throw "Pass -BuildTools <dir containing aapt2.exe, d8.bat, zipalign.exe, apksigner.bat> or set ANDROID_BUILD_TOOLS"
}
if (-not $AndroidJar -or -not (Test-Path $AndroidJar)) {
  throw "Pass -AndroidJar <path to platform android.jar> or set ANDROID_JAR"
}
$app = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $app
New-Item -ItemType Directory -Force -Path libs | Out-Null
$zxing = Join-Path $app "libs\zxing-core-3.5.3.jar"
if (-not (Test-Path $zxing)) {
  Write-Host "[*] Downloading ZXing core 3.5.3 ..."
  Invoke-WebRequest -Uri "https://repo1.maven.org/maven2/com/google/zxing/core/3.5.3/core-3.5.3.jar" -OutFile $zxing -UseBasicParsing
}
Remove-Item -Recurse -Force out -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path out\dex | Out-Null

& "$BuildTools\aapt2.exe" compile --dir res -o out\res.zip
& "$BuildTools\aapt2.exe" link -o out\base.apk -I $AndroidJar --manifest AndroidManifest.xml -A assets -R out\res.zip --java out\gen --auto-add-overlay

$src = @(Get-ChildItem java,out\gen -Recurse -Filter *.java | ForEach-Object { $_.FullName })
New-Item -ItemType Directory -Force -Path out\aidlgen | Out-Null
$aidlFiles = @(Get-ChildItem aidl -Recurse -Filter *.aidl | ForEach-Object { $_.FullName })
foreach ($a in $aidlFiles) {
  & "$BuildTools\aidl.exe" -I aidl -o out\aidlgen $a
  if ($LASTEXITCODE -ne 0) { throw "aidl failed: $a (build-tools must contain aidl.exe)" }
}
$src += @(Get-ChildItem out\aidlgen -Recurse -Filter *.java | ForEach-Object { $_.FullName })
& javac -encoding UTF-8 --release 8 -cp "$AndroidJar;$zxing" -d out\classes @src
if ($LASTEXITCODE -ne 0) { throw "javac failed" }
& jar cf out\classes.jar -C out\classes .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }
& "$BuildTools\d8.bat" --release --lib $AndroidJar --output out\dex out\classes.jar $zxing
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Copy-Item out\base.apk out\app-unsigned.apk
python -c "import zipfile; z=zipfile.ZipFile(r'out\app-unsigned.apk','a',zipfile.ZIP_DEFLATED); z.write(r'out\dex\classes.dex','classes.dex'); z.close()"
if ($LASTEXITCODE -ne 0) { throw "failed to add classes.dex" }

& "$BuildTools\zipalign.exe" -f -p 4 out\app-unsigned.apk out\app-aligned.apk
$keystore = Join-Path $app "debug.keystore"
if (-not (Test-Path $keystore)) {
  & keytool -genkeypair -keystore $keystore -alias qr -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname "CN=Phone Remote QR, O=Smart_Projector, C=VN"
}
& "$BuildTools\apksigner.bat" sign --ks $keystore --ks-key-alias qr --ks-pass pass:android --key-pass pass:android --out out\PhoneRemoteQR.apk out\app-aligned.apk
& "$BuildTools\apksigner.bat" verify --print-certs out\PhoneRemoteQR.apk
Write-Host "Built: $app\out\PhoneRemoteQR.apk"
