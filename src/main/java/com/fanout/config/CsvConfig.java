package com.fanout.config;

/**
 * CSV-specific configuration.
 */
public class CsvConfig {
    private String delimiter = ",";
    private boolean hasHeader = true;

    public String getDelimiter() {
        return delimiter;
    }

    public void setDelimiter(String delimiter) {
        this.delimiter = delimiter;
    }

    public boolean isHasHeader() {
        return hasHeader;
    }

    public void setHasHeader(boolean hasHeader) {
        this.hasHeader = hasHeader;
    }
}
