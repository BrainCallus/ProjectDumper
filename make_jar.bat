@echo off
setlocal enabledelayedexpansion

set "OUT_PATH=%1"
if "%OUT_PATH%"=="" (
    set "OUT_PATH=production"
    echo set output path "production"
)

if not exist "%OUT_PATH%" mkdir "%OUT_PATH%"

echo [1/5] Cleaning previously built classes...
call sbt clean && ^
echo [2/5] Reloading project sources
call sbt reload && ^
echo [3/5] Building JAR...
call sbt assembly
if errorlevel 1 (
    echo failed to build JAR
    exit /b 1
)

echo [3/3] Copying JAR to %OUT_PATH%...
copy /y "target\scala-2.13\ProjectDumper.jar" "%OUT_PATH%\ProjectDumper.jar"

if errorlevel 0 (
    echo Build finished successfully.
    echo Location: %OUT_PATH%\ProjectDumper.jar
) else (
    echo Failed to copy JAR file.
)
