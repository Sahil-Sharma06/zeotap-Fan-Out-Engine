package com.fanout.sink;

import com.fanout.config.SinkConfig;
import com.fanout.model.DataRecord;
import com.fanout.transformer.DataTransformer;

import java.util.concurrent.CompletableFuture;

/**
 * Wide-Column Database sink - writes to Cassandra-like databases.
 * Simulated implementation (would use Cassandra driver in production).
 */
public class WideColumnDbSink extends AbstractDataSink {
    
    private final String endpoint;
    private final String keyspace;
    private final String table;
    
    public WideColumnDbSink(SinkConfig config, DataTransformer transformer) {
        super(config, transformer);
        this.endpoint = config.getEndpoint();
        this.keyspace = config.getKeyspace();
        this.table = config.getTable();
        logger.info("Initialized Wide-Column DB sink: {} -> {}/{}.{}", 
                   config.getName(), endpoint, keyspace, table);
    }
    
    @Override
    protected CompletableFuture<Void> doSend(DataRecord record, byte[] transformedData) {
        return CompletableFuture.runAsync(() -> {
            try {
                // Simulate Cassandra INSERT
                // In production, use DataStax Java driver
                logger.debug("Inserting {} bytes into {}.{}", 
                            transformedData.length, keyspace, table);
                
                // Simulate write latency
                Thread.sleep(3 + (int)(Math.random() * 7));
                
                // Simulate occasional failures (4% failure rate)
                if (Math.random() < 0.04) {
                    throw new RuntimeException("Simulated Cassandra write error");
                }
                
                logger.trace("Successfully inserted record {} into Cassandra", record.getId());
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Send interrupted", e);
            }
        });
    }
}
