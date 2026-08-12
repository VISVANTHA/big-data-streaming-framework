package streaming;

import shared.Event;

/**
 * Minimal event filter by type.
 */
public class EventFilter {
    private final String allowedType;

    public EventFilter(String allowedType) {
        this.allowedType = allowedType;
    }

    public boolean accept(Event event) {
        return event != null && allowedType != null && allowedType.equalsIgnoreCase(event.getType());
    }

    public String getAllowedType() {
        return allowedType;
    }
}
