package com.fanout.transformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fanout.model.DataRecord;

import java.util.HashMap;
import java.util.Map;

/**
 * Transforms DataRecords to JSON format.
 */
public class JsonTransformer implements DataTransformer {
    
    private final ObjectMapper objectMapper;
    
    public JsonTransformer() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }
    
    @Override
    public byte[] transform(DataRecord record) throws TransformationException {
        try {
            Map<String, Object> output = new HashMap<>();
            output.put("id", record.getId());
            output.put("timestamp", record.getTimestamp().toString());
            output.put("source", record.getSourceFile());
            output.put("recordNumber", record.getRecordNumber());
            output.put("data", record.getData());
            
            return objectMapper.writeValueAsBytes(output);
        } catch (Exception e) {
            throw new TransformationException("Failed to transform to JSON", e);
        }
    }
    
    @Override
    public String getFormat() {
        return "JSON";
    }
    
    @Override
    public String getContentType() {
        return "application/json";
    }
}
