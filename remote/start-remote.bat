@echo off
setlocal
cd /d "%~dp0"
echo ============================================================
echo  Smart_Projector / TXCZ RK3326 - Phone Remote Server
echo ============================================================
where python >nul 2>nul
if errorlevel 1 (
  echo [!] Python 3 was not found in PATH. Install Python 3 and run this file again.
  pause
  exit /b 1
)
if not exist config.json (
  echo [!] config.json not found - creating one.
  > config.json echo {
  >> config.json echo   "adb_path": "adb",
  >> config.json echo   "device": "192.168.1.50:5555",
  >> config.json echo   "port": 8090
  >> config.json echo }
  echo Edit config.json: set "device" to your projector IP:5555 and "adb_path" to adb.exe
  echo Then run this file again.
  pause
  exit /b 1
)
echo Starting remote server...
echo Scan the QR code on the projector or open the printed URL on your phone.
echo Keep this window open.
echo.
python remote_server.py
pause
