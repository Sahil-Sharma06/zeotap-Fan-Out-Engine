package com.fanout.transformer;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fanout.model.DataRecord;

import java.util.HashMap;
import java.util.Map;

/**
 * Transforms DataRecords to XML format.
 */
public class XmlTransformer implements DataTransformer {
    
    private final XmlMapper xmlMapper;
    
    public XmlTransformer() {
        this.xmlMapper = new XmlMapper();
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
            
            return xmlMapper.writeValueAsBytes(output);
        } catch (Exception e) {
            throw new TransformationException("Failed to transform to XML", e);
        }
    }
    
    @Override
    public String getFormat() {
        return "XML";
    }
    
    @Override
    public String getContentType() {
        return "application/xml";
    }
}
