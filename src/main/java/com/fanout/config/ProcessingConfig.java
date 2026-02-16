package com.fanout.config;

/**
 * Processing configuration for thread management and backpressure.
 */
public class ProcessingConfig {
    private VirtualThreadConfig virtualThreads;
    private BackpressureConfig backpressure;
    private DeadLetterQueueConfig deadLetterQueue;

    public static class VirtualThreadConfig {
        private boolean enabled = true;
        private int maxConcurrentTasks = 10000;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getMaxConcurrentTasks() {
            return maxConcurrentTasks;
        }

        public void setMaxConcurrentTasks(int maxConcurrentTasks) {
            this.maxConcurrentTasks = maxConcurrentTasks;
        }
    }

    public static class BackpressureConfig {
        private boolean enabled = true;
        private int maxQueueSize = 10000;
        private long blockingTimeout = 5000;  // milliseconds

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getMaxQueueSize() {
            return maxQueueSize;
        }

        public void setMaxQueueSize(int maxQueueSize) {
            this.maxQueueSize = maxQueueSize;
        }

        public long getBlockingTimeout() {
            return blockingTimeout;
        }

        public void setBlockingTimeout(long blockingTimeout) {
            this.blockingTimeout = blockingTimeout;
        }
    }

    public static class DeadLetterQueueConfig {
        private boolean enabled = true;
        private String path = "dlq/failed-records.jsonl";
        private int maxSize = 100000;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public int getMaxSize() {
            return maxSize;
        }

        public void setMaxSize(int maxSize) {
            this.maxSize = maxSize;
        }
    }

    // Getters and setters
    public VirtualThreadConfig getVirtualThreads() {
        return virtualThreads;
    }

    public void setVirtualThreads(VirtualThreadConfig virtualThreads) {
        this.virtualThreads = virtualThreads;
    }

    public BackpressureConfig getBackpressure() {
        return backpressure;
    }

    public void setBackpressure(BackpressureConfig backpressure) {
        this.backpressure = backpressure;
    }

    public DeadLetterQueueConfig getDeadLetterQueue() {
        return deadLetterQueue;
    }

    public void setDeadLetterQueue(DeadLetterQueueConfig deadLetterQueue) {
        this.deadLetterQueue = deadLetterQueue;
    }
}
