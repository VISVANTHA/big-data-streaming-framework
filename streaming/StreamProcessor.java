package streaming;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import errors.ErrorHandler;
import output.StreamOutput;
import shared.Event;
import shared.ProcessingResult;
import shared.StreamConfiguration;
import state.CheckpointManager;
import state.StreamState;

/**
 * Orchestrates filter -> transform -> aggregate -> window -> state -> output.
 */
public class StreamProcessor {
    private final EventFilter filter;
    private final EventTransformer transformer;
    private final StreamAggregator aggregator;
    private final WindowProcessor windowProcessor;
    private final StreamState streamState;
    private final CheckpointManager checkpointManager;
    private final StreamOutput streamOutput;
    private final ErrorHandler errorHandler;
    private final AtomicLong filtered = new AtomicLong(0L);
    private final AtomicLong processed = new AtomicLong(0L);
    private final AtomicLong failed = new AtomicLong(0L);
    private final AtomicBoolean forceFailOnce = new AtomicBoolean(false);
    private final AtomicBoolean forcePermanentFail = new AtomicBoolean(false);
    private volatile String lastProcessedEventId;

    public StreamProcessor(StreamConfiguration config,
                           StreamState streamState,
                           CheckpointManager checkpointManager,
                           StreamOutput streamOutput,
                           ErrorHandler errorHandler) {
        this.filter = new EventFilter(config.getFilterType());
        this.transformer = new EventTransformer();
        this.aggregator = new StreamAggregator();
        this.windowProcessor = new WindowProcessor(config.getWindowSizeMs());
        this.streamState = streamState;
        this.checkpointManager = checkpointManager;
        this.streamOutput = streamOutput;
        this.errorHandler = errorHandler;
    }

    public void process(List<Event> events) {
        long sequenceBase = streamState.getLastSequence();
        for (int i = 0; i < events.size(); i++) {
            final Event event = events.get(i);
            final long sequence = sequenceBase + i + 1;
            boolean success = errorHandler.handleWithRetry(event, new ErrorHandler.ProcessingAction() {
                public void execute(Event current) {
                    if (forcePermanentFail.get()) {
                        throw new RuntimeException("forced permanent failure");
                    }
                    if (forceFailOnce.compareAndSet(true, false)) {
                        throw new RuntimeException("forced transient failure");
                    }
                    processOne(current, sequence);
                }
            });
            if (!success) {
                failed.incrementAndGet();
            }
        }
        List<ProcessingResult> results = windowProcessor.flushResults();
        for (ProcessingResult result : results) {
            streamOutput.publish(result);
        }
    }

    private void processOne(Event event, long sequence) {
        if (!filter.accept(event)) {
            filtered.incrementAndGet();
            return;
        }
        Event transformed = transformer.transform(event);
        aggregator.add(transformed);
        long ts = parseTimestamp(transformed.getTimestamp());
        windowProcessor.add(transformed, ts);
        streamState.update(transformed.getId(), sequence, ts);
        lastProcessedEventId = transformed.getId();
        processed.incrementAndGet();
        try {
            checkpointManager.checkpoint(streamState);
        } catch (IOException ex) {
            throw new RuntimeException("checkpoint failed: " + ex.getMessage(), ex);
        }
    }

    private long parseTimestamp(String timestamp) {
        if (timestamp == null || timestamp.length() < 19) {
            return System.currentTimeMillis();
        }
        // Deterministic parse for ISO-like 2026-01-01T10:00:00Z without java.time (Java 8 safe via manual).
        try {
            int hour = Integer.parseInt(timestamp.substring(11, 13));
            int minute = Integer.parseInt(timestamp.substring(14, 16));
            int second = Integer.parseInt(timestamp.substring(17, 19));
            return ((hour * 3600L) + (minute * 60L) + second) * 1000L;
        } catch (Exception ex) {
            return 0L;
        }
    }

    public void enableForceFailOnce() {
        forceFailOnce.set(true);
    }

    public void enableForcePermanentFail() {
        forcePermanentFail.set(true);
    }

    public void disableForcePermanentFail() {
        forcePermanentFail.set(false);
    }

    public long getFiltered() {
        return filtered.get();
    }

    public long getProcessed() {
        return processed.get();
    }

    public long getFailed() {
        return failed.get();
    }

    public String getLastProcessedEventId() {
        return lastProcessedEventId;
    }

    public StreamAggregator getAggregator() {
        return aggregator;
    }

    public WindowProcessor getWindowProcessor() {
        return windowProcessor;
    }

    public StreamState getStreamState() {
        return streamState;
    }
}
