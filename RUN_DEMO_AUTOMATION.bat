@echo off
echo ========================================================
echo WorkBalance Automated Live Emulator Demo Script
echo Signing in as Employee (password: demo123) and performing tasks
echo ========================================================

:: Locate adb.exe automatically across standard Android SDK paths on Windows
set "ADB=adb"
if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" (
    set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
) else if exist "C:\Users\Microsoft\AppData\Local\Android\Sdk\platform-tools\adb.exe" (
    set "ADB=C:\Users\Microsoft\AppData\Local\Android\Sdk\platform-tools\adb.exe"
) else if exist "%ANDROID_HOME%\platform-tools\adb.exe" (
    set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
)

echo Using ADB at: %ADB%

echo [1/9] Launching WorkBalance App...
"%ADB%" shell am start -n com.workbalance.app/.SplashActivity
timeout /t 3 /nobreak >nul

echo [2/9] Selecting Employee role on Role Selection screen...
"%ADB%" shell input tap 640 2250
timeout /t 2 /nobreak >nul

echo [3/9] Focusing password field, entering demo123, and signing in...
"%ADB%" shell input tap 640 1329
timeout /t 1 /nobreak >nul
"%ADB%" shell input text "demo123"
timeout /t 1 /nobreak >nul
"%ADB%" shell input tap 640 1490
timeout /t 3 /nobreak >nul

echo [4/9] Performing Employee Task: Tapping Record additional hours...
"%ADB%" shell input tap 640 1060
timeout /t 2 /nobreak >nul

echo [5/9] Returning to Home dashboard...
"%ADB%" shell input tap 160 2700
timeout /t 2 /nobreak >nul

echo [6/9] Navigating Employee Bottom Nav: Duties tab...
"%ADB%" shell input tap 480 2700
timeout /t 2 /nobreak >nul

echo [7/9] Navigating Employee Bottom Nav: Hours tab...
"%ADB%" shell input tap 800 2700
timeout /t 2 /nobreak >nul

echo [8/9] Navigating Employee Bottom Nav: More tab...
"%ADB%" shell input tap 1120 2700
timeout /t 2 /nobreak >nul

echo [9/9] Scrolling More tab and signing out...
"%ADB%" shell input swipe 640 2000 640 800 500
timeout /t 1 /nobreak >nul
"%ADB%" shell input tap 640 2448
timeout /t 1 /nobreak >nul
"%ADB%" shell input tap 1011 1620
timeout /t 2 /nobreak >nul

echo ========================================================
echo Employee Sign-In and Task Automation Completed Successfully!
echo ========================================================
pause
