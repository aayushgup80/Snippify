@echo off
setlocal EnableExtensions
cd /d "%~dp0"

if not exist "%~dp0Launch-Snippify.ps1" (
    echo [ERROR] Launch-Snippify.ps1 was not found in "%~dp0".
    echo Make sure both launcher files are in the same folder.
    pause
    exit /b 1
)

echo Starting Snippify launcher...
echo If the launcher fails, this window will show the actual error.
echo.

powershell.exe -NoLogo -NoProfile -STA -ExecutionPolicy Bypass -File "%~dp0Launch-Snippify.ps1" -AppDir "%~dp0"
set "LAUNCHER_EXIT=%ERRORLEVEL%"

if not "%LAUNCHER_EXIT%"=="0" (
    echo.
    echo [ERROR] Snippify launcher exited with code %LAUNCHER_EXIT%.
    echo Check the logs folder for details.
    pause
)

exit /b %LAUNCHER_EXIT%
