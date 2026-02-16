package com.fanout.monitoring;

import com.fanout.sink.DataSink;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Monitors and reports on fan-out engine performance.
 * Provides real-time metrics and statistics.
 */
public class PerformanceMonitor {
    private static final Logger logger = LoggerFactory.getLogger(PerformanceMonitor.class);
    
    private final Instant startTime;
    private final AtomicLong recordsProcessed = new AtomicLong(0);
    private final AtomicLong recordsSucceeded = new AtomicLong(0);
    private final AtomicLong recordsFailed = new AtomicLong(0);
    private final AtomicLong bytesProcessed = new AtomicLong(0);
    
    private volatile Instant lastUpdateTime;
    private volatile long lastRecordCount = 0;
    
    public PerformanceMonitor() {
        this.startTime = Instant.now();
        this.lastUpdateTime = startTime;
    }
    
    public void recordProcessed() {
        recordsProcessed.incrementAndGet();
    }
    
    public void recordSuccess() {
        recordsSucceeded.incrementAndGet();
    }
    
    public void recordFailure() {
        recordsFailed.incrementAndGet();
    }
    
    public void recordBytes(long bytes) {
        bytesProcessed.addAndGet(bytes);
    }
    
    public long getRecordsProcessed() {
        return recordsProcessed.get();
    }
    
    public long getRecordsSucceeded() {
        return recordsSucceeded.get();
    }
    
    public long getRecordsFailed() {
        return recordsFailed.get();
    }
    
    public long getBytesProcessed() {
        return bytesProcessed.get();
    }
    
    public Duration getElapsedTime() {
        return Duration.between(startTime, Instant.now());
    }
    
    public double getThroughput() {
        Duration elapsed = getElapsedTime();
        if (elapsed.toSeconds() == 0) {
            return 0.0;
        }
        return (double) recordsProcessed.get() / elapsed.toSeconds();
    }
    
    public double getCurrentThroughput() {
        Instant now = Instant.now();
        Duration sinceLast = Duration.between(lastUpdateTime, now);
        
        if (sinceLast.toSeconds() == 0) {
            return 0.0;
        }
        
        long recordsSinceLast = recordsProcessed.get() - lastRecordCount;
        double currentThroughput = (double) recordsSinceLast / sinceLast.toSeconds();
        
        lastUpdateTime = now;
        lastRecordCount = recordsProcessed.get();
        
        return currentThroughput;
    }
    
    public double getSuccessRate() {
        long total = recordsSucceeded.get() + recordsFailed.get();
        return total > 0 ? (double) recordsSucceeded.get() / total * 100.0 : 0.0;
    }
    
    public String formatElapsedTime() {
        Duration duration = getElapsedTime();
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        long seconds = duration.toSecondsPart();
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
    
    public void printStatus(List<DataSink> sinks, int queueSize, int queueCapacity) {
        System.out.println("\n" + "=".repeat(80));
        System.out.println("FAN-OUT ENGINE STATUS");
        System.out.println("=".repeat(80));
        System.out.printf("Runtime:              %s%n", formatElapsedTime());
        System.out.printf("Records Processed:    %,d%n", recordsProcessed.get());
        System.out.printf("Records Succeeded:    %,d%n", recordsSucceeded.get());
        System.out.printf("Records Failed:       %,d%n", recordsFailed.get());
        System.out.printf("Success Rate:         %.2f%%%n", getSuccessRate());
        System.out.printf("Throughput (avg):     %.2f records/sec%n", getThroughput());
        System.out.printf("Throughput (current): %.2f records/sec%n", getCurrentThroughput());
        System.out.printf("Bytes Processed:      %,d (%.2f MB)%n", 
                         bytesProcessed.get(), bytesProcessed.get() / 1_048_576.0);
        System.out.printf("Queue Size:           %,d / %,d (%.1f%% full)%n",
                         queueSize, queueCapacity, 
                         (double) queueSize / queueCapacity * 100.0);
        
        // Memory stats
        Runtime runtime = Runtime.getRuntime();
        long usedMemory = runtime.totalMemory() - runtime.freeMemory();
        long maxMemory = runtime.maxMemory();
        System.out.printf("Memory Usage:         %,d MB / %,d MB (%.1f%%)%n",
                         usedMemory / 1_048_576, maxMemory / 1_048_576,
                         (double) usedMemory / maxMemory * 100.0);
        
        System.out.println("\nSink Statistics:");
        System.out.println("-".repeat(80));
        for (DataSink sink : sinks) {
            System.out.println(sink.getMetrics());
        }
        System.out.println("=".repeat(80));
    }
    
    public void printFinalStats(List<DataSink> sinks) {
        System.out.println("\n" + "=".repeat(80));
        System.out.println("FINAL STATISTICS");
        System.out.println("=".repeat(80));
        System.out.printf("Total Runtime:        %s%n", formatElapsedTime());
        System.out.printf("Total Records:        %,d%n", recordsProcessed.get());
        System.out.printf("Records Succeeded:    %,d%n", recordsSucceeded.get());
        System.out.printf("Records Failed:       %,d%n", recordsFailed.get());
        System.out.printf("Success Rate:         %.2f%%%n", getSuccessRate());
        System.out.printf("Average Throughput:   %.2f records/sec%n", getThroughput());
        System.out.printf("Total Bytes:          %,d (%.2f MB)%n",
                         bytesProcessed.get(), bytesProcessed.get() / 1_048_576.0);
        
        System.out.println("\nFinal Sink Statistics:");
        System.out.println("-".repeat(80));
        for (DataSink sink : sinks) {
            System.out.println(sink.getMetrics());
        }
        System.out.println("=".repeat(80));
    }
}
