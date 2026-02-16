@echo off
REM Run script for High-Throughput Fan-Out Engine (Windows)

echo ========================================
echo High-Throughput Fan-Out Engine
echo ========================================

REM Check if JAR exists
if not exist "target\high-throughput-fan-out-engine-1.0.0.jar" (
    echo ERROR: JAR file not found!
    echo Please run build.bat first
    exit /b 1
)

REM Check if config exists
if not exist "application.yaml" (
    echo ERROR: application.yaml not found!
    exit /b 1
)

REM Run the application
echo.
echo Starting Fan-Out Engine...
echo Memory: 512 MB
echo.

java -Xmx512m -jar target\high-throughput-fan-out-engine-1.0.0.jar %*

echo.
echo ========================================
echo Engine stopped
echo ========================================
