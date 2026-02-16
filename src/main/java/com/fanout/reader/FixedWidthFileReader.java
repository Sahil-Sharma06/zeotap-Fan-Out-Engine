package com.fanout.reader;

import com.fanout.config.FixedWidthConfig;
import com.fanout.model.DataRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

/**
 * Memory-efficient Fixed-Width file reader.
 * Parses records based on configured field widths.
 */
public class FixedWidthFileReader implements FileReader {
    private static final Logger logger = LoggerFactory.getLogger(FixedWidthFileReader.class);
    
    private final String filePath;
    private final FixedWidthConfig config;
    private BufferedReader reader;
    
    public FixedWidthFileReader(String filePath, FixedWidthConfig config) {
        this.filePath = filePath;
        this.config = config;
        
        if (config == null || config.getFieldLengths() == null || config.getFieldLengths().isEmpty()) {
            throw new IllegalArgumentException("Field lengths configuration is required");
        }
        
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("File not found: " + filePath);
        }
        
        logger.info("Initialized Fixed-Width reader for: {} ({} fields)", 
                   filePath, config.getFieldLengths().size());
    }
    
    @Override
    public Stream<DataRecord> readRecords() {
        try {
            Path path = Paths.get(filePath);
            reader = Files.newBufferedReader(path);
            
            AtomicLong lineNumber = new AtomicLong(1);
            
            return reader.lines()
                .filter(line -> !line.trim().isEmpty())
                .map(line -> parseLine(line, lineNumber.getAndIncrement()))
                .onClose(() -> {
                    try {
                        if (reader != null) {
                            reader.close();
                        }
                    } catch (IOException e) {
                        logger.error("Error closing reader", e);
                    }
                });
                
        } catch (IOException e) {
            throw new RuntimeException("Failed to read Fixed-Width file: " + filePath, e);
        }
    }
    
    private DataRecord parseLine(String line, long lineNumber) {
        Map<String, Object> data = new HashMap<>();
        List<Integer> fieldLengths = config.getFieldLengths();
        List<String> fieldNames = config.getFieldNames();
        
        int position = 0;
        for (int i = 0; i < fieldLengths.size(); i++) {
            int length = fieldLengths.get(i);
            
            if (position + length > line.length()) {
                // Line is shorter than expected
                logger.warn("Line {} is shorter than expected field configuration", lineNumber);
                break;
            }
            
            String value = line.substring(position, position + length).trim();
            String fieldName;
            
            if (fieldNames != null && i < fieldNames.size()) {
                fieldName = fieldNames.get(i);
            } else {
                fieldName = "field_" + i;
            }
            
            data.put(fieldName, value);
            position += length;
        }
        
        return new DataRecord(data, filePath, lineNumber);
    }
    
    @Override
    public long getTotalRecords() {
        return -1;  // Streaming, count unknown
    }
    
    @Override
    public String getFilePath() {
        return filePath;
    }
    
    @Override
    public void close() throws IOException {
        if (reader != null) {
            reader.close();
        }
    }
}
