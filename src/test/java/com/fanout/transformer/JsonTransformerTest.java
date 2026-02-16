package com.fanout.transformer;

import com.fanout.model.DataRecord;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for JsonTransformer.
 */
class JsonTransformerTest {
    
    @Test
    void testJsonTransformation() throws TransformationException {
        // Arrange
        Map<String, Object> data = new HashMap<>();
        data.put("name", "John Doe");
        data.put("email", "john.doe@example.com");
        data.put("amount", 1234.56);
        
        DataRecord record = new DataRecord(data, "test.csv", 1);
        JsonTransformer transformer = new JsonTransformer();
        
        // Act
        byte[] result = transformer.transform(record);
        
        // Assert
        assertNotNull(result);
        assertTrue(result.length > 0);
        
        String json = new String(result);
        assertTrue(json.contains("John Doe"));
        assertTrue(json.contains("john.doe@example.com"));
        assertTrue(json.contains("1234.56"));
    }
    
    @Test
    void testGetFormat() {
        JsonTransformer transformer = new JsonTransformer();
        assertEquals("JSON", transformer.getFormat());
    }
    
    @Test
    void testGetContentType() {
        JsonTransformer transformer = new JsonTransformer();
        assertEquals("application/json", transformer.getContentType());
    }
    
    @Test
    void testEmptyDataMap() throws TransformationException {
        DataRecord record = new DataRecord(new HashMap<>(), "test.csv", 1);
        JsonTransformer transformer = new JsonTransformer();
        
        byte[] result = transformer.transform(record);
        
        assertNotNull(result);
        assertTrue(result.length > 0);
    }
}
