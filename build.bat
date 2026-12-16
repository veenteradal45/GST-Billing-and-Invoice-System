@echo off
setlocal
cd /d "%~dp0"
set "JAVAC_CMD=javac"
for /d %%D in ("C:\Program Files\Java\jdk-*") do (
    if exist "%%~D\bin\javac.exe" set "JAVAC_CMD=%%~D\bin\javac.exe"
)

if exist out rmdir /s /q out
mkdir out
dir /s /B src\*.java > sources.txt
"%JAVAC_CMD%" -encoding UTF-8 -cp "lib\*" -d out @sources.txt
if errorlevel 1 (
    echo Build failed!
    del sources.txt
    exit /b 1
)
del sources.txt
echo Build succeeded! Class files written to out\
