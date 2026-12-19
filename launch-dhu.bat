@echo off
setlocal
set "SDK=D:\Android\Sdk"
set "ADB=%SDK%\platform-tools\adb.exe"
set "DHU=%SDK%\extras\google\auto\desktop-head-unit.exe"
set "CFG=%SDK%\extras\google\auto\config\default_720p.ini"
if not "%~1"=="" set "CFG=%SDK%\extras\google\auto\config\%~1"

echo Checking for connected Android device...
"%ADB%" devices
echo.
echo Forwarding tcp:5277 for Android Auto Head Unit Server...
"%ADB%" forward tcp:5277 tcp:5277
if errorlevel 1 (
    echo.
    echo [ERROR] Could not forward port 5277.
    echo Make sure your phone is connected via USB with USB debugging enabled and authorized.
    pause
    exit /b 1
)

echo.
echo Starting Desktop Head Unit using config: %CFG%
echo (Make sure "Start head unit server" is running in Android Auto Developer settings on your phone!)
echo.
"%DHU%" -c "%CFG%"
pause
