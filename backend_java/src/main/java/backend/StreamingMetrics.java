package backend;

import org.json.JSONObject;

/**
 * Runtime streaming metrics collected from the live pipeline.
 */
public class StreamingMetrics {
    private long eventsReceived;
    private long eventsProcessed;
    private long eventsFailed;
    private long filteredEvents;
    private long aggregatedEvents;
    private long windowCount;
    private long retryCount;
    private long deadLetterCount;
    private double processingRate;

    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        json.put("events_received", eventsReceived);
        json.put("events_processed", eventsProcessed);
        json.put("events_failed", eventsFailed);
        json.put("processing_rate", processingRate);
        json.put("filtered_events", filteredEvents);
        json.put("aggregated_events", aggregatedEvents);
        json.put("window_count", windowCount);
        json.put("retry_count", retryCount);
        json.put("dead_letter_count", deadLetterCount);
        return json;
    }

    public long getEventsReceived() {
        return eventsReceived;
    }

    public void setEventsReceived(long eventsReceived) {
        this.eventsReceived = eventsReceived;
    }

    public long getEventsProcessed() {
        return eventsProcessed;
    }

    public void setEventsProcessed(long eventsProcessed) {
        this.eventsProcessed = eventsProcessed;
    }

    public long getEventsFailed() {
        return eventsFailed;
    }

    public void setEventsFailed(long eventsFailed) {
        this.eventsFailed = eventsFailed;
    }

    public long getFilteredEvents() {
        return filteredEvents;
    }

    public void setFilteredEvents(long filteredEvents) {
        this.filteredEvents = filteredEvents;
    }

    public long getAggregatedEvents() {
        return aggregatedEvents;
    }

    public void setAggregatedEvents(long aggregatedEvents) {
        this.aggregatedEvents = aggregatedEvents;
    }

    public long getWindowCount() {
        return windowCount;
    }

    public void setWindowCount(long windowCount) {
        this.windowCount = windowCount;
    }

    public long getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(long retryCount) {
        this.retryCount = retryCount;
    }

    public long getDeadLetterCount() {
        return deadLetterCount;
    }

    public void setDeadLetterCount(long deadLetterCount) {
        this.deadLetterCount = deadLetterCount;
    }

    public double getProcessingRate() {
        return processingRate;
    }

    public void setProcessingRate(double processingRate) {
        this.processingRate = processingRate;
    }
}
