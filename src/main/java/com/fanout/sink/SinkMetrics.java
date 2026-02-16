package com.fanout.sink;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Metrics for a data sink.
 */
public class SinkMetrics {
    private final String sinkName;
    private final AtomicLong recordsSent = new AtomicLong(0);
    private final AtomicLong recordsFailed = new AtomicLong(0);
    private final AtomicLong bytesSuccess = new AtomicLong(0);
    private final AtomicLong bytesSent = new AtomicLong(0);
    private final AtomicLong retries = new AtomicLong(0);
    
    public SinkMetrics(String sinkName) {
        this.sinkName = sinkName;
    }
    
    public void recordSuccess(long bytes) {
        recordsSent.incrementAndGet();
        bytesSent.addAndGet(bytes);
    }
    
    public void recordFailure(long bytes) {
        recordsFailed.incrementAndGet();
    }
    
    public void recordRetry() {
        retries.incrementAndGet();
    }
    
    public String getSinkName() {
        return sinkName;
    }
    
    public long getRecordsSent() {
        return recordsSent.get();
    }
    
    public long getRecordsFailed() {
        return recordsFailed.get();
    }
    
    public long getBytesSent() {
        return bytesSent.get();
    }
    
    public long getRetries() {
        return retries.get();
    }
    
    public double getSuccessRate() {
        long total = recordsSent.get() + recordsFailed.get();
        return total > 0 ? (double) recordsSent.get() / total * 100.0 : 0.0;
    }
    
    @Override
    public String toString() {
        return String.format("%s: sent=%d, failed=%d, bytes=%d, retries=%d, success=%.2f%%",
                sinkName, recordsSent.get(), recordsFailed.get(), 
                bytesSent.get(), retries.get(), getSuccessRate());
    }
}
