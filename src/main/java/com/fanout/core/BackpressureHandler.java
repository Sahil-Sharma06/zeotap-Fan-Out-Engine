package com.fanout.core;

import com.fanout.config.ProcessingConfig;
import com.fanout.model.DataRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Manages backpressure to prevent memory overflow.
 * Uses bounded queue to control flow.
 */
public class BackpressureHandler {
    private static final Logger logger = LoggerFactory.getLogger(BackpressureHandler.class);
    
    private final BlockingQueue<DataRecord> queue;
    private final long blockingTimeout;
    private final boolean enabled;
    
    public BackpressureHandler(ProcessingConfig.BackpressureConfig config) {
        this.enabled = config.isEnabled();
        this.blockingTimeout = config.getBlockingTimeout();
        this.queue = new ArrayBlockingQueue<>(config.getMaxQueueSize());
        
        logger.info("Backpressure handler initialized: enabled={}, maxQueueSize={}, timeout={}ms",
                   enabled, config.getMaxQueueSize(), blockingTimeout);
    }
    
    /**
     * Add a record to the processing queue.
     * Blocks if queue is full (backpressure).
     */
    public boolean offer(DataRecord record) {
        if (!enabled) {
            return true;  // No backpressure control
        }
        
        try {
            boolean accepted = queue.offer(record, blockingTimeout, TimeUnit.MILLISECONDS);
            if (!accepted) {
                logger.warn("Backpressure activated: queue full, record rejected");
            }
            return accepted;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
    
    /**
     * Take a record from the queue for processing.
     */
    public DataRecord take() throws InterruptedException {
        return queue.take();
    }
    
    /**
     * Poll for a record with timeout.
     */
    public DataRecord poll(long timeout, TimeUnit unit) throws InterruptedException {
        return queue.poll(timeout, unit);
    }
    
    /**
     * Get current queue size.
     */
    public int getQueueSize() {
        return queue.size();
    }
    
    /**
     * Get remaining capacity.
     */
    public int getRemainingCapacity() {
        return queue.remainingCapacity();
    }
    
    /**
     * Check if queue is nearly full (>90%).
     */
    public boolean isNearlyFull() {
        return (double) queue.size() / (queue.size() + queue.remainingCapacity()) > 0.9;
    }
}
