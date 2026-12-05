
package com.devtrack.backend.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Service
public class RateLimitService {

    private static final int MAX_TRACKED_KEYS = 50_000;

    private final Map<String, RateLimitEntry> entries =
            new HashMap<>();

    public synchronized boolean isAllowed(
            String key,
            int maxRequests,
            Duration window
    ) {

        long now = System.currentTimeMillis();

        RateLimitEntry entry = entries.get(key);

        if (entry == null || now >= entry.expiresAt) {

            if (entry == null
                    && entries.size() >= MAX_TRACKED_KEYS) {

                cleanupExpiredEntries();

                if (entries.size() >= MAX_TRACKED_KEYS) {
                    return false;
                }
            }

            entries.put(
                    key,
                    new RateLimitEntry(
                            1,
                            now + window.toMillis()
                    )
            );

            return true;
        }

        if (entry.requestCount >= maxRequests) {
            return false;
        }

        entry.requestCount++;

        return true;
    }

    public synchronized void cleanupExpiredEntries() {

        long now = System.currentTimeMillis();

        entries.entrySet().removeIf(
                entry -> now >= entry.getValue().expiresAt
        );
    }

    private static class RateLimitEntry {

        private int requestCount;

        private final long expiresAt;

        private RateLimitEntry(
                int requestCount,
                long expiresAt
        ) {
            this.requestCount = requestCount;
            this.expiresAt = expiresAt;
        }
    }
}
