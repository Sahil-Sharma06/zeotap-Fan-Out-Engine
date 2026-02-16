package com.fanout.config;

/**
 * Memory configuration.
 */
public class MemoryConfig {
    private String heapSize = "512m";
    private boolean gcLogging = false;

    public String getHeapSize() {
        return heapSize;
    }

    public void setHeapSize(String heapSize) {
        this.heapSize = heapSize;
    }

    public boolean isGcLogging() {
        return gcLogging;
    }

    public void setGcLogging(boolean gcLogging) {
        this.gcLogging = gcLogging;
    }
}
