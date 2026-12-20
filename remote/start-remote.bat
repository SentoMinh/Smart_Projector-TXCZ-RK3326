@echo off
setlocal EnableExtensions
cd /d "%~dp0"
title Smart_Projector Phone Remote Server

echo ============================================================
echo  Smart_Projector / TXCZ RK3326 - Phone Remote Server
echo ============================================================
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
set "ADB_DEVICE=%PRJ_IP%:5555"
set "ADB_PATH="
if exist "%~dp0platform-tools\adb.exe" set "ADB_PATH=%~dp0platform-tools\adb.exe"
if not defined ADB_PATH if exist "%~dp0..\platform-tools\adb.exe" set "ADB_PATH=%~dp0..\platform-tools\adb.exe"
if not defined ADB_PATH if exist "%~dp0..\..\platform-tools\adb.exe" set "ADB_PATH=%~dp0..\..\platform-tools\adb.exe"

where python >nul 2>nul
if errorlevel 1 (
  echo [!] Python 3 was not found in PATH. Install Python 3 and run this file again.
  pause
  exit /b 1
)

rem Save the entered IP so the remote server will have it ready next time
powershell -NoProfile -ExecutionPolicy Bypass -Command "$a = $env:ADB_PATH; if (-not $a) { $a = 'adb' }; [ordered]@{ adb_path = $a; device = $env:ADB_DEVICE; port = 8090 } | ConvertTo-Json | Set-Content -Path '%~dp0config.json' -Encoding UTF8" >nul 2>nul

echo.
echo Starting server for projector %ADB_DEVICE% ...
echo Scan the QR code on the projector or open the URL below on your phone.
echo Keep this window open (Ctrl+C to stop).
echo.
python "%~dp0remote_server.py"
pause
