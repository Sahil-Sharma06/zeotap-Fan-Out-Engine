package com.fanout.transformer;

import com.fanout.model.DataRecord;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericDatumWriter;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.EncoderFactory;

import java.io.ByteArrayOutputStream;
import java.util.Map;

/**
 * Transforms DataRecords to Apache Avro format.
 * Uses a generic schema for flexibility.
 */
public class AvroTransformer implements DataTransformer {
    
    private static final String SCHEMA_JSON = """
        {
            "type": "record",
            "name": "DataRecord",
            "namespace": "com.fanout.avro",
            "fields": [
                {"name": "id", "type": "string"},
                {"name": "timestamp", "type": "string"},
                {"name": "source", "type": "string"},
                {"name": "recordNumber", "type": "long"},
                {"name": "data", "type": {"type": "map", "values": "string"}}
            ]
        }
        """;
    
    private final Schema schema;
    private final GenericDatumWriter<GenericRecord> datumWriter;
    
    public AvroTransformer() {
        this.schema = new Schema.Parser().parse(SCHEMA_JSON);
        this.datumWriter = new GenericDatumWriter<>(schema);
    }
    
    @Override
    public byte[] transform(DataRecord record) throws TransformationException {
        try {
            GenericRecord avroRecord = new GenericData.Record(schema);
            avroRecord.put("id", record.getId());
            avroRecord.put("timestamp", record.getTimestamp().toString());
            avroRecord.put("source", record.getSourceFile());
            avroRecord.put("recordNumber", record.getRecordNumber());
            
            // Convert data map to string map for Avro
            Map<String, String> stringData = new java.util.HashMap<>();
            for (Map.Entry<String, Object> entry : record.getData().entrySet()) {
                stringData.put(entry.getKey(), 
                              entry.getValue() != null ? entry.getValue().toString() : "");
            }
            avroRecord.put("data", stringData);
            
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            BinaryEncoder encoder = EncoderFactory.get().binaryEncoder(outputStream, null);
            datumWriter.write(avroRecord, encoder);
            encoder.flush();
            
            return outputStream.toByteArray();
            
        } catch (Exception e) {
            throw new TransformationException("Failed to transform to Avro", e);
        }
    }
    
    @Override
    public String getFormat() {
        return "AVRO";
    }
    
    @Override
    public String getContentType() {
        return "application/avro";
    }
}
