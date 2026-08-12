package errors;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks and decides retry attempts for processing failures.
 */
public class RetryManager {
    private final int maxRetries;
    private final AtomicInteger retryCount = new AtomicInteger(0);

    public RetryManager(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public boolean shouldRetry(int attempt) {
        return attempt < maxRetries;
    }

    public void recordRetry() {
        retryCount.incrementAndGet();
    }

    public int getRetryCount() {
        return retryCount.get();
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void reset() {
        retryCount.set(0);
    }
}
