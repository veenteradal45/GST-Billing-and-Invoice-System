@echo off
setlocal
cd /d "%~dp0"
set "JAVA_CMD=java"
for /d %%D in ("C:\Program Files\Java\jdk-*") do (
    if exist "%%~D\bin\java.exe" set "JAVA_CMD=%%~D\bin\java.exe"
)

if not exist out (
    call build.bat
    if errorlevel 1 exit /b 1
)
"%JAVA_CMD%" --enable-native-access=ALL-UNNAMED -cp "out;lib\*" com.gstbilling.Main
if errorlevel 1 pause
