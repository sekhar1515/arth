package com.expensetracker.common;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReadCacheTest {

    private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-25T10:00:00Z"));
    private final ReadCache cache = new ReadCache(new Clock() {
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now.get(); }
    });

    @Test
    void secondReadWithinTtlDoesNotRecompute() {
        UUID user = UUID.randomUUID();
        AtomicInteger loads = new AtomicInteger();
        assertEquals("v1", cache.get(user, "k", Duration.ofSeconds(60), () -> "v" + loads.incrementAndGet()));
        assertEquals("v1", cache.get(user, "k", Duration.ofSeconds(60), () -> "v" + loads.incrementAndGet()));
        assertEquals(1, loads.get());
    }

    @Test
    void entryExpiresAfterTtl() {
        UUID user = UUID.randomUUID();
        AtomicInteger loads = new AtomicInteger();
        cache.get(user, "k", Duration.ofSeconds(60), loads::incrementAndGet);
        now.set(now.get().plusSeconds(61));
        assertEquals(2, cache.get(user, "k", Duration.ofSeconds(60), loads::incrementAndGet));
    }

    @Test
    void usersNeverShareEntries() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        assertEquals("a-data", cache.get(a, "dashboard", Duration.ofMinutes(5), () -> "a-data"));
        assertEquals("b-data", cache.get(b, "dashboard", Duration.ofMinutes(5), () -> "b-data"));
        assertEquals("a-data", cache.get(a, "dashboard", Duration.ofMinutes(5), () -> "wrong"));
    }

    @Test
    void evictUserDropsOnlyThatUser() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        AtomicInteger loads = new AtomicInteger();
        cache.get(a, "k", Duration.ofMinutes(5), loads::incrementAndGet);
        cache.get(b, "k", Duration.ofMinutes(5), loads::incrementAndGet);
        cache.evictUser(a);
        assertEquals(3, cache.get(a, "k", Duration.ofMinutes(5), loads::incrementAndGet)); // recomputed after write
        assertEquals(2, cache.get(b, "k", Duration.ofMinutes(5), loads::incrementAndGet)); // b untouched
    }
}
