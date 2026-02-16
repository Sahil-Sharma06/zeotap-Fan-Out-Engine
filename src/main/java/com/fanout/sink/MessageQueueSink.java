package com.fanout.sink;

import com.fanout.config.SinkConfig;
import com.fanout.model.DataRecord;
import com.fanout.transformer.DataTransformer;

import java.util.concurrent.CompletableFuture;

/**
 * Message Queue sink - sends data to a message queue.
 * Simulated implementation (would use RabbitMQ, Kafka, etc. in production).
 */
public class MessageQueueSink extends AbstractDataSink {
    
    private final String endpoint;
    private final String queueName;
    
    public MessageQueueSink(SinkConfig config, DataTransformer transformer) {
        super(config, transformer);
        this.endpoint = config.getEndpoint();
        this.queueName = config.getQueueName();
        logger.info("Initialized Message Queue sink: {} -> {} (queue: {})", 
                   config.getName(), endpoint, queueName);
    }
    
    @Override
    protected CompletableFuture<Void> doSend(DataRecord record, byte[] transformedData) {
        return CompletableFuture.runAsync(() -> {
            try {
                // Simulate message queue publish
                // In production, use RabbitMQ client, Kafka producer, etc.
                logger.debug("Publishing {} bytes to queue: {}", transformedData.length, queueName);
                
                // Simulate publish latency (MQ is very fast)
                Thread.sleep(1 + (int)(Math.random() * 3));
                
                // Simulate occasional failures (2% failure rate - MQ is reliable)
                if (Math.random() < 0.02) {
                    throw new RuntimeException("Simulated MQ error");
                }
                
                logger.trace("Successfully published record {} to queue", record.getId());
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Send interrupted", e);
            }
        });
    }
}
