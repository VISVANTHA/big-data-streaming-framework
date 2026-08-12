package errors;

import shared.Event;

/**
 * Coordinates retry and dead-letter handling for processing failures.
 */
public class ErrorHandler {
    private final RetryManager retryManager;
    private final DeadLetterHandler deadLetterHandler;

    public ErrorHandler(RetryManager retryManager, DeadLetterHandler deadLetterHandler) {
        this.retryManager = retryManager;
        this.deadLetterHandler = deadLetterHandler;
    }

    /**
     * Attempts the operation with retries. Returns true on success.
     */
    public boolean handleWithRetry(Event event, ProcessingAction action) {
        int attempt = 0;
        while (true) {
            try {
                action.execute(event);
                return true;
            } catch (RuntimeException ex) {
                if (retryManager.shouldRetry(attempt)) {
                    retryManager.recordRetry();
                    attempt++;
                } else {
                    deadLetterHandler.handle(event, ex.getMessage() == null ? "processing failure" : ex.getMessage());
                    return false;
                }
            }
        }
    }

    public RetryManager getRetryManager() {
        return retryManager;
    }

    public DeadLetterHandler getDeadLetterHandler() {
        return deadLetterHandler;
    }

    public interface ProcessingAction {
        void execute(Event event);
    }
}
