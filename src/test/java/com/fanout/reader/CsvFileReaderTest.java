package com.fanout.reader;

import com.fanout.config.CsvConfig;
import com.fanout.model.DataRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CsvFileReader.
 */
class CsvFileReaderTest {
    
    @TempDir
    Path tempDir;
    
    @Test
    void testReadCsvWithHeader() throws IOException {
        // Create test CSV file
        Path csvFile = tempDir.resolve("test.csv");
        String csvContent = """
            id,name,email
            1,John Doe,john@example.com
            2,Jane Smith,jane@example.com
            """;
        Files.writeString(csvFile, csvContent);
        
        // Test reading
        CsvConfig config = new CsvConfig();
        config.setHasHeader(true);
        config.setDelimiter(",");
        
        CsvFileReader reader = new CsvFileReader(csvFile.toString(), config);
        List<DataRecord> records = reader.readRecords().collect(Collectors.toList());
        
        assertEquals(2, records.size());
        
        DataRecord first = records.get(0);
        assertEquals("John Doe", first.getData().get("name"));
        assertEquals("john@example.com", first.getData().get("email"));
        
        reader.close();
    }
    
    @Test
    void testReadCsvWithoutHeader() throws IOException {
        Path csvFile = tempDir.resolve("test-no-header.csv");
        String csvContent = """
            1,John Doe,john@example.com
            2,Jane Smith,jane@example.com
            """;
        Files.writeString(csvFile, csvContent);
        
        CsvConfig config = new CsvConfig();
        config.setHasHeader(false);
        
        CsvFileReader reader = new CsvFileReader(csvFile.toString(), config);
        List<DataRecord> records = reader.readRecords().collect(Collectors.toList());
        
        assertEquals(2, records.size());
        
        DataRecord first = records.get(0);
        assertTrue(first.getData().containsKey("column_0"));
        assertTrue(first.getData().containsKey("column_1"));
        
        reader.close();
    }
    
    @Test
    void testFileNotFound() {
        CsvConfig config = new CsvConfig();
        
        assertThrows(IllegalArgumentException.class, () -> {
            new CsvFileReader("nonexistent.csv", config);
        });
    }
    
    @Test
    void testGetFilePath() throws IOException {
        Path csvFile = tempDir.resolve("test.csv");
        Files.writeString(csvFile, "id,name\n1,John\n");
        
        CsvFileReader reader = new CsvFileReader(csvFile.toString(), new CsvConfig());
        
        assertEquals(csvFile.toString(), reader.getFilePath());
        
        reader.close();
    }
}
