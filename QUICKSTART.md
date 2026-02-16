# Quick Start Guide

## Prerequisites Check

Before starting, verify you have:
- ✅ Java 21 JDK installed
- ✅ Maven 3.8+ installed
- ✅ At least 512MB free RAM

Run these commands to verify:

```bash
java -version
# Should show: java version "21" or higher

mvn -version
# Should show: Apache Maven 3.8.x or higher
```

## Step 1: Build the Project (5 minutes)

```bash
# Navigate to project directory
cd zeotap2

# Download dependencies and build
mvn clean package

# Expected output:
# [INFO] BUILD SUCCESS
# [INFO] Total time: ~2-5 minutes
```

This creates: `target/high-throughput-fan-out-engine-1.0.0.jar`

## Step 2: Run with Sample Data (1 minute)

```bash
# Run the engine with default configuration
java -Xmx512m -jar target/high-throughput-fan-out-engine-1.0.0.jar

# You should see:
# ═══════════════════════════════════════════════
# ║   High-Throughput Fan-Out Engine            ║
# ║            Starting...                      ║
# ═══════════════════════════════════════════════
```

The engine will:
1. Read `sample-data/test-data.csv` (10 records)
2. Transform to 4 formats (JSON, Protobuf, XML, Avro)
3. Send to 4 simulated sinks
4. Display real-time progress every 5 seconds
5. Print final statistics

**Expected runtime:** ~10-15 seconds for sample data

## Step 3: Verify Output

Check the terminal for:

```
FINAL STATISTICS
═══════════════════════════════════════════════
Total Runtime:        00:00:15
Total Records:        10
Records Succeeded:    40  (4 sinks × 10 records)
Records Failed:       0
Success Rate:         100.00%
Average Throughput:   0.67 records/sec
Total Bytes:          8,192 (0.01 MB)

Final Sink Statistics:
─────────────────────────────────────────────────
rest-api-sink: sent=10, failed=0, bytes=2048, retries=0, success=100.00%
grpc-sink: sent=10, failed=0, bytes=2048, retries=0, success=100.00%
mq-sink: sent=10, failed=0, bytes=2048, retries=0, success=100.00%
cassandra-sink: sent=10, failed=0, bytes=2048, retries=0, success=100.00%
═══════════════════════════════════════════════
```

## Step 4: Test Different Formats (Optional)

### Test with JSONL format:

Edit `application.yaml`:
```yaml
source:
  type: JSONL
  filePath: sample-data/test-data.jsonl
```

Run again:
```bash
java -Xmx512m -jar target/high-throughput-fan-out-engine-1.0.0.jar
```

## Step 5: Run Tests (2 minutes)

```bash
# Run all unit tests
mvn test

# Expected output:
# Tests run: XX, Failures: 0, Errors: 0, Skipped: 0
# [INFO] BUILD SUCCESS
```

## Step 6: Generate Test Coverage Report

```bash
mvn clean test jacoco:report

# View report
# Windows:
start target/site/jacoco/index.html

# Mac/Linux:
open target/site/jacoco/index.html
```

**Expected coverage:** >80% overall

## Common Issues and Quick Fixes

### Issue: "Java version not 21"

**Solution:**
```bash
# Set JAVA_HOME to Java 21
# Windows:
set JAVA_HOME=C:\Path\To\Java21

# Mac/Linux:
export JAVA_HOME=/path/to/java-21
export PATH=$JAVA_HOME/bin:$PATH
```

### Issue: "Cannot find or load main class"

**Solution:**
```bash
# Rebuild the project
mvn clean package
```

### Issue: OutOfMemoryError

**Solution:**
```bash
# Increase heap size
java -Xmx1024m -jar target/high-throughput-fan-out-engine-1.0.0.jar

# Or reduce batch size in application.yaml:
source:
  batchSize: 500
```

### Issue: "File not found: sample-data/test-data.csv"

**Solution:**
```bash
# Make sure you're in the project root directory
cd zeotap2

# Or use absolute path in application.yaml
```

## Next Steps

### 1. Process Your Own Data

Create your own CSV file:
```csv
id,name,email,amount,timestamp
1,John Doe,john@example.com,100.50,2026-02-17T10:00:00Z
2,Jane Smith,jane@example.com,200.75,2026-02-17T10:01:00Z
```

Update `application.yaml`:
```yaml
source:
  filePath: /path/to/your/file.csv
```

### 2. Customize Sink Configuration

Edit `application.yaml` to change:
- Rate limits: `rateLimit: 1000`
- Retry behavior: `maxRetries: 5`
- Formats: `format: XML`
- Enable/disable sinks: `enabled: false`

### 3. Generate Large Test Dataset

```bash
# Windows PowerShell:
1..100000 | ForEach-Object { "$_,User$_,user$_@test.com,100.00,2026-02-17T10:00:00Z" } | Out-File large-test.csv

# Update config to use large-test.csv
# Run and observe high throughput
```

### 4. Monitor Performance

Watch the real-time statistics:
- **Throughput**: Should be 8,000+ records/sec for large files
- **Memory Usage**: Should stay under 512 MB
- **Success Rate**: Should be >95%

### 5. Check Dead Letter Queue

If any records fail:
```bash
# View failed records
cat dlq/failed-records.jsonl

# Each line is a JSON object with:
# - Original data
# - Error message
# - Failed sink name
# - Timestamp
```

## Performance Benchmarks

Try these tests to see the engine's capabilities:

### Test 1: 10K Records
```bash
# Generate 10,000 records
# Expected: ~3-5 seconds, 3,000+ records/sec
```

### Test 2: 100K Records
```bash
# Generate 100,000 records
# Expected: ~20-30 seconds, 5,000+ records/sec
```

### Test 3: 1M Records
```bash
# Generate 1,000,000 records
# Expected: ~3-5 minutes, 8,000+ records/sec
# Memory: <512 MB throughout
```

## Advanced Usage

### Enable Debug Logging

Edit `src/main/resources/logback.xml`:
```xml
<logger name="com.fanout" level="DEBUG"/>
```

Rebuild and run to see detailed logs.

### Enable GC Logging

```bash
java -Xmx512m \
     -Xlog:gc*:file=gc.log \
     -jar target/high-throughput-fan-out-engine-1.0.0.jar

# Analyze gc.log to see garbage collection behavior
```

### Profile with JFR

```bash
java -Xmx512m \
     -XX:StartFlightRecording=duration=60s,filename=recording.jfr \
     -jar target/high-throughput-fan-out-engine-1.0.0.jar

# Analyze recording.jfr with Java Mission Control
```

## Getting Help

1. **Check the logs:**
   - Console output (real-time)
   - `logs/fanout-engine.log` (detailed)

2. **Review configuration:**
   - Ensure `application.yaml` is valid
   - Check file paths exist
   - Verify rate limits are reasonable

3. **Check documentation:**
   - `README.md` - Overview and usage
   - `IMPLEMENTATION_GUIDE.md` - Deep dive
   - `AI_PROMPTS.md` - Development insights

4. **Common causes of issues:**
   - Wrong Java version (need 21)
   - Insufficient memory
   - Invalid file paths
   - Malformed input data

## Success Checklist

After completing these steps, you should have:

- ✅ Built the project successfully
- ✅ Run with sample data
- ✅ Seen 100% success rate
- ✅ Verified all 4 sinks working
- ✅ Tests passing with >80% coverage
- ✅ Understood the configuration options
- ✅ Ready to process your own data

**🎉 Congratulations! The Fan-Out Engine is ready to use!**

---

## Quick Reference Commands

```bash
# Build
mvn clean package

# Run
java -Xmx512m -jar target/high-throughput-fan-out-engine-1.0.0.jar

# Run with custom config
java -Xmx512m -jar target/high-throughput-fan-out-engine-1.0.0.jar my-config.yaml

# Test
mvn test

# Test with coverage
mvn clean test jacoco:report

# Clean
mvn clean

# Generate Javadoc
mvn javadoc:javadoc
```

---

**Need more help?** Check the full documentation in README.md
