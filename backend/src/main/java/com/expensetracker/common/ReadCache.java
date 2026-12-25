package com.expensetracker.common;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Small in-memory cache for expensive read-only aggregates (dashboard, net worth, analytics).
 *
 * <p>Correctness rules: every entry is keyed by user id first, so one user's data can never be
 * served to another; entries live at most a short TTL; and {@link CacheEvictionInterceptor}
 * drops a user's whole cache after any successful write, so a balance never stays stale after
 * the user changes something. Background changes (price refresh, scheduled SIP) are bounded by
 * the TTL. No new dependency: the app runs in 512 MB and holds a handful of users.
 */
@Component
public class ReadCache {

    static final int MAX_ENTRIES = 2_000;

    private record Entry(Object value, Instant expiresAt) {
    }

    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();
    private final Clock clock;

    public ReadCache() {
        this(Clock.systemUTC());
    }

    ReadCache(Clock clock) {
        this.clock = clock;
    }

    /** Returns the cached value for this user+key, or computes, stores and returns it. */
    @SuppressWarnings("unchecked")
    public <T> T get(UUID userId, String key, Duration ttl, Supplier<T> loader) {
        String fullKey = userId + ":" + key;
        Instant now = clock.instant();
        Entry hit = entries.get(fullKey);
        if (hit != null && hit.expiresAt().isAfter(now)) {
            return (T) hit.value();
        }
        T value = loader.get();
        if (value != null) {
            if (entries.size() >= MAX_ENTRIES) {
                entries.entrySet().removeIf(e -> !e.getValue().expiresAt().isAfter(now));
            }
            if (entries.size() < MAX_ENTRIES) {
                entries.put(fullKey, new Entry(value, now.plus(ttl)));
            }
        }
        return value;
    }

    /** Drops every cached read for one user (called after any successful write by that user). */
    public void evictUser(UUID userId) {
        String prefix = userId + ":";
        entries.keySet().removeIf(k -> k.startsWith(prefix));
    }

    /** Drops everything (used for token-authenticated ingest, where the user is not in context). */
    public void evictAll() {
        entries.clear();
    }

    int size() {
        return entries.size();
    }
}
