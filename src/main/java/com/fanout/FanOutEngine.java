package com.fanout;

import com.fanout.config.FanOutConfig;
import com.fanout.config.SinkConfig;
import com.fanout.core.BackpressureHandler;
import com.fanout.core.DeadLetterQueue;
import com.fanout.model.DataRecord;
import com.fanout.monitoring.PerformanceMonitor;
import com.fanout.reader.FileReader;
import com.fanout.reader.FileReaderFactory;
import com.fanout.sink.DataSink;
import com.fanout.sink.SinkFactory;
import com.fanout.transformer.DataTransformer;
import com.fanout.transformer.TransformerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

/**
 * Main Fan-Out Engine class.
 * Orchestrates reading data from files and distributing to multiple sinks.
 * 
 * Features:
 * - Processes large files (100GB+) with only 512MB heap
 * - Uses Virtual Threads (Java 21) for high concurrency
 * - Rate limiting per sink
 * - Backpressure management
 * - Retry logic with exponential backoff
 * - Dead Letter Queue for failed records
 * - Real-time monitoring
 */
public class FanOutEngine {
    private static final Logger logger = LoggerFactory.getLogger(FanOutEngine.class);
    
    private final FanOutConfig config;
    private final FileReader fileReader;
    private final List<DataSink> sinks;
    private final BackpressureHandler backpressureHandler;
    private final DeadLetterQueue deadLetterQueue;
    private final PerformanceMonitor monitor;
    private final ExecutorService virtualThreadExecutor;
    private final ScheduledExecutorService scheduler;
    private final AtomicBoolean running = new AtomicBoolean(false);
    
    public FanOutEngine(FanOutConfig config) throws IOException {
        this.config = config;
        
        // Validate configuration
        config.validate();
        
        // Initialize components
        logger.info("Initializing Fan-Out Engine...");
        
        this.fileReader = FileReaderFactory.createReader(config.getSource());
        logger.info("File reader initialized: {}", config.getSource().getFilePath());
        
        this.sinks = new ArrayList<>();
        for (SinkConfig sinkConfig : config.getSinks()) {
            if (sinkConfig.isEnabled()) {
                DataSink sink = SinkFactory.createSink(sinkConfig);
                sinks.add(sink);
                logger.info("Sink initialized: {}", sinkConfig.getName());
            }
        }
        
        if (sinks.isEmpty()) {
            throw new IllegalStateException("No enabled sinks configured");
        }
        
        this.backpressureHandler = new BackpressureHandler(
            config.getProcessing().getBackpressure());
        
        this.deadLetterQueue = new DeadLetterQueue(
            config.getProcessing().getDeadLetterQueue());
        
        this.monitor = new PerformanceMonitor();
        
        // Create Virtual Thread executor
        if (config.getProcessing().getVirtualThreads().isEnabled()) {
            this.virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor();
            logger.info("Using Virtual Threads for processing");
        } else {
            this.virtualThreadExecutor = Executors.newFixedThreadPool(
                Runtime.getRuntime().availableProcessors() * 2);
            logger.info("Using traditional thread pool");
        }
        
        this.scheduler = Executors.newScheduledThreadPool(1);
        
        logger.info("Fan-Out Engine initialized successfully");
    }
    
    /**
     * Start the fan-out processing.
     */
    public void start() {
        if (!running.compareAndSet(false, true)) {
            logger.warn("Engine is already running");
            return;
        }
        
        printBanner();
        logger.info("Starting data processing...");
        
        // Start monitoring thread
        if (config.getMonitoring().isEnabled()) {
            int updateInterval = config.getMonitoring().getUpdateInterval();
            scheduler.scheduleAtFixedRate(() -> {
                monitor.printStatus(sinks, 
                                   backpressureHandler.getQueueSize(),
                                   backpressureHandler.getQueueSize() + 
                                   backpressureHandler.getRemainingCapacity());
            }, updateInterval, updateInterval, TimeUnit.SECONDS);
        }
        
        try {
            processFile();
        } catch (Exception e) {
            logger.error("Fatal error during processing", e);
        } finally {
            shutdown();
        }
    }
    
    private void processFile() {
        logger.info("Opening file: {}", config.getSource().getFilePath());
        List<Future<?>> allFutures = new ArrayList<>();
        
        try (Stream<DataRecord> recordStream = fileReader.readRecords()) {
            
            recordStream.forEach(record -> {
                System.out.println("DEBUG: Processing record: " + record.getId());
                logger.debug("Processing record: {}", record.getId());
                
                if (!running.get()) {
                    return;  // Stop processing if shutdown requested
                }
                
                // Apply backpressure if needed
                if (!backpressureHandler.offer(record)) {
                    logger.warn("Record rejected due to backpressure: {}", record.getId());
                    monitor.recordFailure();
                    return;
                }
                
                monitor.recordProcessed();
                System.out.println("DEBUG: Submitting record " + record.getId() + " for async processing");
                
                // Process record asynchronously using virtual threads - collect the future
                Future<?> future = virtualThreadExecutor.submit(() -> processRecord(record));
                allFutures.add(future);
            });
            
            logger.info("File reading completed");
            logger.info("Waiting for {} record processing tasks to complete...", allFutures.size());
            
            // Wait for all submitted futures to complete
            for (Future<?> future : allFutures) {
                try {
                    future.get(5, TimeUnit.MINUTES); // Wait for each task
                } catch (Exception e) {
                    logger.error("Error waiting for task completion", e);
                }
            }
            
            logger.info("All record processing tasks completed");
            
            // Now shutdown the executor
            virtualThreadExecutor.shutdown();
            boolean terminated = virtualThreadExecutor.awaitTermination(10, TimeUnit.SECONDS);
            
            if (!terminated) {
                logger.warn("Executor did not terminate cleanly");
                virtualThreadExecutor.shutdownNow();
            }
            
        } catch (Exception e) {
            logger.error("Error processing file", e);
        }
    }
    
    private void processRecord(DataRecord record) {
        System.out.println("DEBUG: processRecord called for record " + record.getId());
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        
        for (DataSink sink : sinks) {
            DataTransformer transformer = TransformerFactory.createTransformer(
                config.getSinks().stream()
                    .filter(s -> s.getName().equals(sink.getName()))
                    .findFirst()
                    .orElseThrow());
            
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                try {
                    byte[] transformedData = transformer.transform(record);
                    monitor.recordBytes(transformedData.length);
                    
                    sink.send(record, transformedData)
                        .handle((result, error) -> {
                            if (error == null) {
                                monitor.recordSuccess();
                            } else {
                                monitor.recordFailure();
                                deadLetterQueue.add(record, sink.getName(), error);
                                logger.error("Failed to send record {} to sink {}: {}",
                                           record.getId(), sink.getName(), error.getMessage());
                            }
                            return null;
                        })
                        .join();
                        
                } catch (Exception e) {
                    monitor.recordFailure();
                    deadLetterQueue.add(record, sink.getName(), e);
                    logger.error("Failed to process record {} for sink {}: {}",
                               record.getId(), sink.getName(), e.getMessage());
                }
            }, virtualThreadExecutor);
            
            futures.add(future);
        }
        
        // Wait for all sinks to complete for this record
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
    }
    
    private void shutdown() {
        logger.info("Shutting down Fan-Out Engine...");
        running.set(false);
        
        // Stop scheduler
        scheduler.shutdown();
        
        // Close file reader
        try {
            fileReader.close();
        } catch (IOException e) {
            logger.error("Error closing file reader", e);
        }
        
        // Close sinks
        for (DataSink sink : sinks) {
            try {
                sink.close();
            } catch (IOException e) {
                logger.error("Error closing sink: {}", sink.getName(), e);
            }
        }
        
        // Close DLQ
        try {
            deadLetterQueue.close();
        } catch (IOException e) {
            logger.error("Error closing DLQ", e);
        }
        
        // Print final statistics
        monitor.printFinalStats(sinks);
        
        if (deadLetterQueue.isEnabled()) {
            logger.info("Dead Letter Queue: {} records written to {}", 
                       deadLetterQueue.getRecordCount(), deadLetterQueue.getPath());
        }
        
        logger.info("Fan-Out Engine shutdown complete");
    }
    
    private void printBanner() {
        System.out.println("\n" + "═".repeat(80));
        System.out.println("║" + " ".repeat(20) + "High-Throughput Fan-Out Engine" + " ".repeat(29) + "║");
        System.out.println("║" + " ".repeat(30) + "Starting..." + " ".repeat(39) + "║");
        System.out.println("═".repeat(80));
        System.out.println("Configuration:");
        System.out.println("  Source: " + config.getSource().getFilePath() + 
                          " (" + config.getSource().getType() + ")");
        System.out.println("  Sinks: " + sinks.size() + " enabled");
        System.out.println("  Batch Size: " + config.getSource().getBatchSize());
        System.out.println("  Virtual Threads: " + 
                          config.getProcessing().getVirtualThreads().isEnabled());
        System.out.println("  Backpressure: " + 
                          config.getProcessing().getBackpressure().isEnabled());
        System.out.println("  Dead Letter Queue: " + 
                          config.getProcessing().getDeadLetterQueue().isEnabled());
        System.out.println("═".repeat(80) + "\n");
    }
    
    /**
     * Main entry point.
     */
    public static void main(String[] args) {
        try {
            String configFile = args.length > 0 ? args[0] : "application.yaml";
            FanOutConfig config = FanOutConfig.loadFromFile(configFile);
            
            FanOutEngine engine = new FanOutEngine(config);
            engine.start();
            
        } catch (Exception e) {
            logger.error("Failed to start Fan-Out Engine", e);
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }
}
