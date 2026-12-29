@echo off
setlocal EnableExtensions EnableDelayedExpansion
title KrishiSetu - Setup Script

echo ============================================================================
echo   KrishiSetu - Farmer Loan Management System Setup
echo ============================================================================
echo.

cd /d "%~dp0"

:: 1. Check Java 21+
echo [1/5] Checking Java installation...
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
    echo [ERROR] Java was not found in PATH or %%USERPROFILE%%\.jdks.
    echo Please install JDK 21 or newer and add its bin folder to PATH.
    exit /b 1
)
java -version
echo.

:: 2. Check Maven
echo [2/5] Checking Maven installation...
where mvn >nul 2>&1
if errorlevel 1 (
    for %%M in (
        "C:\Program Files\Apache\maven\bin"
        "C:\tools\maven\bin"
        "E:\IntelliJ IDEA 2026.3.2\plugins\maven\lib\maven3\bin"
        "C:\Program Files\JetBrains\IntelliJ IDEA\plugins\maven\lib\maven3\bin"
    ) do (
        if exist "%%~M\mvn.cmd" set "PATH=%%~M;!PATH!"
    )
)
where mvn >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Maven ^(mvn^) was not found in PATH or IntelliJ plugin directory.
    echo Install Apache Maven 3.9+ or run the build from IntelliJ IDEA Maven tool window.
    exit /b 1
)
mvn -version
echo.

:: 3. Check local configuration template
echo [3/5] Checking backend local configuration...
if not exist "backend\src\main\resources\application-local.properties" (
    copy /y "backend\application-example.properties" "backend\src\main\resources\application-local.properties" >nul
    echo [INFO] Created backend\src\main\resources\application-local.properties from template.
    echo [ACTION REQUIRED] Please edit that file to set your MySQL password, Razorpay TEST keys, and SMTP app password.
) else (
    echo [OK] Found backend\src\main\resources\application-local.properties
)
echo.

:: 4. Check MySQL and initialize database schema
echo [4/5] Checking MySQL 8 and initializing database schema...
where mysql >nul 2>&1
if errorlevel 1 (
    if exist "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" (
        set "PATH=C:\Program Files\MySQL\MySQL Server 8.0\bin;!PATH!"
    )
)
where mysql >nul 2>&1
if errorlevel 1 (
    echo [WARNING] MySQL CLI ^(mysql.exe^) was not found in PATH.
    echo Please run database\setup.sql manually in MySQL Workbench or MySQL Shell after installing MySQL Server 8.0.
) else (
    mysql --version
    set /p DB_USER="Enter MySQL username [root]: "
    if "!DB_USER!"=="" set "DB_USER=root"
    set /p DB_PASS="Enter MySQL password (press Enter if blank): "
    if "!DB_PASS!"=="" (
        mysql -h localhost -P 3306 -u "!DB_USER!" < "database\setup.sql"
    ) else (
        mysql -h localhost -P 3306 -u "!DB_USER!" -p"!DB_PASS!" < "database\setup.sql"
    )
    if errorlevel 1 (
        echo [ERROR] Failed to execute database\setup.sql. Check that MySQL Server 8 is running and credentials are correct.
        exit /b 1
    )
    echo [OK] Database farmer_loan_db and all tables created successfully.
)
echo.

:: 5. Build project with Maven
echo [5/5] Building backend and desktop modules with Maven...
mvn clean package -DskipTests
if errorlevel 1 (
    echo [ERROR] Maven build failed. Review the compiler errors above.
    exit /b 1
)

echo.
echo ============================================================================
echo   SETUP COMPLETE!
echo   Next steps:
echo     1. Edit backend\src\main\resources\application-local.properties
echo     2. Run run.bat to start Backend API + Swing Desktop Client
echo ============================================================================
endlocal
