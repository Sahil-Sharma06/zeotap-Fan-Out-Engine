package com.fanout.sink;

import com.fanout.model.DataRecord;

import java.io.Closeable;
import java.util.concurrent.CompletableFuture;

/**
 * Interface for data sinks that receive transformed data.
 * All sinks are asynchronous to support high throughput.
 */
public interface DataSink extends Closeable {
    
    /**
     * Send a record to this sink asynchronously.
     * 
     * @param record Original record
     * @param transformedData Transformed data bytes
     * @return CompletableFuture that completes when send succeeds or fails
     */
    CompletableFuture<Void> send(DataRecord record, byte[] transformedData);
    
    /**
     * Get the sink name.
     * 
     * @return Sink name
     */
    String getName();
    
    /**
     * Get the sink type.
     * 
     * @return Sink type
     */
    String getType();
    
    /**
     * Check if sink is healthy and ready to accept data.
     * 
     * @return true if healthy
     */
    boolean isHealthy();
    
    /**
     * Get metrics about this sink.
     * 
     * @return Sink metrics
     */
    SinkMetrics getMetrics();
}
