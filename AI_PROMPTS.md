# AI Prompts Used for Development

This document contains all the prompts used with AI coding assistants (GitHub Copilot, Cursor, Claude) during the development of the High-Throughput Fan-Out Engine.

---

## Session 1: Project Setup & Architecture

### Prompt 1: Initial Project Structure
```
Create a Maven project structure for a Java 21 application called "High-Throughput Fan-Out Engine".

Requirements:
- Use Java 21 features (Virtual Threads, Pattern Matching)
- Include dependencies for: Jackson (JSON/XML/CSV), Protobuf, gRPC, Avro, JUnit 5, Mockito
- Create a fat JAR with Maven Shade Plugin
- Set up proper directory structure with src/main/java and src/test/java
- Include JaCoCo for code coverage
```

### Prompt 2: Configuration Design
```
Design a YAML-based configuration system for the fan-out engine.

The configuration should support:
1. Source configuration (file path, type: CSV/JSONL/FIXED_WIDTH, batch size)
2. Multiple sink configurations (name, type, endpoint, format, rate limit)
3. Retry configuration per sink (max retries, initial delay, backoff multiplier)
4. Processing configuration (virtual threads, backpressure, DLQ settings)
5. Monitoring configuration (update interval, metrics enabled)

Create:
- FanOutConfig.java and related config classes
- application.yaml with example configuration
- Validation logic for required fields
```

---

## Session 2: File Reading & Streaming

### Prompt 3: Memory-Efficient CSV Reader
```
Implement a memory-efficient CSV file reader that:
1. Uses Java NIO and streaming (Files.lines())
2. Processes files line-by-line without loading entire file into memory
3. Supports configurable delimiter and header rows
4. Returns a Stream<DataRecord> for lazy evaluation
5. Handles malformed lines gracefully
6. Can process 100GB files with only 512MB heap

Create CsvFileReader.java that implements FileReader interface.
Show how streaming prevents OutOfMemoryError.
```

### Prompt 4: JSONL and Fixed-Width Readers
```
Create two additional file readers:

1. JsonlFileReader - for JSON Lines format:
   - Each line is a separate JSON object
   - Parse using Jackson ObjectMapper
   - Stream-based processing
   
2. FixedWidthFileReader - for fixed-width files:
   - Parse based on configured field widths
   - Support field names mapping
   - Handle lines shorter than expected

Both should follow the same streaming pattern as CsvFileReader.
```

---

## Session 3: Data Transformation

### Prompt 5: Transformer Strategy Pattern
```
Implement the Strategy pattern for data transformation.

Create:
1. DataTransformer interface with:
   - byte[] transform(DataRecord record)
   - String getFormat()
   - String getContentType()

2. Four implementations:
   - JsonTransformer - using Jackson
   - XmlTransformer - using Jackson XML
   - ProtobufTransformer - using Protocol Buffers
   - AvroTransformer - using Apache Avro

3. TransformerFactory to create transformers based on config

Each transformer should convert DataRecord to its target format efficiently.
```

### Prompt 6: Avro Schema Design
```
Create an Apache Avro schema for DataRecord that includes:
- id (string)
- timestamp (string in ISO-8601 format)
- source (string - source file path)
- recordNumber (long)
- data (map<string, string>)

Implement AvroTransformer that:
1. Uses the schema to create GenericRecord
2. Serializes to binary format using BinaryEncoder
3. Handles nested data structures
4. Is memory-efficient (no intermediate copies)
```

---

## Session 4: Sinks & Rate Limiting

### Prompt 7: Abstract Sink with Retry Logic
```
Create AbstractDataSink base class that provides:

1. Rate limiting using token bucket algorithm
2. Retry logic with exponential backoff
3. CompletableFuture-based async sending
4. Metrics tracking (success, failures, retries)

The retry logic should:
- Use configurable max retries, initial delay, max delay
- Calculate backoff: initialDelay × multiplier^attempt
- Cap at maxDelay
- Return failed future if max retries exceeded

Subclasses should only implement doSend() method.
```

### Prompt 8: Token Bucket Rate Limiter
```
Implement a token bucket rate limiter that:

1. Uses Semaphore for permit management
2. Refills permits every second using a virtual thread
3. Supports configurable permits per second
4. Returns CompletableFuture<Void> for async acquire
5. Allows checking available permits

The implementation should:
- Be thread-safe
- Work efficiently with virtual threads
- Not busy-wait or spin
- Gracefully shutdown the refill thread
```

### Prompt 9: Data Sink Implementations
```
Create four DataSink implementations:

1. RestApiSink - HTTP POST to REST endpoint
   - Simulated (would use HttpClient in production)
   - 5% simulated failure rate for testing
   - 5-15ms simulated latency

2. GrpcSink - gRPC service call
   - 3% failure rate
   - 2-7ms latency

3. MessageQueueSink - publish to message queue
   - 2% failure rate (most reliable)
   - 1-3ms latency

4. WideColumnDbSink - write to Cassandra-like DB
   - 4% failure rate
   - 3-10ms latency

All should extend AbstractDataSink for retry logic.
```

---

## Session 5: Backpressure & Flow Control

### Prompt 10: Backpressure Handler
```
Implement a backpressure handler that:

1. Uses ArrayBlockingQueue with configurable max size
2. Blocks when queue is full (apply backpressure)
3. Has configurable blocking timeout
4. Provides methods to:
   - offer(DataRecord) - with timeout
   - take() - blocking
   - poll(timeout) - with timeout
   - getQueueSize() and getRemainingCapacity()
   - isNearlyFull() - returns true if >90% full

This prevents memory overflow when sinks are slower than reader.
```

### Prompt 11: Dead Letter Queue
```
Create a Dead Letter Queue (DLQ) that:

1. Writes failed records to JSONL file
2. Includes:
   - Original record data
   - Record ID and number
   - Failed sink name
   - Error message
   - Timestamp
3. Has configurable max size
4. Creates output directory if needed
5. Flushes after each write for durability
6. Thread-safe for concurrent writes
7. Provides getRecordCount() for monitoring

This ensures zero data loss - all failed records are preserved.
```

---

## Session 6: Virtual Threads & Concurrency

### Prompt 12: Virtual Thread Executor Setup
```
Explain and implement Virtual Thread usage in the fan-out engine.

Show:
1. How to create a virtual thread executor:
   Executors.newVirtualThreadPerTaskExecutor()

2. Why virtual threads are better than platform threads for this use case:
   - Memory comparison (1 KB vs 1 MB per thread)
   - I/O-bound operations (network calls to sinks)
   - Can block without tying up OS threads

3. How to process records concurrently:
   - Submit tasks to virtual thread executor
   - Handle CompletableFuture results
   - Wait for all completions

4. Proper shutdown:
   - executor.shutdown()
   - awaitTermination with timeout
   - shutdownNow() if timeout exceeded
```

### Prompt 13: Async Processing Pipeline
```
Design the async processing pipeline:

For each record:
1. Read from stream (main thread)
2. Offer to backpressure queue (blocks if full)
3. Submit to virtual thread executor
4. For each sink (parallel):
   a. Acquire rate limit permit (async)
   b. Transform data
   c. Send to sink (async)
   d. Handle result:
      - Success: update metrics
      - Failure: retry with backoff
      - Final failure: write to DLQ
5. Wait for all sinks to complete

Use CompletableFuture composition to chain these operations.
```

---

## Session 7: Monitoring & Metrics

### Prompt 14: Performance Monitor
```
Create a PerformanceMonitor class that tracks:

1. Records processed, succeeded, failed
2. Bytes processed
3. Throughput (average and current)
4. Success rate
5. Elapsed time
6. Memory usage

Provide methods:
- recordProcessed(), recordSuccess(), recordFailure()
- getThroughput() - total records / elapsed seconds
- getCurrentThroughput() - records since last update
- printStatus() - display real-time statistics
- printFinalStats() - display summary at end

Use AtomicLong for thread-safe counters.
Format output with nice borders and alignment.
```

### Prompt 15: Real-time Status Display
```
Design a real-time status display that shows:

Every 5 seconds, print:
═══════════════════════════════════════════════════
FAN-OUT ENGINE STATUS
═══════════════════════════════════════════════════
Runtime:              00:05:23
Records Processed:    150,234
Records Succeeded:    149,890
Records Failed:       344
Success Rate:         99.77%
Throughput (avg):     8,234 records/sec
Throughput (current): 8,156 records/sec
Bytes Processed:      45,234,567 (43.12 MB)
Queue Size:           234 / 10,000 (2.3% full)
Memory Usage:         384 MB / 512 MB (75.0%)

Sink Statistics:
─────────────────────────────────────────────────
rest-api-sink: sent=37,500, failed=86, retries=234, success=99.77%
grpc-sink: sent=37,558, failed=75, ...
───────────────────────────────────────────────────

Use ScheduledExecutorService to update every N seconds.
```

---

## Session 8: Main Engine & Integration

### Prompt 16: FanOutEngine Main Class
```
Create the main FanOutEngine class that orchestrates everything:

1. Load configuration from YAML
2. Initialize all components:
   - FileReader
   - DataSinks (with transformers)
   - BackpressureHandler
   - DeadLetterQueue
   - PerformanceMonitor
   - Virtual thread executor

3. Start processing:
   - Start monitoring scheduler
   - Read records from stream
   - Apply backpressure
   - Submit to virtual thread executor
   - Process each record
   - Wait for completion

4. Graceful shutdown:
   - Stop accepting new records
   - Wait for in-flight records
   - Close all resources
   - Print final statistics

5. Error handling:
   - Log errors
   - Continue processing other records
   - Write failures to DLQ

Make it production-ready with proper logging and exception handling.
```

### Prompt 17: Banner and Startup Display
```
Create an attractive ASCII banner for startup:

════════════════════════════════════════════════
║   High-Throughput Fan-Out Engine             ║
║            Starting...                       ║
════════════════════════════════════════════════
Configuration:
  Source: data/input.csv (CSV)
  Sinks: 4 enabled
  Batch Size: 1000
  Virtual Threads: true
  Backpressure: true
  Dead Letter Queue: true
════════════════════════════════════════════════

Show configuration summary on startup.
Use box-drawing characters for nice formatting.
```

---

## Session 9: Testing

### Prompt 18: Unit Test Structure
```
Create comprehensive unit tests:

1. JsonTransformerTest:
   - Test successful transformation
   - Test with empty data
   - Test with nested objects
   - Verify JSON structure
   - Test getFormat() and getContentType()

2. CsvFileReaderTest:
   - Test with headers
   - Test without headers
   - Test with different delimiters
   - Test empty file
   - Test malformed lines
   - Use @TempDir for temporary files

3. ConfigTest:
   - Test validation logic
   - Test required fields
   - Test default values
   - Test YAML loading

Aim for >80% code coverage.
Use JUnit 5, Mockito, and AssertJ.
```

### Prompt 19: Integration Test
```
Create an integration test that:

1. Creates a temporary CSV file with test data
2. Sets up configuration with all sinks
3. Runs the FanOutEngine
4. Verifies:
   - All records processed
   - Success rate >95%
   - No OutOfMemoryError
   - Metrics are correct
   - DLQ contains only actual failures

Use @BeforeEach and @AfterEach for setup/cleanup.
Mock external dependencies (HTTP, gRPC, etc).
```

---

## Session 10: Documentation

### Prompt 20: README Creation
```
Create a comprehensive README.md that includes:

1. Project overview and features
2. Prerequisites (Java 21, Maven)
3. Quick start guide (build and run)
4. Configuration examples
5. Project structure
6. Usage examples for different file formats
7. Performance benchmarks
8. Troubleshooting section
9. Architecture diagram (text-based)
10. API documentation
11. Contributing guide
12. License

Use proper Markdown formatting with:
- Badges for Java version, build status
- Code blocks with syntax highlighting
- Tables for benchmarks
- Emojis for visual appeal (🚀, ⚙️, 📊, etc.)
```

### Prompt 21: Implementation Guide
```
Create IMPLEMENTATION_GUIDE.md that explains:

1. Architecture overview with diagrams
2. Memory management strategy:
   - Why streaming is essential
   - How bounded queues work
   - Virtual thread memory model
3. Concurrency model in detail
4. Design patterns used and why
5. Performance optimizations
6. Error handling strategies
7. Testing approach
8. Key implementation decisions

Target audience: Developers who want to understand how it works.
Include code snippets and memory/performance comparisons.
```

### Prompt 22: Javadoc Generation
```
Add comprehensive Javadoc to all public APIs:

Classes:
- Class-level: Purpose, key features, usage example
- Constructor: Parameters and their purpose
- Methods: What it does, parameters, return value, exceptions

Example:
/**
 * Memory-efficient CSV file reader using Java NIO and streaming.
 * Processes files line-by-line without loading entire file into memory.
 * 
 * <p>Example usage:</p>
 * <pre>{@code
 * CsvConfig config = new CsvConfig();
 * config.setHasHeader(true);
 * 
 * try (CsvFileReader reader = new CsvFileReader("input.csv", config)) {
 *     reader.readRecords().forEach(record -> process(record));
 * }
 * }</pre>
 * 
 * @author Your Name
 * @since 1.0.0
 */

Generate with: mvn javadoc:javadoc
```

---

## Session 11: Optimization & Tuning

### Prompt 23: Performance Profiling
```
Help me profile the application to find bottlenecks:

1. Add JVM flags for profiling:
   -XX:StartFlightRecording
   -Xlog:gc*
   -XX:+HeapDumpOnOutOfMemoryError

2. Identify hot spots:
   - Which methods consume most CPU?
   - Where are memory allocations happening?
   - Are there any blocking operations?

3. Optimization opportunities:
   - Can we reduce object creation?
   - Are streams being used efficiently?
   - Is serialization optimized?

4. Memory tuning:
   - Heap size recommendations
   - GC algorithm selection (G1GC vs ZGC)
   - GC pause time optimization
```

### Prompt 24: Throughput Optimization
```
I'm currently getting 5,000 records/sec but need 8,000+. Help me optimize:

Current setup:
- Virtual threads: enabled
- Rate limits: 500/sec per sink
- Backpressure queue: 10,000
- Batch size: 1000

What can I adjust?
Consider:
- Increasing rate limits
- Larger queue size
- Parallel streams
- Buffer sizes
- Serialization improvements
- Reducing logging

Provide specific recommendations with expected impact.
```

---

## Session 12: Deployment & Production

### Prompt 25: Docker Deployment
```
Create a Docker configuration for production deployment:

1. Dockerfile:
   - Use openjdk:21-jdk-slim
   - Copy JAR and config
   - Set up volumes for data and DLQ
   - Configure heap size
   - Set up health check
   - Use non-root user

2. docker-compose.yaml:
   - Fan-out engine service
   - Mock REST API service
   - Mock gRPC service
   - Prometheus for metrics
   - Grafana for visualization

3. Include startup script that:
   - Validates Java version
   - Checks available memory
   - Creates required directories
   - Sets JVM flags
```

### Prompt 26: Production Monitoring Setup
```
Set up production-ready monitoring:

1. Expose JMX metrics:
   - Heap usage
   - GC statistics
   - Thread counts
   - Custom metrics (records processed, etc.)

2. Integrate with Prometheus:
   - Create metrics endpoint
   - Export counters, gauges, histograms
   - Set up scrape configuration

3. Create Grafana dashboard:
   - Throughput over time
   - Success rate
   - Memory usage
   - GC frequency and duration
   - Per-sink metrics

4. Configure alerts:
   - Memory >90%
   - Success rate <95%
   - Throughput drops >20%
   - DLQ growing rapidly
```

---

## Session 13: Advanced Features

### Prompt 27: Schema Evolution Support
```
Add support for schema evolution in Avro format:

1. Allow multiple Avro schema versions
2. Maintain backwards compatibility
3. Handle:
   - Adding new fields (with defaults)
   - Removing optional fields
   - Renaming fields (using aliases)

4. Store schema version in output
5. Schema registry integration (optional)

This allows sinks to evolve independently without breaking the pipeline.
```

### Prompt 28: Checkpointing for Resume
```
Add checkpointing to resume processing after failure:

1. Periodically save progress:
   - Last processed record number
   - Current file position
   - Timestamp

2. On startup:
   - Check for checkpoint file
   - Resume from last position
   - Skip already processed records

3. Checkpoint format (JSON):
   {
     "sourceFile": "input.csv",
     "lastRecordNumber": 1234567,
     "lastPosition": 567890123,
     "timestamp": "2026-02-17T10:30:00Z"
   }

4. Configure checkpoint interval (every N records or N seconds)
```

---

## Summary of AI Assistance

### Total Sessions: 13
### Total Prompts: 28

### Categories:
1. **Architecture & Design** (8 prompts): Project structure, configuration, patterns
2. **Core Implementation** (10 prompts): Readers, transformers, sinks, concurrency
3. **Testing** (2 prompts): Unit tests, integration tests
4. **Documentation** (3 prompts): README, implementation guide, Javadoc
5. **Optimization** (2 prompts): Profiling, throughput tuning
6. **Deployment** (3 prompts): Docker, monitoring, production setup

### Key Learning Points:

1. **Always be specific**: Include exact requirements, constraints, and expected outputs
2. **Provide context**: Explain why you need something, not just what
3. **Ask for explanations**: Don't just ask for code, ask WHY that approach is best
4. **Iterate**: Start simple, then ask for improvements
5. **Request comparisons**: Ask AI to show wrong vs right approach
6. **Include examples**: Show the desired format/style
7. **Break down complex tasks**: One feature per prompt works better

### Best Practices Learned from AI:

✅ Streaming for memory efficiency  
✅ Virtual threads for concurrency  
✅ CompletableFuture for async  
✅ Token bucket for rate limiting  
✅ Exponential backoff for retries  
✅ Bounded queues for backpressure  
✅ Strategy pattern for flexibility  
✅ Comprehensive error handling  
✅ Real-time monitoring  
✅ Production-ready logging  

---

**Note:** These prompts can be used with any AI coding assistant (GitHub Copilot, Cursor, Claude, ChatGPT, etc.) to build similar systems or learn the patterns demonstrated in this project.
