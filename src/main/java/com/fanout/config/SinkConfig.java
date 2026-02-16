package com.fanout.config;

/**
 * Configuration for a data sink (output destination).
 */
public class SinkConfig {
    private String name;
    private boolean enabled = true;
    private SinkType type;
    private String endpoint;
    private DataFormat format;
    private int rateLimit;
    private RetryConfig retryConfig;
    private String queueName;
    private String keyspace;
    private String table;

    public enum SinkType {
        REST_API, GRPC, MESSAGE_QUEUE, WIDE_COLUMN_DB
    }

    public enum DataFormat {
        JSON, PROTOBUF, XML, AVRO
    }

    public void validate() {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("Sink name is required");
        }
        if (type == null) {
            throw new IllegalArgumentException("Sink type is required for: " + name);
        }
        if (endpoint == null || endpoint.isEmpty()) {
            throw new IllegalArgumentException("Endpoint is required for sink: " + name);
        }
        if (format == null) {
            throw new IllegalArgumentException("Data format is required for sink: " + name);
        }
        if (rateLimit <= 0) {
            throw new IllegalArgumentException("Rate limit must be positive for sink: " + name);
        }
    }

    // Getters and setters
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public SinkType getType() {
        return type;
    }

    public void setType(SinkType type) {
        this.type = type;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public DataFormat getFormat() {
        return format;
    }

    public void setFormat(DataFormat format) {
        this.format = format;
    }

    public int getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(int rateLimit) {
        this.rateLimit = rateLimit;
    }

    public RetryConfig getRetryConfig() {
        return retryConfig;
    }

    public void setRetryConfig(RetryConfig retryConfig) {
        this.retryConfig = retryConfig;
    }

    public String getQueueName() {
        return queueName;
    }

    public void setQueueName(String queueName) {
        this.queueName = queueName;
    }

    public String getKeyspace() {
        return keyspace;
    }

    public void setKeyspace(String keyspace) {
        this.keyspace = keyspace;
    }

    public String getTable() {
        return table;
    }

    public void setTable(String table) {
        this.table = table;
    }

    @Override
    public String toString() {
        return "SinkConfig{" +
                "name='" + name + '\'' +
                ", type=" + type +
                ", format=" + format +
                ", rateLimit=" + rateLimit +
                '}';
    }
}
