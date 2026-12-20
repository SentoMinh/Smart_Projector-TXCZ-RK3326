@echo off
setlocal EnableExtensions EnableDelayedExpansion
title Smart_Projector - One-Click Setup
cd /d "%~dp0"

echo ============================================================
echo  Smart_Projector / TXCZ RK3326 - One-Click Setup
echo ============================================================
echo.
echo  Requirements:
echo   - Projector ON, connected to the same network as this PC
echo   - USB debugging / ADB enabled on the projector
echo     (Settings -^> Other settings -^> More settings -^>
echo      Device preferences -^> About -^> tap Version number many times)
echo.
echo  The ONLY thing you type is the projector IP address.
echo.

set "PRJ_IP="
set /p "PRJ_IP=Projector IP address (e.g. 192.168.1.50): "
if not defined PRJ_IP (
  echo No IP entered.
  pause
  exit /b 1
)
set "PRJ_IP=%PRJ_IP: =%"
for /f "tokens=1 delims=:" %%a in ("%PRJ_IP%") do set "PRJ_IP=%%a"

echo %PRJ_IP%| findstr /r /c:"^[0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*\.[0-9][0-9]*$" >nul
if errorlevel 1 (
  echo [!] "%PRJ_IP%" is not a valid IPv4 address.
  pause
  exit /b 1
)
set "DEVICE=%PRJ_IP%:5555"

rem ---------- locate adb ----------
set "ADB="
if exist "%~dp0platform-tools\adb.exe" set "ADB=%~dp0platform-tools\adb.exe"
if not defined ADB if exist "%~dp0..\platform-tools\adb.exe" set "ADB=%~dp0..\platform-tools\adb.exe"
if not defined ADB if exist "%~dp0..\..\platform-tools\adb.exe" set "ADB=%~dp0..\..\platform-tools\adb.exe"
if not defined ADB (
  for /f "delims=" %%i in ('where adb 2^>nul') do if not defined ADB set "ADB=%%i"
)
if not defined ADB (
  echo [*] ADB not found - downloading Android platform-tools...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "try { $zip = Join-Path $env:TEMP 'platform-tools.zip'; Invoke-WebRequest -Uri 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' -OutFile $zip -UseBasicParsing; Expand-Archive -Path $zip -DestinationPath '%~dp0' -Force; Remove-Item $zip -Force -ErrorAction SilentlyContinue } catch { Write-Host ('Download failed: ' + $_.Exception.Message); exit 1 }"
  if exist "%~dp0platform-tools\adb.exe" set "ADB=%~dp0platform-tools\adb.exe"
)
if not defined ADB (
  echo [!] Could not find or download adb.exe.
  echo     Install Android platform-tools and put adb on PATH, then run again.
  pause
  exit /b 1
)
for %%F in ("%ADB%") do set "ADB_DIR=%%~dpF"
set "PATH=%ADB_DIR%;%PATH%"
echo [*] ADB: %ADB%

rem ---------- connect ----------
echo [*] Connecting to %DEVICE% ...
"%ADB%" start-server >nul 2>nul
"%ADB%" connect %DEVICE% >nul 2>nul
set /a TRIES=0
:waitadb
"%ADB%" -s %DEVICE% get-state 2>nul | findstr /c:"device" >nul
if not errorlevel 1 goto connected
set /a TRIES+=1
if %TRIES% GEQ 10 goto adbfail
ping -n 2 127.0.0.1 >nul
"%ADB%" connect %DEVICE% >nul 2>nul
goto waitadb

:adbfail
echo.
echo [!] Could not connect to %DEVICE%.
echo.
echo  Things to check:
echo   1. Projector and PC are on the same Wi-Fi / LAN.
echo   2. Developer options are enabled on the projector and
echo      "USB debugging" / "Network debugging" is ON.
echo   3. Try the helper page: run pc-helper\start-server.bat and open
echo      the printed URL in the projector's Chrome, press
echo      "Open Android TV Settings".
echo   4. Test manually:  "%ADB%" connect %DEVICE%
echo.
pause
exit /b 1

:connected
echo     Connected!
echo.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\setup.ps1" -Device "%DEVICE%" -Adb "%ADB%" -RepoRoot "%~dp0."
if errorlevel 1 (
  echo.
  echo [!] The setup script reported an error.
  pause
  exit /b 1
)
echo.
echo  Press any key to close.
pause >nul
exit /b 0
