@echo off
REM Build script for High-Throughput Fan-Out Engine (Windows)

echo ========================================
echo Building Fan-Out Engine
echo ========================================

REM Check Java version
echo.
echo Checking Java version...
java -version 2>&1 | findstr /C:"21" >nul
if errorlevel 1 (
    echo ERROR: Java 21 is required!
    echo Current version:
    java -version
    exit /b 1
)
echo ✓ Java 21 detected

REM Check Maven
echo.
echo Checking Maven...
mvn -version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Maven is not installed or not in PATH!
    exit /b 1
)
echo ✓ Maven detected

REM Clean and build
echo.
echo ========================================
echo Running Maven Build
echo ========================================
call mvn clean package

if errorlevel 1 (
    echo.
    echo ========================================
    echo BUILD FAILED!
    echo ========================================
    exit /b 1
)

echo.
echo ========================================
echo BUILD SUCCESSFUL!
echo ========================================
echo.
echo JAR file created at:
echo target\high-throughput-fan-out-engine-1.0.0.jar
echo.
echo To run the application:
echo java -Xmx512m -jar target\high-throughput-fan-out-engine-1.0.0.jar
echo.

REM Check if sample data exists
if not exist "sample-data\test-data.csv" (
    echo WARNING: Sample data not found!
    echo Please ensure sample-data\test-data.csv exists
)

echo ========================================
exit /b 0
