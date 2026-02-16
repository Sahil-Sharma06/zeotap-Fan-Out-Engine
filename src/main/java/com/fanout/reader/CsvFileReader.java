package com.fanout.reader;

import com.fanout.config.CsvConfig;
import com.fanout.model.DataRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

/**
 * Memory-efficient CSV file reader using Java NIO and streaming.
 * Processes files line-by-line without loading entire file into memory.
 */
public class CsvFileReader implements FileReader {
    private static final Logger logger = LoggerFactory.getLogger(CsvFileReader.class);
    
    private final String filePath;
    private final CsvConfig config;
    private final String[] headers;
    private BufferedReader reader;
    
    public CsvFileReader(String filePath, CsvConfig config) {
        this.filePath = filePath;
        this.config = config != null ? config : new CsvConfig();
        
        try {
            Path path = Paths.get(filePath);
            if (!Files.exists(path)) {
                throw new IllegalArgumentException("File not found: " + filePath);
            }
            
            // Read headers if configured
            if (this.config.isHasHeader()) {
                try (BufferedReader headerReader = Files.newBufferedReader(path)) {
                    String headerLine = headerReader.readLine();
                    if (headerLine != null) {
                        this.headers = headerLine.split(this.config.getDelimiter());
                    } else {
                        this.headers = new String[0];
                    }
                }
            } else {
                this.headers = new String[0];
            }
            
            logger.info("Initialized CSV reader for: {} (has headers: {})", 
                       filePath, this.config.isHasHeader());
            
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize CSV reader for: " + filePath, e);
        }
    }
    
    @Override
    public Stream<DataRecord> readRecords() {
        try {
            Path path = Paths.get(filePath);
            reader = Files.newBufferedReader(path);
            
            Stream<String> lines = reader.lines();
            
            // Skip header if present
            if (config.isHasHeader()) {
                lines = lines.skip(1);
            }
            
            AtomicLong lineNumber = new AtomicLong(config.isHasHeader() ? 2 : 1);
            
            return lines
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
            throw new RuntimeException("Failed to read CSV file: " + filePath, e);
        }
    }
    
    private DataRecord parseLine(String line, long lineNumber) {
        String[] values = line.split(config.getDelimiter(), -1);
        Map<String, Object> data = new HashMap<>();
        
        if (headers.length > 0) {
            // Use headers as keys
            for (int i = 0; i < Math.min(headers.length, values.length); i++) {
                data.put(headers[i].trim(), values[i].trim());
            }
        } else {
            // Use column indices as keys
            for (int i = 0; i < values.length; i++) {
                data.put("column_" + i, values[i].trim());
            }
        }
        
        return new DataRecord(data, filePath, lineNumber);
    }
    
    @Override
    public long getTotalRecords() {
        // Would require reading entire file - return -1 for streaming
        return -1;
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
