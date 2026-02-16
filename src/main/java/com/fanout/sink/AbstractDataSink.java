package com.fanout.sink;

import com.fanout.config.RetryConfig;
import com.fanout.config.SinkConfig;
import com.fanout.model.DataRecord;
import com.fanout.transformer.DataTransformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Base class for all data sinks providing common functionality.
 */
public abstract class AbstractDataSink implements DataSink {
    protected final Logger logger = LoggerFactory.getLogger(getClass());
    protected final SinkConfig config;
    protected final DataTransformer transformer;
    protected final SinkMetrics metrics;
    protected final RateLimiter rateLimiter;
    
    protected AbstractDataSink(SinkConfig config, DataTransformer transformer) {
        this.config = config;
        this.transformer = transformer;
        this.metrics = new SinkMetrics(config.getName());
        this.rateLimiter = new RateLimiter(config.getRateLimit());
    }
    
    @Override
    public CompletableFuture<Void> send(DataRecord record, byte[] transformedData) {
        return rateLimiter.acquire()
            .thenCompose(permit -> sendWithRetry(record, transformedData, 0));
    }
    
    private CompletableFuture<Void> sendWithRetry(DataRecord record, byte[] transformedData, int attempt) {
        return doSend(record, transformedData)
            .handle((result, throwable) -> {
                if (throwable == null) {
                    metrics.recordSuccess(transformedData.length);
                    return CompletableFuture.<Void>completedFuture(null);
                } else {
                    RetryConfig retryConfig = config.getRetryConfig();
                    if (retryConfig != null && attempt < retryConfig.getMaxRetries()) {
                        metrics.recordRetry();
                        long delay = calculateBackoff(attempt, retryConfig);
                        logger.warn("Send failed for {}, retrying in {}ms (attempt {}/{}): {}",
                                   config.getName(), delay, attempt + 1, 
                                   retryConfig.getMaxRetries(), throwable.getMessage());
                        
                        return CompletableFuture
                            .supplyAsync(() -> null, CompletableFuture.delayedExecutor(delay, TimeUnit.MILLISECONDS))
                            .thenCompose(v -> sendWithRetry(record, transformedData, attempt + 1));
                    } else {
                        metrics.recordFailure(transformedData.length);
                        logger.error("Send failed permanently for {} after {} attempts", 
                                    config.getName(), attempt, throwable);
                        return CompletableFuture.<Void>failedFuture(throwable);
                    }
                }
            })
            .thenCompose(future -> future);
    }
    
    private long calculateBackoff(int attempt, RetryConfig retryConfig) {
        long delay = (long) (retryConfig.getInitialDelay() * 
                            Math.pow(retryConfig.getBackoffMultiplier(), attempt));
        return Math.min(delay, retryConfig.getMaxDelay());
    }
    
    /**
     * Implemented by subclasses to perform the actual send operation.
     */
    protected abstract CompletableFuture<Void> doSend(DataRecord record, byte[] transformedData);
    
    @Override
    public String getName() {
        return config.getName();
    }
    
    @Override
    public String getType() {
        return config.getType().toString();
    }
    
    @Override
    public SinkMetrics getMetrics() {
        return metrics;
    }
    
    @Override
    public boolean isHealthy() {
        return true;  // Override in subclasses for actual health checks
    }
    
    @Override
    public void close() throws IOException {
        // Override in subclasses if needed
    }
}
