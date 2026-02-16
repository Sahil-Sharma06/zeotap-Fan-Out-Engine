package com.fanout.transformer;

import com.fanout.model.DataRecord;
import com.google.protobuf.ByteString;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.JsonFormat;

import java.util.HashMap;
import java.util.Map;

/**
 * Transforms DataRecords to Protocol Buffer format.
 * Uses dynamic message creation for flexibility.
 */
public class ProtobufTransformer implements DataTransformer {
    
    public ProtobufTransformer() {
    }
    
    @Override
    public byte[] transform(DataRecord record) throws TransformationException {
        try {
            // Create a simple protobuf-compatible structure
            // In a real implementation, you would use compiled .proto files
            Map<String, Object> protoData = new HashMap<>();
            protoData.put("id", record.getId());
            protoData.put("timestamp", record.getTimestamp().toString());
            protoData.put("source", record.getSourceFile());
            protoData.put("record_number", record.getRecordNumber());
            protoData.put("data", record.getData());
            
            // Convert to JSON first (protobuf wire format requires schema)
            // In production, use actual .proto schema compilation
            String jsonString = JsonFormat.printer().print(
                com.google.protobuf.Struct.newBuilder()
                    .putAllFields(convertToProtoFields(protoData))
                    .build()
            );
            
            return jsonString.getBytes();
            
        } catch (Exception e) {
            throw new TransformationException("Failed to transform to Protobuf", e);
        }
    }
    
    private Map<String, com.google.protobuf.Value> convertToProtoFields(Map<String, Object> data) {
        Map<String, com.google.protobuf.Value> fields = new HashMap<>();
        
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            com.google.protobuf.Value.Builder valueBuilder = com.google.protobuf.Value.newBuilder();
            
            Object value = entry.getValue();
            if (value instanceof String) {
                valueBuilder.setStringValue((String) value);
            } else if (value instanceof Number) {
                valueBuilder.setNumberValue(((Number) value).doubleValue());
            } else if (value instanceof Boolean) {
                valueBuilder.setBoolValue((Boolean) value);
            } else if (value instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> mapValue = (Map<String, Object>) value;
                valueBuilder.setStructValue(
                    com.google.protobuf.Struct.newBuilder()
                        .putAllFields(convertToProtoFields(mapValue))
                        .build()
                );
            } else if (value != null) {
                valueBuilder.setStringValue(value.toString());
            } else {
                valueBuilder.setNullValue(com.google.protobuf.NullValue.NULL_VALUE);
            }
            
            fields.put(entry.getKey(), valueBuilder.build());
        }
        
        return fields;
    }
    
    @Override
    public String getFormat() {
        return "PROTOBUF";
    }
    
    @Override
    public String getContentType() {
        return "application/x-protobuf";
    }
}
