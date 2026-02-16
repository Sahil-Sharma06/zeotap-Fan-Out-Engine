package com.fanout.reader;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanout.model.DataRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

/**
 * Memory-efficient JSONL (JSON Lines) file reader.
 * Each line is a separate JSON object.
 */
public class JsonlFileReader implements FileReader {
    private static final Logger logger = LoggerFactory.getLogger(JsonlFileReader.class);
    
    private final String filePath;
    private final ObjectMapper objectMapper;
    private BufferedReader reader;
    
    public JsonlFileReader(String filePath) {
        this.filePath = filePath;
        this.objectMapper = new ObjectMapper();
        
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("File not found: " + filePath);
        }
        
        logger.info("Initialized JSONL reader for: {}", filePath);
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
            throw new RuntimeException("Failed to read JSONL file: " + filePath, e);
        }
    }
    
    @SuppressWarnings("unchecked")
    private DataRecord parseLine(String line, long lineNumber) {
        try {
            Map<String, Object> data = objectMapper.readValue(line, Map.class);
            return new DataRecord(data, filePath, lineNumber);
        } catch (Exception e) {
            logger.error("Failed to parse JSON at line {}: {}", lineNumber, line, e);
            throw new RuntimeException("Invalid JSON at line " + lineNumber, e);
        }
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
