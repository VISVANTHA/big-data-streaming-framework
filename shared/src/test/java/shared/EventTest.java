package shared;

import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Test;

public class EventTest {
    @Test
    public void validEventRoundTrip() {
        Event event = new Event("event-001", "purchase", "2026-01-01T10:00:00Z", "customer-001", 100.0);
        Assert.assertTrue(event.isValid());
        JSONObject json = event.toJson();
        Event parsed = Event.fromJson(json);
        Assert.assertEquals("event-001", parsed.getId());
        Assert.assertEquals("purchase", parsed.getType());
        Assert.assertEquals(100.0, parsed.getValue(), 0.001);
    }

    @Test
    public void invalidEventRejected() {
        Event event = Event.fromJson(new JSONObject().put("id", "").put("type", "purchase"));
        Assert.assertFalse(event.isValid());
    }
}
