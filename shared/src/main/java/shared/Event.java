package shared;

import org.json.JSONObject;

/**
 * Minimal streaming event model shared by frontend and backend.
 */
public class Event {
    private String id;
    private String type;
    private String timestamp;
    private String key;
    private double value;

    public Event() {
    }

    public Event(String id, String type, String timestamp, String key, double value) {
        this.id = id;
        this.type = type;
        this.timestamp = timestamp;
        this.key = key;
        this.value = value;
    }

    public static Event fromJson(JSONObject json) {
        Event event = new Event();
        event.id = json.optString("id", null);
        event.type = json.optString("type", null);
        event.timestamp = json.optString("timestamp", null);
        event.key = json.optString("key", null);
        event.value = json.optDouble("value", Double.NaN);
        return event;
    }

    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        json.put("id", id);
        json.put("type", type);
        json.put("timestamp", timestamp);
        json.put("key", key);
        json.put("value", value);
        return json;
    }

    public boolean isValid() {
        return id != null && !id.trim().isEmpty()
                && type != null && !type.trim().isEmpty()
                && timestamp != null && !timestamp.trim().isEmpty()
                && key != null && !key.trim().isEmpty()
                && !Double.isNaN(value);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }
}
