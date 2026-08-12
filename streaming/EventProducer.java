package streaming;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import shared.Event;

/**
 * Loads or generates sample streaming events.
 */
public class EventProducer {
    public List<Event> loadFromFile(String path) throws IOException {
        byte[] bytes = Files.readAllBytes(Paths.get(path));
        String content = new String(bytes, StandardCharsets.UTF_8);
        JSONArray array = new JSONArray(content);
        List<Event> events = new ArrayList<Event>();
        for (int i = 0; i < array.length(); i++) {
            events.add(Event.fromJson(array.getJSONObject(i)));
        }
        return events;
    }

    public List<Event> generateSample() {
        List<Event> events = new ArrayList<Event>();
        events.add(new Event("event-001", "purchase", "2026-01-01T10:00:00Z", "customer-001", 100.0));
        events.add(new Event("event-002", "login", "2026-01-01T10:00:05Z", "customer-002", 0.0));
        events.add(new Event("event-003", "purchase", "2026-01-01T10:00:10Z", "customer-001", 50.5));
        events.add(new Event("event-004", "page_view", "2026-01-01T10:00:15Z", "customer-003", 1.0));
        events.add(new Event("event-005", "purchase", "2026-01-01T10:00:20Z", "customer-002", 75.0));
        return events;
    }

    public Event createInvalidEvent() {
        JSONObject json = new JSONObject();
        json.put("id", "");
        json.put("type", "purchase");
        return Event.fromJson(json);
    }
}
