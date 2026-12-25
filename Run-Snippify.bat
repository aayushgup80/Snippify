@echo off
setlocal EnableExtensions
cd /d "%~dp0"

if not exist "%~dp0Launch-Snippify.ps1" (
    echo [ERROR] Launch-Snippify.ps1 was not found in "%~dp0".
    pause
    exit /b 1
)

powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File "%~dp0Launch-Snippify.ps1" -AppDir "%~dp0"
set "LAUNCHER_EXIT=%ERRORLEVEL%"
exit /b %LAUNCHER_EXIT%
