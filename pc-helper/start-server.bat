@echo off
setlocal
cd /d "%~dp0"
echo ============================================================
echo  Smart_Projector / TXCZ RK3326 - ADB helper page (PC side)
echo ============================================================
where python >nul 2>nul
if errorlevel 1 (
  echo [!] Python 3 was not found in PATH. Install Python 3 and run this file again.
  pause
  exit /b 1
)
echo.
echo Starting local web server...
echo Look for the line:  Open this URL ... http://YOUR-PC-IP:8080
echo Type that address in the projector's Chrome browser.
echo Keep this window open while you use the helper page.
echo.
python server.py %*
pause
