package com.fanout.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Main configuration class for the Fan-Out Engine.
 * Loads configuration from application.yaml file.
 */
public class FanOutConfig {
    private static final Logger logger = LoggerFactory.getLogger(FanOutConfig.class);
    
    private SourceConfig source;
    private List<SinkConfig> sinks;
    private ProcessingConfig processing;
    private MonitoringConfig monitoring;
    private MemoryConfig memory;
    private PerformanceConfig performance;

    public static FanOutConfig loadFromFile(String filePath) throws IOException {
        logger.info("Loading configuration from: {}", filePath);
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        File configFile = new File(filePath);
        
        if (!configFile.exists()) {
            logger.warn("Config file not found at {}, trying classpath", filePath);
            try (InputStream is = FanOutConfig.class.getClassLoader()
                    .getResourceAsStream(filePath)) {
                if (is == null) {
                    throw new IOException("Config file not found: " + filePath);
                }
                return mapper.readValue(is, FanOutConfig.class);
            }
        }
        
        return mapper.readValue(configFile, FanOutConfig.class);
    }

    public static FanOutConfig loadDefault() throws IOException {
        return loadFromFile("application.yaml");
    }

    // Getters and setters
    public SourceConfig getSource() {
        return source;
    }

    public void setSource(SourceConfig source) {
        this.source = source;
    }

    public List<SinkConfig> getSinks() {
        return sinks;
    }

    public void setSinks(List<SinkConfig> sinks) {
        this.sinks = sinks;
    }

    public ProcessingConfig getProcessing() {
        return processing;
    }

    public void setProcessing(ProcessingConfig processing) {
        this.processing = processing;
    }

    public MonitoringConfig getMonitoring() {
        return monitoring;
    }

    public void setMonitoring(MonitoringConfig monitoring) {
        this.monitoring = monitoring;
    }

    public MemoryConfig getMemory() {
        return memory;
    }

    public void setMemory(MemoryConfig memory) {
        this.memory = memory;
    }

    public PerformanceConfig getPerformance() {
        return performance;
    }

    public void setPerformance(PerformanceConfig performance) {
        this.performance = performance;
    }

    public void validate() {
        if (source == null) {
            throw new IllegalArgumentException("Source configuration is required");
        }
        if (sinks == null || sinks.isEmpty()) {
            throw new IllegalArgumentException("At least one sink configuration is required");
        }
        
        source.validate();
        sinks.forEach(SinkConfig::validate);
        
        logger.info("Configuration validated successfully");
    }

    @Override
    public String toString() {
        return "FanOutConfig{" +
                "source=" + source +
                ", sinks=" + sinks.size() + " sinks" +
                ", processing=" + processing +
                '}';
    }
}
