package com.fanout.reader;

import com.fanout.config.SourceConfig;
import com.fanout.config.SourceConfig.SourceType;

/**
 * Factory for creating file readers based on source configuration.
 */
public class FileReaderFactory {
    
    public static FileReader createReader(SourceConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("Source config cannot be null");
        }
        
        SourceType type = config.getType();
        String filePath = config.getFilePath();
        
        return switch (type) {
            case CSV -> new CsvFileReader(filePath, config.getCsvConfig());
            case JSONL -> new JsonlFileReader(filePath);
            case FIXED_WIDTH -> new FixedWidthFileReader(filePath, config.getFixedWidthConfig());
        };
    }
}
