package streaming;

import java.util.ArrayList;
import java.util.List;

import partitioning.PartitionManager;
import shared.Event;

/**
 * Consumes events from partitions for processing.
 */
public class EventConsumer {
    private final PartitionManager partitionManager;

    public EventConsumer(PartitionManager partitionManager) {
        this.partitionManager = partitionManager;
    }

    public List<Event> consumeAll() {
        List<Event> events = new ArrayList<Event>();
        for (Integer partition : partitionManager.partitionIds()) {
            events.addAll(partitionManager.drain(partition.intValue()));
        }
        return events;
    }
}
