package com.fanout.sink;

import com.fanout.config.SinkConfig;
import com.fanout.model.DataRecord;
import com.fanout.transformer.DataTransformer;

import java.util.concurrent.CompletableFuture;

/**
 * gRPC sink - sends data via gRPC protocol.
 * Simulated implementation (would use actual gRPC stub in production).
 */
public class GrpcSink extends AbstractDataSink {
    
    private final String endpoint;
    
    public GrpcSink(SinkConfig config, DataTransformer transformer) {
        super(config, transformer);
        this.endpoint = config.getEndpoint();
        logger.info("Initialized gRPC sink: {} -> {}", config.getName(), endpoint);
    }
    
    @Override
    protected CompletableFuture<Void> doSend(DataRecord record, byte[] transformedData) {
        return CompletableFuture.runAsync(() -> {
            try {
                // Simulate gRPC call
                // In production, use generated gRPC client stub
                logger.debug("Sending {} bytes via gRPC to: {}", transformedData.length, endpoint);
                
                // Simulate network latency (gRPC is faster than REST)
                Thread.sleep(2 + (int)(Math.random() * 5));
                
                // Simulate occasional failures (3% failure rate)
                if (Math.random() < 0.03) {
                    throw new RuntimeException("Simulated gRPC error");
                }
                
                logger.trace("Successfully sent record {} via gRPC", record.getId());
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Send interrupted", e);
            }
        });
    }
}
