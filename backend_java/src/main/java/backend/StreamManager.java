package backend;

import java.io.IOException;
import java.util.List;

import errors.DeadLetterHandler;
import errors.ErrorHandler;
import errors.RetryManager;
import output.StreamOutput;
import partitioning.PartitionManager;
import shared.Event;
import shared.StreamConfiguration;
import state.CheckpointManager;
import state.StreamState;
import streaming.EventConsumer;
import streaming.EventIngestion;
import streaming.StreamProcessor;

/**
 * Owns stream lifecycle and pipeline orchestration.
 */
public class StreamManager {
    private final StreamConfiguration config;
    private final PartitionManager partitionManager;
    private final DeadLetterHandler deadLetterHandler;
    private final RetryManager retryManager;
    private final ErrorHandler errorHandler;
    private final EventIngestion ingestion;
    private final EventConsumer consumer;
    private final StreamState streamState;
    private final CheckpointManager checkpointManager;
    private final StreamOutput streamOutput;
    private final StreamProcessor processor;
    private final EventManager eventManager;
    private final StreamingMetrics metrics = new StreamingMetrics();
    private volatile boolean running;
    private long startedAt;

    public StreamManager(StreamConfiguration config) {
        this.config = config;
        this.partitionManager = new PartitionManager(config.getPartitionCount());
        this.deadLetterHandler = new DeadLetterHandler();
        this.retryManager = new RetryManager(config.getMaxRetries());
        this.errorHandler = new ErrorHandler(retryManager, deadLetterHandler);
        this.ingestion = new EventIngestion(partitionManager, deadLetterHandler);
        this.consumer = new EventConsumer(partitionManager);
        this.streamState = new StreamState();
        this.checkpointManager = new CheckpointManager(config.getCheckpointDir());
        this.streamOutput = new StreamOutput();
        this.processor = new StreamProcessor(config, streamState, checkpointManager, streamOutput, errorHandler);
        this.eventManager = new EventManager(ingestion, deadLetterHandler);
    }

    public synchronized void start() throws IOException {
        checkpointManager.restore(streamState);
        running = true;
        startedAt = System.currentTimeMillis();
    }

    public synchronized void stop() {
        running = false;
    }

    public synchronized int runSamplePipeline(String samplePath) throws IOException {
        if (!running) {
            start();
        }
        List<Event> events = eventManager.loadSampleEvents(samplePath);
        int accepted = eventManager.ingestAll(events);
        List<Event> consumed = consumer.consumeAll();
        processor.process(consumed);
        refreshMetrics();
        return accepted;
    }

    public void refreshMetrics() {
        long elapsedMs = Math.max(1L, System.currentTimeMillis() - Math.max(startedAt, 1L));
        metrics.setEventsReceived(ingestion.getReceived());
        metrics.setEventsProcessed(processor.getProcessed());
        metrics.setEventsFailed(processor.getFailed());
        metrics.setFilteredEvents(processor.getFiltered());
        metrics.setAggregatedEvents(processor.getAggregator().totalCount());
        metrics.setWindowCount(processor.getWindowProcessor().windowCount());
        metrics.setRetryCount(retryManager.getRetryCount());
        metrics.setDeadLetterCount(deadLetterHandler.count());
        metrics.setProcessingRate(processor.getProcessed() * 1000.0 / elapsedMs);
    }

    public boolean isRunning() {
        return running;
    }

    public StreamConfiguration getConfig() {
        return config;
    }

    public PartitionManager getPartitionManager() {
        return partitionManager;
    }

    public StreamProcessor getProcessor() {
        return processor;
    }

    public StreamState getStreamState() {
        return streamState;
    }

    public CheckpointManager getCheckpointManager() {
        return checkpointManager;
    }

    public StreamOutput getStreamOutput() {
        return streamOutput;
    }

    public EventManager getEventManager() {
        return eventManager;
    }

    public StreamingMetrics getMetrics() {
        refreshMetrics();
        return metrics;
    }

    public ErrorHandler getErrorHandler() {
        return errorHandler;
    }

    public EventConsumer getConsumer() {
        return consumer;
    }
}
