package streaming;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import shared.Event;
import shared.ProcessingResult;

/**
 * Deterministic tumbling window over processed events.
 */
public class WindowProcessor {
    private final long windowSizeMs;
    private final Map<Long, List<Event>> windows = new HashMap<Long, List<Event>>();

    public WindowProcessor(long windowSizeMs) {
        this.windowSizeMs = windowSizeMs;
    }

    public long windowIdFor(long timestampMs) {
        return timestampMs / windowSizeMs;
    }

    public void add(Event event, long timestampMs) {
        long windowId = windowIdFor(timestampMs);
        Long key = Long.valueOf(windowId);
        List<Event> events = windows.get(key);
        if (events == null) {
            events = new ArrayList<Event>();
            windows.put(key, events);
        }
        events.add(event);
    }

    public List<ProcessingResult> flushResults() {
        List<ProcessingResult> results = new ArrayList<ProcessingResult>();
        for (Map.Entry<Long, List<Event>> entry : windows.entrySet()) {
            Map<String, long[]> counts = new HashMap<String, long[]>();
            Map<String, double[]> sums = new HashMap<String, double[]>();
            for (Event event : entry.getValue()) {
                long[] countHolder = counts.get(event.getKey());
                double[] sumHolder = sums.get(event.getKey());
                if (countHolder == null) {
                    countHolder = new long[] {0L};
                    sumHolder = new double[] {0.0};
                    counts.put(event.getKey(), countHolder);
                    sums.put(event.getKey(), sumHolder);
                }
                countHolder[0]++;
                sumHolder[0] += event.getValue();
            }
            for (String key : counts.keySet()) {
                results.add(new ProcessingResult(
                        "window-" + entry.getKey(),
                        counts.get(key)[0],
                        sums.get(key)[0],
                        key));
            }
        }
        return results;
    }

    public int windowCount() {
        return windows.size();
    }

    public void clear() {
        windows.clear();
    }
}
