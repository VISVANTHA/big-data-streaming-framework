package partitioning;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentMap;

import shared.Event;

/**
 * In-memory partitioned broker queues.
 */
public class PartitionManager {
    private final PartitionRouter router;
    private final ConcurrentMap<Integer, ConcurrentLinkedQueue<Event>> partitions =
            new ConcurrentHashMap<Integer, ConcurrentLinkedQueue<Event>>();

    public PartitionManager(int partitionCount) {
        this.router = new PartitionRouter(partitionCount);
        for (int i = 0; i < partitionCount; i++) {
            partitions.put(Integer.valueOf(i), new ConcurrentLinkedQueue<Event>());
        }
    }

    public int assign(Event event) {
        int partition = router.route(event.getKey());
        partitions.get(Integer.valueOf(partition)).offer(event);
        return partition;
    }

    public Event poll(int partition) {
        ConcurrentLinkedQueue<Event> queue = partitions.get(Integer.valueOf(partition));
        if (queue == null) {
            return null;
        }
        return queue.poll();
    }

    public List<Event> drain(int partition) {
        List<Event> drained = new ArrayList<Event>();
        Event event;
        while ((event = poll(partition)) != null) {
            drained.add(event);
        }
        return drained;
    }

    public int size(int partition) {
        ConcurrentLinkedQueue<Event> queue = partitions.get(Integer.valueOf(partition));
        return queue == null ? 0 : queue.size();
    }

    public int getPartitionCount() {
        return router.getPartitionCount();
    }

    public PartitionRouter getRouter() {
        return router;
    }

    public List<Integer> partitionIds() {
        List<Integer> ids = new ArrayList<Integer>(partitions.keySet());
        Collections.sort(ids);
        return ids;
    }
}
