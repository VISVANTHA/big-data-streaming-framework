package shared;

/**
 * Metadata attached during ingestion and partitioning.
 */
public class EventMetadata {
    private String eventId;
    private int partition;
    private long sequence;
    private long ingestedAt;

    public EventMetadata() {
    }

    public EventMetadata(String eventId, int partition, long sequence, long ingestedAt) {
        this.eventId = eventId;
        this.partition = partition;
        this.sequence = sequence;
        this.ingestedAt = ingestedAt;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public int getPartition() {
        return partition;
    }

    public void setPartition(int partition) {
        this.partition = partition;
    }

    public long getSequence() {
        return sequence;
    }

    public void setSequence(long sequence) {
        this.sequence = sequence;
    }

    public long getIngestedAt() {
        return ingestedAt;
    }

    public void setIngestedAt(long ingestedAt) {
        this.ingestedAt = ingestedAt;
    }
}
