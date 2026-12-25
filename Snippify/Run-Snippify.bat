
@echo off
setlocal EnableExtensions

title Snippify Launcher
cd /d "%~dp0"

if not exist "%~dp0Launch-Snippify.ps1" (
    echo [ERROR] Launch-Snippify.ps1 was not found.
    pause
    exit /b 1
)

echo.
echo Starting Snippify...
echo.

powershell.exe -NoLogo -NoProfile -STA -ExecutionPolicy Bypass -File "%~dp0Launch-Snippify.ps1"

set "LAUNCHER_EXIT=%ERRORLEVEL%"

if not "%LAUNCHER_EXIT%"=="0" (
    echo.
    echo [ERROR] Snippify failed to launch.
    echo Exit code: %LAUNCHER_EXIT%
    pause
)

exit /b %LAUNCHER_EXIT%
