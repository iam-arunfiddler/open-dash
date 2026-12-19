@echo off
setlocal
set "ADB=D:\Android\Sdk\platform-tools\adb.exe"
set "APK=%~dp0open-dash.apk"

if not exist "%APK%" (
    echo [ERROR] APK not found at: %APK%
    pause
    exit /b 1
)

echo Checking for connected Android device...
"%ADB%" devices
echo.
echo Installing OpenDash Browser debug APK...
"%ADB%" install -r "%APK%"
if errorlevel 1 (
    echo.
    echo [ERROR] Install failed. Make sure USB debugging is enabled and authorized on your phone.
    pause
    exit /b 1
)
echo.
echo OpenDash Browser installed successfully!
pause
