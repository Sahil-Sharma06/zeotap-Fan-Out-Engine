package com.fanout.sink;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Token bucket rate limiter for controlling throughput to sinks.
 * Implements rate limiting using permits.
 */
public class RateLimiter {
    private final Semaphore semaphore;
    private final int permitsPerSecond;
    private final Thread refillThread;
    private volatile boolean running = true;
    
    public RateLimiter(int permitsPerSecond) {
        this.permitsPerSecond = permitsPerSecond;
        this.semaphore = new Semaphore(permitsPerSecond);
        
        // Refill permits every second
        this.refillThread = Thread.ofVirtual().start(() -> {
            while (running) {
                try {
                    Thread.sleep(1000);
                    int permitsToAdd = permitsPerSecond - semaphore.availablePermits();
                    if (permitsToAdd > 0) {
                        semaphore.release(permitsToAdd);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }
    
    public CompletableFuture<Void> acquire() {
        return CompletableFuture.runAsync(() -> {
            try {
                semaphore.acquire();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Rate limiter interrupted", e);
            }
        });
    }
    
    public boolean tryAcquire(long timeout, TimeUnit unit) {
        try {
            return semaphore.tryAcquire(timeout, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
    
    public int available() {
        return semaphore.availablePermits();
    }
    
    public void shutdown() {
        running = false;
        refillThread.interrupt();
    }
}
