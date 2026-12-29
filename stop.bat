@echo off
setlocal EnableExtensions
title KrishiSetu - Stop Services

echo ============================================================================
echo   Stopping KrishiSetu Services
echo ============================================================================

echo Stopping process listening on port 8080 (Backend API)...
for /f "tokens=5" %%P in ('netstat -ano ^| findstr ":8080 " ^| findstr "LISTENING"') do (
    echo   Terminating PID %%P ...
    taskkill /PID %%P /F >nul 2>&1
)

echo Stopping any running KrishiSetu JAR processes...
powershell -NoProfile -Command "Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -like '*krishisetu-backend.jar*' -or $_.CommandLine -like '*krishisetu-desktop.jar*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue; Write-Host ('  Stopped PID ' + $_.ProcessId) }"

echo.
echo Done. KrishiSetu services stopped.
endlocal
