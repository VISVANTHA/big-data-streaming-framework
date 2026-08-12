package backend;

import java.util.List;

import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Test;

import errors.DeadLetterHandler;
import partitioning.PartitionManager;
import shared.Event;
import streaming.EventIngestion;
import streaming.EventProducer;

public class EventManagerTest {
    @Test
    public void invalidEventsGoToDeadLetter() {
        DeadLetterHandler dlq = new DeadLetterHandler();
        EventIngestion ingestion = new EventIngestion(new PartitionManager(3), dlq);
        EventManager manager = new EventManager(ingestion, dlq);
        manager.ingestInvalidSample();
        Assert.assertEquals(1, dlq.count());
    }

    @Test
    public void sampleEventsMatchFixtureTotals() throws Exception {
        EventProducer producer = new EventProducer();
        List<Event> events = producer.loadFromFile(TestPaths.path("fixtures/sample/input-events.json"));
        Assert.assertEquals(5, events.size());
        int purchases = 0;
        double sum = 0.0;
        for (Event event : events) {
            if ("purchase".equalsIgnoreCase(event.getType())) {
                purchases++;
                sum += event.getValue();
            }
        }
        JSONObject expected = new JSONObject(
                new String(java.nio.file.Files.readAllBytes(
                        java.nio.file.Paths.get(TestPaths.path("fixtures/sample/expected-results.json"))),
                        java.nio.charset.StandardCharsets.UTF_8));
        Assert.assertEquals(expected.getInt("processed_purchase_events"), purchases);
        Assert.assertEquals(expected.getDouble("purchase_total_value"), sum, 0.001);
    }
}
