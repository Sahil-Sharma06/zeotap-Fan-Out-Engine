package com.fanout.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fanout.config.ProcessingConfig;
import com.fanout.model.DataRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Dead Letter Queue for storing failed records.
 * Records that fail after all retries are written here.
 */
public class DeadLetterQueue {
    private static final Logger logger = LoggerFactory.getLogger(DeadLetterQueue.class);
    
    private final String path;
    private final int maxSize;
    private final boolean enabled;
    private final ObjectMapper objectMapper;
    private final AtomicLong recordCount = new AtomicLong(0);
    private BufferedWriter writer;
    
    public DeadLetterQueue(ProcessingConfig.DeadLetterQueueConfig config) throws IOException {
        this.enabled = config.isEnabled();
        this.path = config.getPath();
        this.maxSize = config.getMaxSize();
        
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        
        if (enabled) {
            Path dlqPath = Paths.get(path);
            Files.createDirectories(dlqPath.getParent());
            
            this.writer = Files.newBufferedWriter(dlqPath, 
                StandardOpenOption.CREATE, 
                StandardOpenOption.APPEND);
            
            logger.info("Dead Letter Queue initialized: path={}, maxSize={}", path, maxSize);
        }
    }
    
    /**
     * Add a failed record to the DLQ.
     */
    public synchronized void add(DataRecord record, String sinkName, Throwable error) {
        if (!enabled) {
            return;
        }
        
        if (recordCount.get() >= maxSize) {
            logger.error("DLQ is full ({} records), cannot add more", maxSize);
            return;
        }
        
        try {
            Map<String, Object> dlqEntry = new HashMap<>();
            dlqEntry.put("recordId", record.getId());
            dlqEntry.put("recordNumber", record.getRecordNumber());
            dlqEntry.put("sourceFile", record.getSourceFile());
            dlqEntry.put("timestamp", record.getTimestamp().toString());
            dlqEntry.put("failedSink", sinkName);
            dlqEntry.put("error", error.getMessage());
            dlqEntry.put("data", record.getData());
            
            String json = objectMapper.writeValueAsString(dlqEntry);
            writer.write(json);
            writer.newLine();
            writer.flush();
            
            recordCount.incrementAndGet();
            logger.debug("Added record {} to DLQ (total: {})", record.getId(), recordCount.get());
            
        } catch (IOException e) {
            logger.error("Failed to write to DLQ", e);
        }
    }
    
    /**
     * Get the number of records in the DLQ.
     */
    public long getRecordCount() {
        return recordCount.get();
    }
    
    /**
     * Get the DLQ file path.
     */
    public String getPath() {
        return path;
    }
    
    /**
     * Check if DLQ is enabled.
     */
    public boolean isEnabled() {
        return enabled;
    }
    
    /**
     * Close the DLQ writer.
     */
    public void close() throws IOException {
        if (writer != null) {
            writer.close();
            logger.info("Dead Letter Queue closed: {} records written", recordCount.get());
        }
    }
}
