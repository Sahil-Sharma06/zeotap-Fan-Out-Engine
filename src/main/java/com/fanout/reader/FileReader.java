package com.fanout.reader;

import com.fanout.model.DataRecord;

import java.io.Closeable;
import java.util.stream.Stream;

/**
 * Interface for reading data from various file formats.
 * Implementations use streaming to handle large files efficiently.
 */
public interface FileReader extends Closeable {
    
    /**
     * Returns a stream of records from the file.
     * This stream should be lazy and memory-efficient.
     * 
     * @return Stream of DataRecord objects
     */
    Stream<DataRecord> readRecords();
    
    /**
     * Get the total number of records (if known).
     * Returns -1 if unknown.
     * 
     * @return Total record count or -1
     */
    long getTotalRecords();
    
    /**
     * Get the file path being read.
     * 
     * @return File path
     */
    String getFilePath();
}
