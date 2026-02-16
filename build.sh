#!/bin/bash
# Build script for High-Throughput Fan-Out Engine (Linux/Mac)

set -e

echo "========================================"
echo "Building Fan-Out Engine"
echo "========================================"

# Check Java version
echo ""
echo "Checking Java version..."
if ! java -version 2>&1 | grep -q "version \"21"; then
    echo "ERROR: Java 21 is required!"
    echo "Current version:"
    java -version
    exit 1
fi
echo "✓ Java 21 detected"

# Check Maven
echo ""
echo "Checking Maven..."
if ! command -v mvn &> /dev/null; then
    echo "ERROR: Maven is not installed or not in PATH!"
    exit 1
fi
echo "✓ Maven detected"

# Clean and build
echo ""
echo "========================================"
echo "Running Maven Build"
echo "========================================"
mvn clean package

echo ""
echo "========================================"
echo "BUILD SUCCESSFUL!"
echo "========================================"
echo ""
echo "JAR file created at:"
echo "target/high-throughput-fan-out-engine-1.0.0.jar"
echo ""
echo "To run the application:"
echo "java -Xmx512m -jar target/high-throughput-fan-out-engine-1.0.0.jar"
echo ""

# Check if sample data exists
if [ ! -f "sample-data/test-data.csv" ]; then
    echo "WARNING: Sample data not found!"
    echo "Please ensure sample-data/test-data.csv exists"
fi

echo "========================================"
