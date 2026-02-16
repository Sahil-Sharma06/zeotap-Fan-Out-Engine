package com.fanout.transformer;

import com.fanout.model.DataRecord;

/**
 * Interface for transforming data records to different formats.
 * Uses Strategy pattern for flexible format conversion.
 */
public interface DataTransformer {
    
    /**
     * Transform a DataRecord to a specific format (bytes).
     * 
     * @param record The record to transform
     * @return Transformed data as byte array
     * @throws TransformationException if transformation fails
     */
    byte[] transform(DataRecord record) throws TransformationException;
    
    /**
     * Get the format this transformer produces.
     * 
     * @return Format name (JSON, XML, PROTOBUF, AVRO)
     */
    String getFormat();
    
    /**
     * Get the content type for this format.
     * 
     * @return Content type string
     */
    String getContentType();
}
