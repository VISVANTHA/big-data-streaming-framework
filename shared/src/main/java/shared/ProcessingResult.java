package shared;

import org.json.JSONObject;

/**
 * Result of windowed aggregation exposed to output and dashboard.
 */
public class ProcessingResult {
    private String window;
    private long eventCount;
    private double totalValue;
    private String groupKey;

    public ProcessingResult() {
    }

    public ProcessingResult(String window, long eventCount, double totalValue, String groupKey) {
        this.window = window;
        this.eventCount = eventCount;
        this.totalValue = totalValue;
        this.groupKey = groupKey;
    }

    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        json.put("window", window);
        json.put("event_count", eventCount);
        json.put("total_value", totalValue);
        json.put("group_key", groupKey);
        return json;
    }

    public String getWindow() {
        return window;
    }

    public void setWindow(String window) {
        this.window = window;
    }

    public long getEventCount() {
        return eventCount;
    }

    public void setEventCount(long eventCount) {
        this.eventCount = eventCount;
    }

    public double getTotalValue() {
        return totalValue;
    }

    public void setTotalValue(double totalValue) {
        this.totalValue = totalValue;
    }

    public String getGroupKey() {
        return groupKey;
    }

    public void setGroupKey(String groupKey) {
        this.groupKey = groupKey;
    }
}
