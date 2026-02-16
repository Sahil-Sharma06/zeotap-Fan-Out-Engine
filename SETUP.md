# Setup Instructions

## Complete Setup Guide for High-Throughput Fan-Out Engine

This guide helps you set up all prerequisites and get the Fan-Out Engine running.

---

## ✅ Step 1: Install Java 21 (or newer)

### Windows

1. **Download Java 21 JDK**
   - Visit: https://jdk.java.net/21/
   - Download Windows/x64 ZIP file
   - OR use Oracle JDK: https://www.oracle.com/java/technologies/downloads/#java21

2. **Extract and Install**
   ```
   - Extract ZIP to C:\Program Files\Java\jdk-21
   - Or run installer if using Oracle JDK
   ```

3. **Set Environment Variables**
   ```
   - Open System Properties > Environment Variables
   - Add JAVA_HOME: C:\Program Files\Java\jdk-21
   - Add to Path: %JAVA_HOME%\bin
   ```

4. **Verify Installation**
   ```powershell
   java -version
   # Should show: java version "21" or higher
   ```

### macOS

1. **Using Homebrew** (recommended)
   ```bash
   brew install openjdk@21
   ```

2. **Or Download Manually**
   - Visit: https://jdk.java.net/21/
   - Download macOS/AArch64 or x64 package
   - Follow installation instructions

3. **Verify**
   ```bash
   java -version
   ```

### Linux (Ubuntu/Debian)

```bash
# Add repository
sudo add-apt-repository ppa:openjdk-r/ppa
sudo apt update

# Install Java 21
sudo apt install openjdk-21-jdk

# Verify
java -version
```

---

## ✅ Step 2: Install Maven 3.8+

### Windows

1. **Download Maven**
   - Visit: https://maven.apache.org/download.cgi
   - Download Binary ZIP archive (apache-maven-3.9.x-bin.zip)

2. **Extract**
   ```
   - Extract to C:\Program Files\Apache\maven
   ```

3. **Set Environment Variables**
   ```
   - Add MAVEN_HOME: C:\Program Files\Apache\maven
   - Add to Path: %MAVEN_HOME%\bin
   ```

4. **Verify**
   ```powershell
   mvn -version
   # Should show: Apache Maven 3.8.x or higher
   ```

### macOS

```bash
# Using Homebrew
brew install maven

# Verify
mvn -version
```

### Linux (Ubuntu/Debian)

```bash
sudo apt update
sudo apt install maven

# Verify
mvn -version
```

---

## ✅ Step 3: Get the Project

### Option A: From ZIP file

```bash
# Extract the ZIP
unzip zeotap2.zip
cd zeotap2
```

### Option B: From Git (if available)

```bash
git clone https://github.com/yourusername/zeotap2.git
cd zeotap2
```

### Option C: Already have the folder

```bash
cd C:\Users\Sahil\Desktop\zeotap2
# Or your actual path
```

---

## ✅ Step 4: Verify Project Structure

Make sure these files exist:

```
zeotap2/
├── pom.xml                    ✓ Must exist
├── application.yaml            ✓ Must exist
├── src/                        ✓ Must exist
│   ├── main/java/com/fanout/  ✓ Must exist
│   └── test/                   ✓ Must exist
└── sample-data/                ✓ Must exist
    ├── test-data.csv           ✓ Must exist
    └── test-data.jsonl         ✓ Must exist
```

If anything is missing, the build will fail!

---

## ✅ Step 5: Build the Project

### Windows

```powershell
# Method 1: Using build script
.\build.bat

# Method 2: Manual Maven command
mvn clean package
```

### Linux/Mac

```bash
# Method 1: Using build script
chmod +x build.sh
./build.sh

# Method 2: Manual Maven command
mvn clean package
```

### Expected Output

```
[INFO] Scanning for projects...
[INFO] 
[INFO] -----------< com.fanout:high-throughput-fan-out-engine >-----------
[INFO] Building High-Throughput Fan-Out Engine 1.0.0
[INFO] --------------------------------[ jar ]---------------------------------
...
[INFO] --- maven-jar-plugin:3.3.0:jar (default-jar) @ high-throughput-fan-out-engine ---
[INFO] Building jar: C:\...\zeotap2\target\high-throughput-fan-out-engine-1.0.0.jar
[INFO] 
[INFO] --- maven-shade-plugin:3.5.1:shade (default) @ high-throughput-fan-out-engine ---
...
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  2-5 minutes (first time, downloads dependencies)
[INFO] Finished at: 2026-02-17T10:00:00Z
[INFO] ------------------------------------------------------------------------
```

### Build Time

- **First build:** 2-5 minutes (downloads ~50MB of dependencies)
- **Subsequent builds:** 30-60 seconds

---

## ✅ Step 6: Run the Application

### Windows

```powershell
# Method 1: Using run script
.\run.bat

# Method 2: Manual command
java -Xmx512m -jar target\high-throughput-fan-out-engine-1.0.0.jar
```

### Linux/Mac

```bash
# Method 1: Using run script
./run.sh

# Method 2: Manual command
java -Xmx512m -jar target/high-throughput-fan-out-engine-1.0.0.jar
```

### Expected Output

```
════════════════════════════════════════════════════════════════════════════════
║                    High-Throughput Fan-Out Engine                            ║
║                              Starting...                                     ║
════════════════════════════════════════════════════════════════════════════════
Configuration:
  Source: sample-data/test-data.csv (CSV)
  Sinks: 4 enabled
  Batch Size: 1000
  Virtual Threads: true
  Backpressure: true
  Dead Letter Queue: true
════════════════════════════════════════════════════════════════════════════════

[Logs and progress updates...]

═══════════════════════════════════════════════════════════════════════════════
FINAL STATISTICS
═══════════════════════════════════════════════════════════════════════════════
Total Runtime:        00:00:15
Total Records:        10
Records Succeeded:    40
Records Failed:       0
Success Rate:         100.00%
Average Throughput:   0.67 records/sec
Total Bytes:          8,192 (0.01 MB)

Final Sink Statistics:
───────────────────────────────────────────────────────────────────────────────
rest-api-sink: sent=10, failed=0, bytes=2048, retries=0, success=100.00%
grpc-sink: sent=10, failed=0, bytes=2048, retries=0, success=100.00%
mq-sink: sent=10, failed=0, bytes=2048, retries=0, success=100.00%
cassandra-sink: sent=10, failed=0, bytes=2048, retries=0, success=100.00%
═══════════════════════════════════════════════════════════════════════════════
```

---

## ✅ Step 7: Run Tests

```bash
# Run all tests
mvn test

# Generate coverage report
mvn clean test jacoco:report

# View coverage report
# Windows:
start target\site\jacoco\index.html

# Mac:
open target/site/jacoco/index.html

# Linux:
xdg-open target/site/jacoco/index.html
```

---

## 🚨 Troubleshooting

### Problem: "mvn: command not found"

**Cause:** Maven not in PATH

**Solution:**
```bash
# Windows - Verify Maven location
where mvn

# If not found, add to PATH:
# System Properties > Environment Variables > Path
# Add: C:\Program Files\Apache\maven\bin

# Restart terminal/PowerShell

# Linux/Mac - Verify
which mvn

# If not found:
export PATH=$PATH:/path/to/maven/bin
```

---

### Problem: "Java version mismatch"

**Cause:** Wrong Java version or multiple versions installed

**Solution:**
```bash
# Check current version
java -version

# If wrong, set JAVA_HOME
# Windows:
set JAVA_HOME=C:\Program Files\Java\jdk-21
set PATH=%JAVA_HOME%\bin;%PATH%

# Linux/Mac:
export JAVA_HOME=/path/to/jdk-21
export PATH=$JAVA_HOME/bin:$PATH

# Verify again
java -version
```

---

### Problem: "Cannot find or load main class"

**Cause:** JAR not built or corrupted

**Solution:**
```bash
# Rebuild from scratch
mvn clean package

# Verify JAR exists
# Windows:
dir target\*.jar

# Linux/Mac:
ls -l target/*.jar

# Should see:
# high-throughput-fan-out-engine-1.0.0.jar (~50 MB)
```

---

### Problem: "File not found: sample-data/test-data.csv"

**Cause:** Running from wrong directory

**Solution:**
```bash
# Make sure you're in project root
cd zeotap2

# Verify files exist
# Windows:
dir sample-data

# Linux/Mac:
ls sample-data

# Should see:
# test-data.csv
# test-data.jsonl
```

---

### Problem: Build fails with dependency errors

**Cause:** Network issue or corrupted Maven cache

**Solution:**
```bash
# Clear Maven cache
# Windows:
rmdir /s /q %USERPROFILE%\.m2\repository

# Linux/Mac:
rm -rf ~/.m2/repository

# Rebuild
mvn clean install
```

---

### Problem: OutOfMemoryError when running

**Cause:** Insufficient heap memory

**Solution:**
```bash
# Increase heap size
java -Xmx1024m -jar target/high-throughput-fan-out-engine-1.0.0.jar

# Or reduce batch size in application.yaml:
source:
  batchSize: 500
```

---

## 📋 Pre-flight Checklist

Before attempting to run, verify:

- [ ] Java 21+ is installed (`java -version`)
- [ ] JAVA_HOME is set correctly
- [ ] Maven 3.8+ is installed (`mvn -version`)
- [ ] Maven is in PATH
- [ ] You're in the correct directory (`cd zeotap2`)
- [ ] pom.xml exists
- [ ] application.yaml exists
- [ ] sample-data/ directory exists
- [ ] Build was successful (`mvn clean package`)
- [ ] JAR file exists in target/
- [ ] You have at least 512MB free RAM

---

## ✅ Success Criteria

You've successfully set up the project when:

1. ✅ `java -version` shows 21 or higher
2. ✅ `mvn -version` shows Maven 3.8+
3. ✅ `mvn clean package` completes with BUILD SUCCESS
4. ✅ JAR file exists: `target/high-throughput-fan-out-engine-1.0.0.jar`
5. ✅ `mvn test` passes all tests
6. ✅ Running the JAR produces expected output
7. ✅ Sample data is processed successfully
8. ✅ Final statistics show 100% success rate

---

## 🎓 Next Steps

Once setup is complete:

1. **Read the documentation:**
   - README.md - Overview
   - QUICKSTART.md - Quick guide
   - IMPLEMENTATION_GUIDE.md - Deep dive

2. **Try different configurations:**
   - Change file format (CSV → JSONL)
   - Adjust rate limits
   - Enable/disable sinks

3. **Process your own data:**
   - Create your CSV/JSONL files
   - Update application.yaml
   - Run the engine

4. **Monitor performance:**
   - Watch real-time statistics
   - Check memory usage
   - Review logs

5. **Explore the code:**
   - Study the architecture
   - Run tests
   - Modify and experiment

---

## 📞 Getting Help

If you're still having issues:

1. **Check logs:**
   - Console output
   - `logs/fanout-engine.log`

2. **Review configuration:**
   - `application.yaml` syntax
   - File paths are correct
   - Rate limits are reasonable

3. **Verify environment:**
   - Java version
   - Available memory
   - File permissions

4. **Common solutions:**
   - Restart terminal/PowerShell
   - Run as administrator (Windows)
   - Check firewall settings
   - Ensure no other app is on port 8080

---

## 🎉 You're All Set!

If you've completed all steps successfully, you now have a fully functional High-Throughput Fan-Out Engine ready to process data!

**Happy data processing! 🚀**
