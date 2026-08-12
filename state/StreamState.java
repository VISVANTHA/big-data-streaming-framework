package state;

import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory stream processing state.
 */
public class StreamState {
    private volatile String lastProcessedEventId;
    private final AtomicLong lastSequence = new AtomicLong(0L);
    private volatile long lastTimestamp;
    private final AtomicLong processedCount = new AtomicLong(0L);

    public void update(String eventId, long sequence, long timestamp) {
        this.lastProcessedEventId = eventId;
        this.lastSequence.set(sequence);
        this.lastTimestamp = timestamp;
        this.processedCount.incrementAndGet();
    }

    public String getLastProcessedEventId() {
        return lastProcessedEventId;
    }

    public long getLastSequence() {
        return lastSequence.get();
    }

    public long getLastTimestamp() {
        return lastTimestamp;
    }

    public long getProcessedCount() {
        return processedCount.get();
    }

    public void restore(String eventId, long sequence, long timestamp, long processedCountValue) {
        this.lastProcessedEventId = eventId;
        this.lastSequence.set(sequence);
        this.lastTimestamp = timestamp;
        this.processedCount.set(processedCountValue);
    }
}
