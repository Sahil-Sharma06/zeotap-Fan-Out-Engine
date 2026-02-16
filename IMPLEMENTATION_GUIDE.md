# Implementation Guide

## High-Throughput Fan-Out Engine - Detailed Implementation

This document explains the implementation details, design decisions, and key techniques used in the Fan-Out Engine.

---

## Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Memory Management Strategy](#memory-management-strategy)
3. [Concurrency Model](#concurrency-model)
4. [Data Flow](#data-flow)
5. [Design Patterns](#design-patterns)
6. [Performance Optimizations](#performance-optimizations)
7. [Error Handling](#error-handling)
8. [Testing Strategy](#testing-strategy)

---

## Architecture Overview

### Layered Architecture

```
┌─────────────────────────────────────────┐
│         Application Layer               │
│         (FanOutEngine)                  │
└─────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────┐
│         Configuration Layer             │
│    (FanOutConfig, SourceConfig, etc)    │
└─────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────┐
│         Reader Layer                    │
│  (FileReader, CsvReader, JsonlReader)   │
└─────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────┐
│         Transformation Layer            │
│ (JsonTransformer, XmlTransformer, etc)  │
└─────────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────────┐
│         Sink Layer                      │
│  (RestSink, GrpcSink, MQSink, etc)      │
└─────────────────────────────────────────┘
```

### Component Responsibilities

**FileReader**
- Stream-based file reading
- Memory-efficient line-by-line processing
- Format-specific parsing (CSV, JSONL, Fixed-Width)

**DataTransformer**
- Convert DataRecord to target format
- Strategy pattern for flexible format selection
- Efficient serialization

**DataSink**
- Asynchronous data sending
- Rate limiting per sink
- Retry logic with exponential backoff

**BackpressureHandler**
- Bounded queue management
- Flow control
- Prevents memory overflow

**DeadLetterQueue**
- Failed record persistence
- Zero data loss guarantee
- Audit trail for failures

---

## Memory Management Strategy

### Problem: Process 100GB with 512MB Heap

### Solution: Streaming + Bounded Queues

#### 1. Streaming File Reading

```java
// WRONG: Loads entire file into memory
List<String> lines = Files.readAllLines(path);  // ❌ OutOfMemoryError

// RIGHT: Streams line by line
Stream<String> lines = Files.lines(path);  // ✅ Constant memory
```

**Implementation in CsvFileReader:**

```java
public Stream<DataRecord> readRecords() {
    return reader.lines()
        .filter(line -> !line.trim().isEmpty())
        .map(line -> parseLine(line, lineNumber.getAndIncrement()));
}
```

**Memory Impact:**
- Only 1 line in memory at a time
- Lazy evaluation - records created on-demand
- Automatically garbage collected after processing

#### 2. Bounded Queues

```java
// BackpressureHandler uses ArrayBlockingQueue
private final BlockingQueue<DataRecord> queue = 
    new ArrayBlockingQueue<>(maxQueueSize);
```

**Benefits:**
- Limits in-flight records
- Backpressure when queue is full
- Predictable memory usage

**Memory Calculation:**
```
Max Memory = Queue Size × Record Size
Example: 10,000 records × 1 KB = 10 MB
```

#### 3. Virtual Threads

```java
ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
```

**Why Virtual Threads?**
- 1 million virtual threads = ~1 GB memory
- 1 million platform threads = ~1 TB memory
- Perfect for I/O-bound operations

**Memory Comparison:**

| Thread Type     | Memory/Thread | 10,000 Threads | 100,000 Threads |
|----------------|---------------|----------------|-----------------|
| Platform       | ~1 MB         | 10 GB          | 100 GB          |
| Virtual        | ~1 KB         | 10 MB          | 100 MB          |

---

## Concurrency Model

### Virtual Threads (Project Loom)

#### Creating Virtual Threads

```java
// FanOutEngine.java
this.virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor();
```

#### Processing Records Concurrently

```java
virtualThreadExecutor.submit(() -> processRecord(record));
```

#### Why Virtual Threads?

1. **Massive Concurrency**: Handle millions of concurrent tasks
2. **Simple Code**: No callback hell or reactive complexity
3. **I/O Optimized**: Perfect for network operations
4. **Low Overhead**: Minimal memory and CPU cost

#### Blocking is OK with Virtual Threads

```java
// This is FINE with virtual threads (NOT with platform threads)
semaphore.acquire();  // Blocks but doesn't tie up OS thread
Thread.sleep(1000);   // Blocks efficiently
```

#### Virtual Thread Lifecycle

```
Create → Schedule → Mount on Platform Thread → 
Execute → Unmount (when blocking) → 
Mount on Different Platform Thread → Complete
```

---

## Data Flow

### Record Processing Pipeline

```
1. READ
   ↓
   FileReader.readRecords()
   Returns: Stream<DataRecord>
   Memory: O(1) - streaming

2. QUEUE
   ↓
   BackpressureHandler.offer(record)
   Blocks if queue full
   Memory: O(queue_size)

3. PROCESS (Virtual Thread)
   ↓
   For each sink:
     - Transform record
     - Apply rate limiting
     - Send asynchronously
     
4. HANDLE RESULT
   ↓
   Success → Metrics updated
   Failure → Retry with backoff
   Final Failure → Dead Letter Queue
```

### Asynchronous Processing

```java
CompletableFuture<Void> future = sink.send(record, data)
    .handle((result, error) -> {
        if (error == null) {
            monitor.recordSuccess();
        } else {
            // Retry logic
            retry(record, attempt + 1);
        }
    });
```

**Benefits:**
- Non-blocking
- Handles failures gracefully
- Composable (can chain operations)

---

## Design Patterns

### 1. Strategy Pattern (Transformers)

**Problem:** Support multiple output formats

**Solution:** Strategy pattern

```java
interface DataTransformer {
    byte[] transform(DataRecord record);
}

class JsonTransformer implements DataTransformer { ... }
class XmlTransformer implements DataTransformer { ... }
class ProtobufTransformer implements DataTransformer { ... }
class AvroTransformer implements DataTransformer { ... }
```

**Usage:**

```java
DataTransformer transformer = TransformerFactory.createTransformer(config);
byte[] data = transformer.transform(record);
```

**Benefits:**
- Easy to add new formats
- Runtime selection
- Decoupled from sinks

### 2. Factory Pattern (Readers & Sinks)

**FileReaderFactory:**

```java
public static FileReader createReader(SourceConfig config) {
    return switch (config.getType()) {
        case CSV -> new CsvFileReader(...);
        case JSONL -> new JsonlFileReader(...);
        case FIXED_WIDTH -> new FixedWidthFileReader(...);
    };
}
```

**Benefits:**
- Centralized creation logic
- Type safety with enum
- Easy to extend

### 3. Template Method Pattern (AbstractDataSink)

```java
abstract class AbstractDataSink implements DataSink {
    
    // Template method
    public CompletableFuture<Void> send(DataRecord record, byte[] data) {
        return rateLimiter.acquire()
            .thenCompose(permit -> sendWithRetry(record, data, 0));
    }
    
    // Subclasses implement this
    protected abstract CompletableFuture<Void> doSend(...);
}
```

**Benefits:**
- Common behavior in base class (rate limiting, retries)
- Subclasses focus on specific logic
- DRY principle

### 4. Observer Pattern (Monitoring)

```java
class PerformanceMonitor {
    public void recordProcessed() { ... }
    public void recordSuccess() { ... }
    public void recordFailure() { ... }
}
```

**Usage:**

```java
monitor.recordProcessed();
// Processing happens
monitor.recordSuccess(); // or recordFailure()
```

**Benefits:**
- Decoupled metrics collection
- Real-time updates
- Easy to add new metrics

---

## Performance Optimizations

### 1. Streaming vs Batch Loading

**Batch Loading (BAD):**

```java
List<DataRecord> records = readAllRecords();  // Loads everything
for (DataRecord record : records) {
    process(record);
}
```

**Memory:** O(n) where n = file size  
**Result:** OutOfMemoryError for large files

**Streaming (GOOD):**

```java
Stream<DataRecord> records = readRecords();
records.forEach(record -> process(record));
```

**Memory:** O(1) constant  
**Result:** Can process any file size

### 2. Rate Limiting with Token Bucket

**Implementation:**

```java
class RateLimiter {
    private final Semaphore semaphore;
    
    RateLimiter(int permitsPerSecond) {
        this.semaphore = new Semaphore(permitsPerSecond);
        
        // Refill thread
        Thread.ofVirtual().start(() -> {
            while (running) {
                Thread.sleep(1000);
                int permitsToAdd = permitsPerSecond - semaphore.availablePermits();
                if (permitsToAdd > 0) {
                    semaphore.release(permitsToAdd);
                }
            }
        });
    }
    
    CompletableFuture<Void> acquire() {
        return CompletableFuture.runAsync(() -> semaphore.acquire());
    }
}
```

**How it works:**

```
Time 0s:  [●●●●●●●●●●] 10 permits
Consume:  [●●●●●●●●○○] 8 used, 2 left
Time 1s:  [●●●●●●●●●●] Refilled to 10
```

**Benefits:**
- Smooth rate limiting
- Prevents API throttling
- Configurable per sink

### 3. Exponential Backoff

**Formula:**

```
delay = min(initialDelay × multiplier^attempt, maxDelay)
```

**Example:**

```
Attempt 0: 1000ms × 2^0 = 1000ms
Attempt 1: 1000ms × 2^1 = 2000ms
Attempt 2: 1000ms × 2^2 = 4000ms
Attempt 3: 1000ms × 2^3 = 8000ms
Attempt 4: 1000ms × 2^4 = 16000ms
Attempt 5: 1000ms × 2^5 = 32000ms → capped at maxDelay (30000ms)
```

**Implementation:**

```java
private long calculateBackoff(int attempt, RetryConfig config) {
    long delay = (long) (config.getInitialDelay() * 
                        Math.pow(config.getBackoffMultiplier(), attempt));
    return Math.min(delay, config.getMaxDelay());
}
```

**Benefits:**
- Gives system time to recover
- Prevents thundering herd
- Respects downstream systems

### 4. Lazy Evaluation

**Stream Pipeline:**

```java
Stream<DataRecord> pipeline = reader.lines()
    .filter(line -> !line.trim().isEmpty())     // Intermediate
    .map(line -> parseLine(line));              // Intermediate
    
// Nothing executed yet!

pipeline.forEach(record -> process(record));    // Terminal - now it runs
```

**Benefits:**
- No work done until needed
- Pipeline optimizations possible
- Memory efficient

---

## Error Handling

### 1. Retry Strategy

```java
private CompletableFuture<Void> sendWithRetry(DataRecord record, byte[] data, int attempt) {
    return doSend(record, data)
        .handle((result, error) -> {
            if (error == null) {
                metrics.recordSuccess();
                return CompletableFuture.completedFuture(null);
            } else {
                if (attempt < maxRetries) {
                    long delay = calculateBackoff(attempt);
                    return CompletableFuture
                        .delayedExecutor(delay, TimeUnit.MILLISECONDS)
                        .execute(() -> sendWithRetry(record, data, attempt + 1));
                } else {
                    metrics.recordFailure();
                    return CompletableFuture.failedFuture(error);
                }
            }
        });
}
```

### 2. Dead Letter Queue

**Purpose:** Zero data loss

**When record goes to DLQ:**
1. Fails all retry attempts
2. Transformation fails
3. Validation fails

**DLQ Format (JSONL):**

```json
{
  "recordId": "uuid",
  "recordNumber": 123,
  "sourceFile": "input.csv",
  "timestamp": "2026-02-17T10:00:00Z",
  "failedSink": "rest-api-sink",
  "error": "Connection timeout",
  "data": { "original": "data" }
}
```

**Benefits:**
- Can replay failed records
- Audit trail
- Debug production issues

### 3. Graceful Shutdown

```java
private void shutdown() {
    running.set(false);                    // Stop accepting new work
    virtualThreadExecutor.shutdown();       // Initiate shutdown
    executor.awaitTermination(5, MINUTES); // Wait for completion
    
    fileReader.close();                    // Close resources
    sinks.forEach(DataSink::close);
    deadLetterQueue.close();
    
    monitor.printFinalStats();             // Report results
}
```

---

## Testing Strategy

### 1. Unit Tests

**Test individual components:**

```java
@Test
void testJsonTransformation() {
    DataRecord record = new DataRecord(data, "test.csv", 1);
    JsonTransformer transformer = new JsonTransformer();
    
    byte[] result = transformer.transform(record);
    
    assertNotNull(result);
    assertTrue(new String(result).contains("expected-data"));
}
```

**Coverage targets:**
- Transformers: 90%+
- Readers: 85%+
- Core classes: 85%+
- Overall: 80%+

### 2. Integration Tests

**Test component interactions:**

```java
@Test
void testEndToEndProcessing() {
    FanOutConfig config = createTestConfig();
    FanOutEngine engine = new FanOutEngine(config);
    
    engine.start();
    
    // Verify results
    assertTrue(engine.getMonitor().getSuccessRate() > 95.0);
}
```

### 3. Performance Tests

**Measure throughput:**

```bash
time java -Xmx512m -jar fanout-engine.jar

# Expected:
# - 8000+ records/sec
# - Memory < 512 MB
# - No OutOfMemoryError
```

### 4. Load Tests

**Generate large datasets:**

```bash
# Generate 1M records
for i in {1..1000000}; do
  echo "$i,User$i,user$i@test.com,100.00,2026-02-17T10:00:00Z"
done > large-test.csv
```

---

## Key Implementation Decisions

### Why Java 21?

1. **Virtual Threads**: Game changer for high concurrency
2. **Pattern Matching**: Cleaner switch expressions
3. **Records**: Immutable data carriers
4. **Text Blocks**: Readable multi-line strings

### Why Streaming?

1. **Memory Efficiency**: O(1) vs O(n)
2. **Lazy Evaluation**: Only process what's needed
3. **Functional Style**: Composable operations
4. **Pipeline Optimizations**: Compiler can optimize

### Why CompletableFuture?

1. **Composability**: Chain operations
2. **Error Handling**: Built-in exception handling
3. **Asynchronous**: Non-blocking operations
4. **Integration**: Works well with Virtual Threads

### Why Bounded Queues?

1. **Backpressure**: Prevents memory overflow
2. **Flow Control**: Slows producer when consumers lag
3. **Predictable**: Fixed memory footprint
4. **Simple**: Easy to reason about

---

## Deployment Considerations

### JVM Tuning for Production

```bash
java -Xmx512m \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -XX:+HeapDumpOnOutOfMemoryError \
     -XX:HeapDumpPath=./heapdumps \
     -Xlog:gc*:file=gc.log \
     -jar fanout-engine.jar
```

### Monitoring in Production

- **JMX**: Enable JMX for runtime monitoring
- **Metrics**: Send to Prometheus/Grafana
- **Alerts**: Configure alerts for failures
- **Logs**: Centralize with ELK/Splunk

### Scaling

**Vertical Scaling:**
- Increase heap: `-Xmx1024m`
- More CPU cores: Better parallelism

**Horizontal Scaling:**
- Partition input files
- Run multiple instances
- Use message queue for coordination

---

## Conclusion

This implementation demonstrates:

✅ Memory-efficient processing (100GB with 512MB)  
✅ High concurrency (Virtual Threads)  
✅ Multiple formats (JSON, XML, Protobuf, Avro)  
✅ Robust error handling (Retry + DLQ)  
✅ Rate limiting and backpressure  
✅ Real-time monitoring  
✅ Production-ready code quality

The key insight: **Stream everything, limit queues, scale with Virtual Threads.**
