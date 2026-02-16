package com.fanout.sink;

import com.fanout.config.SinkConfig;
import com.fanout.model.DataRecord;
import com.fanout.transformer.DataTransformer;

import java.util.concurrent.CompletableFuture;

/**
 * REST API sink - sends data via HTTP POST.
 * Simulated implementation (would use actual HTTP client in production).
 */
public class RestApiSink extends AbstractDataSink {
    
    private final String endpoint;
    
    public RestApiSink(SinkConfig config, DataTransformer transformer) {
        super(config, transformer);
        this.endpoint = config.getEndpoint();
        logger.info("Initialized REST API sink: {} -> {}", config.getName(), endpoint);
    }
    
    @Override
    protected CompletableFuture<Void> doSend(DataRecord record, byte[] transformedData) {
        return CompletableFuture.runAsync(() -> {
            try {
                // Simulate HTTP POST request
                // In production, use java.net.http.HttpClient or similar
                logger.debug("Sending {} bytes to REST endpoint: {}", transformedData.length, endpoint);
                
                // Simulate network latency
                Thread.sleep(5 + (int)(Math.random() * 10));
                
                // Simulate occasional failures (5% failure rate for testing)
                if (Math.random() < 0.05) {
                    throw new RuntimeException("Simulated REST API error");
                }
                
                logger.trace("Successfully sent record {} to {}", record.getId(), endpoint);
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Send interrupted", e);
            }
        });
    }
}
