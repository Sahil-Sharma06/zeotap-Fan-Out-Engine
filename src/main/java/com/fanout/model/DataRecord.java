package com.fanout.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Represents a single data record flowing through the fan-out engine.
 * This is the internal representation used between reader and transformers.
 */
public class DataRecord {
    private final String id;
    private final Map<String, Object> data;
    private final Instant timestamp;
    private final String sourceFile;
    private final long recordNumber;

    public DataRecord(Map<String, Object> data, String sourceFile, long recordNumber) {
        this.id = UUID.randomUUID().toString();
        this.data = data;
        this.timestamp = Instant.now();
        this.sourceFile = sourceFile;
        this.recordNumber = recordNumber;
    }

    public DataRecord(String id, Map<String, Object> data, Instant timestamp, 
                      String sourceFile, long recordNumber) {
        this.id = id;
        this.data = data;
        this.timestamp = timestamp;
        this.sourceFile = sourceFile;
        this.recordNumber = recordNumber;
    }

    public String getId() {
        return id;
    }

    public Map<String, Object> getData() {
        return data;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getSourceFile() {
        return sourceFile;
    }

    public long getRecordNumber() {
        return recordNumber;
    }

    @Override
    public String toString() {
        return "DataRecord{" +
                "id='" + id + '\'' +
                ", recordNumber=" + recordNumber +
                ", timestamp=" + timestamp +
                ", data=" + data +
                '}';
    }
}
