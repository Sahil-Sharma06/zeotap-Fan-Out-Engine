package com.fanout.config;

/**
 * Configuration for the data source (input file).
 */
public class SourceConfig {
    private SourceType type;
    private String filePath;
    private int batchSize = 1000;
    private CsvConfig csvConfig;
    private FixedWidthConfig fixedWidthConfig;

    public enum SourceType {
        CSV, JSONL, FIXED_WIDTH
    }

    public void validate() {
        if (type == null) {
            throw new IllegalArgumentException("Source type is required");
        }
        if (filePath == null || filePath.isEmpty()) {
            throw new IllegalArgumentException("File path is required");
        }
        if (batchSize <= 0) {
            throw new IllegalArgumentException("Batch size must be positive");
        }
    }

    // Getters and setters
    public SourceType getType() {
        return type;
    }

    public void setType(SourceType type) {
        this.type = type;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public CsvConfig getCsvConfig() {
        return csvConfig;
    }

    public void setCsvConfig(CsvConfig csvConfig) {
        this.csvConfig = csvConfig;
    }

    public FixedWidthConfig getFixedWidthConfig() {
        return fixedWidthConfig;
    }

    public void setFixedWidthConfig(FixedWidthConfig fixedWidthConfig) {
        this.fixedWidthConfig = fixedWidthConfig;
    }

    @Override
    public String toString() {
        return "SourceConfig{" +
                "type=" + type +
                ", filePath='" + filePath + '\'' +
                ", batchSize=" + batchSize +
                '}';
    }
}
