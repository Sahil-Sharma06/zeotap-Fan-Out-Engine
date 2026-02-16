package com.fanout.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for configuration classes.
 */
class ConfigTest {
    
    @Test
    void testSourceConfigValidation() {
        SourceConfig config = new SourceConfig();
        
        // Should fail without type
        assertThrows(IllegalArgumentException.class, config::validate);
        
        config.setType(SourceConfig.SourceType.CSV);
        
        // Should fail without path
        assertThrows(IllegalArgumentException.class, config::validate);
        
        config.setFilePath("test.csv");
        
        // Should pass now
        assertDoesNotThrow(config::validate);
    }
    
    @Test
    void testSinkConfigValidation() {
        SinkConfig config = new SinkConfig();
        
        // Should fail without name
        assertThrows(IllegalArgumentException.class, config::validate);
        
        config.setName("test-sink");
        config.setType(SinkConfig.SinkType.REST_API);
        config.setEndpoint("http://localhost:8080");
        config.setFormat(SinkConfig.DataFormat.JSON);
        config.setRateLimit(100);
        
        // Should pass now
        assertDoesNotThrow(config::validate);
    }
    
    @Test
    void testRetryConfig() {
        RetryConfig config = new RetryConfig();
        
        assertEquals(3, config.getMaxRetries());
        assertEquals(1000, config.getInitialDelay());
        assertEquals(30000, config.getMaxDelay());
        assertEquals(2.0, config.getBackoffMultiplier());
    }
}
