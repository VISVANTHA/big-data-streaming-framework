package errors;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import shared.Event;

/**
 * Stores invalid or permanently failed events.
 */
public class DeadLetterHandler {
    private final CopyOnWriteArrayList<DeadLetterRecord> records =
            new CopyOnWriteArrayList<DeadLetterRecord>();

    public void handle(Event event, String reason) {
        records.add(new DeadLetterRecord(event, reason, System.currentTimeMillis()));
    }

    public int count() {
        return records.size();
    }

    public List<DeadLetterRecord> getRecords() {
        return Collections.unmodifiableList(new ArrayList<DeadLetterRecord>(records));
    }

    public void clear() {
        records.clear();
    }

    public static class DeadLetterRecord {
        private final Event event;
        private final String reason;
        private final long timestamp;

        public DeadLetterRecord(Event event, String reason, long timestamp) {
            this.event = event;
            this.reason = reason;
            this.timestamp = timestamp;
        }

        public Event getEvent() {
            return event;
        }

        public String getReason() {
            return reason;
        }

        public long getTimestamp() {
            return timestamp;
        }
    }
}
