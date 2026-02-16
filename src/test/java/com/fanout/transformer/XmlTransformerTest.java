package com.fanout.transformer;

import com.fanout.model.DataRecord;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for XmlTransformer.
 */
class XmlTransformerTest {
    
    @Test
    void testXmlTransformation() throws TransformationException {
        Map<String, Object> data = new HashMap<>();
        data.put("name", "Jane Smith");
        data.put("email", "jane.smith@example.com");
        
        DataRecord record = new DataRecord(data, "test.csv", 2);
        XmlTransformer transformer = new XmlTransformer();
        
        byte[] result = transformer.transform(record);
        
        assertNotNull(result);
        assertTrue(result.length > 0);
        
        String xml = new String(result);
        assertTrue(xml.contains("Jane Smith"));
        assertTrue(xml.contains("jane.smith@example.com"));
    }
    
    @Test
    void testGetFormat() {
        XmlTransformer transformer = new XmlTransformer();
        assertEquals("XML", transformer.getFormat());
    }
    
    @Test
    void testGetContentType() {
        XmlTransformer transformer = new XmlTransformer();
        assertEquals("application/xml", transformer.getContentType());
    }
}
