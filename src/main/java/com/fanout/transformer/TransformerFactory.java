package com.fanout.transformer;

import com.fanout.config.SinkConfig;

/**
 * Factory for creating data transformers based on sink configuration.
 * Implements Factory pattern for transformer creation.
 */
public class TransformerFactory {
    
    public static DataTransformer createTransformer(SinkConfig sinkConfig) {
        if (sinkConfig == null || sinkConfig.getFormat() == null) {
            throw new IllegalArgumentException("Sink config and format are required");
        }
        
        return switch (sinkConfig.getFormat()) {
            case JSON -> new JsonTransformer();
            case PROTOBUF -> new ProtobufTransformer();
            case XML -> new XmlTransformer();
            case AVRO -> new AvroTransformer();
        };
    }
}
