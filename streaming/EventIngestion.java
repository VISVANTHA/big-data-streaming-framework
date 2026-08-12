package streaming;

import java.util.concurrent.atomic.AtomicLong;

import errors.DeadLetterHandler;
import partitioning.PartitionManager;
import shared.Event;
import shared.EventMetadata;

/**
 * Validates and ingests events into partitioned queues.
 */
public class EventIngestion {
    private final PartitionManager partitionManager;
    private final DeadLetterHandler deadLetterHandler;
    private final AtomicLong sequence = new AtomicLong(0L);
    private final AtomicLong received = new AtomicLong(0L);
    private final AtomicLong accepted = new AtomicLong(0L);

    public EventIngestion(PartitionManager partitionManager, DeadLetterHandler deadLetterHandler) {
        this.partitionManager = partitionManager;
        this.deadLetterHandler = deadLetterHandler;
    }

    public EventMetadata ingest(Event event) {
        received.incrementAndGet();
        if (event == null || !event.isValid()) {
            deadLetterHandler.handle(event, "invalid event");
            return null;
        }
        int partition = partitionManager.assign(event);
        long seq = sequence.incrementAndGet();
        accepted.incrementAndGet();
        return new EventMetadata(event.getId(), partition, seq, System.currentTimeMillis());
    }

    public long getReceived() {
        return received.get();
    }

    public long getAccepted() {
        return accepted.get();
    }
}
