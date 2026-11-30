package com.fixtrack.util;

import org.springframework.stereotype.Component;

/**
 * Shared in-memory counter tracking how many async expense reports have been generated.
 * Uses Java's {@code synchronized} keyword for thread-safe in-memory counting.
 */
@Component
public class ReportCounter {

    private int count = 0;

    /**
     * Thread-safe increment used by the async report generator.
     */
    public synchronized int incrementAndGet() {
        count = count + 1;
        return count;
    }

    public synchronized int getCount() {
        return count;
    }

    public synchronized void reset() {
        count = 0;
    }

    /**
     * Intentionally unsynchronized increment used ONLY by SynchronizationDemo / tests
     * to demonstrate race conditions (lost updates) across multiple threads.
     */
    public int incrementUnsafe() {
        int current = count;
        Thread.yield();
        count = current + 1;
        return count;
    }
}
