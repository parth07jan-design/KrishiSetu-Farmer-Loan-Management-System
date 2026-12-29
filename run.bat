@echo off
setlocal EnableExtensions EnableDelayedExpansion
title KrishiSetu - Launcher

cd /d "%~dp0"

echo ============================================================================
echo   Starting KrishiSetu - Farmer Loan Management System
echo ============================================================================

:: Locate Java if not on PATH
where java >nul 2>&1
if errorlevel 1 (
    if exist "%USERPROFILE%\.jdks" (
        for /d %%D in ("%USERPROFILE%\.jdks\*") do (
            if exist "%%D\bin\java.exe" set "PATH=%%D\bin;!PATH!"
        )
    )
)
where java >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java not found. Run setup.bat first.
    exit /b 1
)

set "BACKEND_JAR=backend\target\krishisetu-backend.jar"
set "DESKTOP_JAR=desktop\target\krishisetu-desktop.jar"

if not exist "%BACKEND_JAR%" (
    echo [ERROR] Missing %BACKEND_JAR%. Please run setup.bat first.
    exit /b 1
)
if not exist "%DESKTOP_JAR%" (
    echo [ERROR] Missing %DESKTOP_JAR%. Please run setup.bat first.
    exit /b 1
)

echo [1/3] Starting Spring Boot backend on http://localhost:8080 ...
start "KrishiSetu Backend API" cmd /c "java -jar "%BACKEND_JAR%" > backend.log 2>&1"

echo [2/3] Waiting for backend health endpoint...
set "READY=0"
for /L %%I in (1,1,30) do (
    if "!READY!"=="0" (
        powershell -NoProfile -Command "try { $r = Invoke-WebRequest -UseBasicParsing -Uri 'http://localhost:8080/api/health' -TimeoutSec 2; if ($r.StatusCode -eq 200) { exit 0 } else { exit 1 } } catch { exit 1 }" >nul 2>&1
        if not errorlevel 1 (
            set "READY=1"
            echo [OK] Backend API is ready!
        ) else (
            timeout /t 1 /nobreak >nul
        )
    )
)

if "!READY!"=="0" (
    echo [WARNING] Backend did not report healthy within 30 seconds. Check backend.log for details.
)

echo [3/3] Launching KrishiSetu Swing Desktop App...
start "KrishiSetu Desktop" java -jar "%DESKTOP_JAR%"

echo.
echo Both services launched. Run stop.bat to shut down the backend server.
endlocal
