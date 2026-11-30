package com.fixtrack.util;

import org.springframework.stereotype.Component;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bounded per-user recent activity log backed by ArrayDeque.
 * ArrayDeque provides O(1) insertion at the front and O(1) eviction from the tail.
 */
@Component
public class ActivityLog {

    public static final int MAX_ENTRIES = 10;

    private final Map<String, Deque<String>> userLogs = new ConcurrentHashMap<>();

    public void record(String email, String message) {
        Deque<String> deque = userLogs.computeIfAbsent(email, k -> new ArrayDeque<>());
        synchronized (deque) {
            deque.addFirst(message);
            while (deque.size() > MAX_ENTRIES) {
                deque.removeLast();
            }
        }
    }

    public List<String> recent(String email) {
        Deque<String> deque = userLogs.get(email);
        if (deque == null) {
            return List.of();
        }
        synchronized (deque) {
            return new ArrayList<>(deque);
        }
    }
}
