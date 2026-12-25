@echo off
setlocal EnableExtensions
cd /d "%~dp0"

title Snippify Launcher
color 0B

echo.
echo  ==========================================
echo              SNIPPIFY LAUNCHER
echo  ==========================================
echo.

where javac >nul 2>nul
if errorlevel 1 (
  echo [ERROR] JDK 17 or newer was not found.
  echo Install a JDK, then reopen this launcher.
  echo Download: https://adoptium.net/
  echo.
  pause
  exit /b 1
)

if not exist "lib" mkdir "lib"
if not exist "out" mkdir "out"

if not exist "lib\jnativehook-2.2.2.jar" (
  echo [1/3] Downloading JNativeHook 2.2.2...
  powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -UseBasicParsing 'https://repo.maven.apache.org/maven2/com/github/kwhat/jnativehook/2.2.2/jnativehook-2.2.2.jar' -OutFile 'lib\jnativehook-2.2.2.jar'"
  if errorlevel 1 (
    echo [ERROR] Download failed. Check your internet connection.
    pause
    exit /b 1
  )
)

echo [2/3] Compiling Snippify...
javac -encoding UTF-8 -cp "lib\jnativehook-2.2.2.jar" -d out src\Main.java
if errorlevel 1 (
  echo.
  echo [ERROR] Compilation failed. Check the messages above.
  pause
  exit /b 1
)

echo [3/3] Starting Snippify...
java --enable-native-access=ALL-UNNAMED -cp "out;lib\jnativehook-2.2.2.jar" Main
set "APP_EXIT=%ERRORLEVEL%"

if not "%APP_EXIT%"=="0" (
  echo.
  echo Snippify closed with exit code %APP_EXIT%.
  pause
)
endlocal
