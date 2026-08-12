package streaming;

import shared.Event;

/**
 * Normalizes event values on the shared Event model.
 */
public class EventTransformer {
    public Event transform(Event event) {
        if (event == null) {
            return null;
        }
        double normalized = Math.round(event.getValue() * 100.0) / 100.0;
        event.setValue(normalized);
        if (event.getType() != null) {
            event.setType(event.getType().toLowerCase());
        }
        return event;
    }
}
