package streaming;

import java.util.HashMap;
import java.util.Map;

import shared.Event;

/**
 * Minimal count/sum aggregation grouped by event key.
 */
public class StreamAggregator {
    private final Map<String, Aggregate> aggregates = new HashMap<String, Aggregate>();

    public void add(Event event) {
        Aggregate aggregate = aggregates.get(event.getKey());
        if (aggregate == null) {
            aggregate = new Aggregate();
            aggregates.put(event.getKey(), aggregate);
        }
        aggregate.count++;
        aggregate.sum += event.getValue();
    }

    public Map<String, Aggregate> getAggregates() {
        return aggregates;
    }

    public void clear() {
        aggregates.clear();
    }

    public long totalCount() {
        long total = 0L;
        for (Aggregate aggregate : aggregates.values()) {
            total += aggregate.count;
        }
        return total;
    }

    public double totalSum() {
        double total = 0.0;
        for (Aggregate aggregate : aggregates.values()) {
            total += aggregate.sum;
        }
        return total;
    }

    public static class Aggregate {
        private long count;
        private double sum;

        public long getCount() {
            return count;
        }

        public double getSum() {
            return sum;
        }
    }
}
