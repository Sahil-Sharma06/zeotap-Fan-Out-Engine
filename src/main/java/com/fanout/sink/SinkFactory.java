package com.fanout.sink;

import com.fanout.config.SinkConfig;
import com.fanout.transformer.DataTransformer;
import com.fanout.transformer.TransformerFactory;

/**
 * Factory for creating data sinks based on configuration.
 */
public class SinkFactory {
    
    public static DataSink createSink(SinkConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("Sink config cannot be null");
        }
        
        DataTransformer transformer = TransformerFactory.createTransformer(config);
        
        return switch (config.getType()) {
            case REST_API -> new RestApiSink(config, transformer);
            case GRPC -> new GrpcSink(config, transformer);
            case MESSAGE_QUEUE -> new MessageQueueSink(config, transformer);
            case WIDE_COLUMN_DB -> new WideColumnDbSink(config, transformer);
        };
    }
}
