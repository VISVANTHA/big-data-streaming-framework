package backend;

import java.io.IOException;
import java.util.List;

import errors.DeadLetterHandler;
import shared.Event;
import shared.EventMetadata;
import streaming.EventIngestion;
import streaming.EventProducer;

/**
 * Manages event generation and ingestion.
 */
public class EventManager {
    private final EventProducer producer = new EventProducer();
    private final EventIngestion ingestion;
    private final DeadLetterHandler deadLetterHandler;

    public EventManager(EventIngestion ingestion, DeadLetterHandler deadLetterHandler) {
        this.ingestion = ingestion;
        this.deadLetterHandler = deadLetterHandler;
    }

    public List<Event> loadSampleEvents(String path) throws IOException {
        return producer.loadFromFile(path);
    }

    public List<Event> generateSampleEvents() {
        return producer.generateSample();
    }

    public int ingestAll(List<Event> events) {
        int accepted = 0;
        for (Event event : events) {
            EventMetadata metadata = ingestion.ingest(event);
            if (metadata != null) {
                accepted++;
            }
        }
        return accepted;
    }

    public void ingestInvalidSample() {
        ingestion.ingest(producer.createInvalidEvent());
    }

    public DeadLetterHandler getDeadLetterHandler() {
        return deadLetterHandler;
    }

    public EventIngestion getIngestion() {
        return ingestion;
    }
}
