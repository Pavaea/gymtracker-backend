package com.gymtracker.backend.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DemoRateLimiter {

    private static final Duration WINDOW = Duration.ofHours(1);

    private final Map<String, Deque<Instant>> requestsByIp = new ConcurrentHashMap<>();
    private final int maxPerWindow;
    private final Clock clock;

    public DemoRateLimiter(@Value("${app.demo.max-per-ip-per-hour}") int maxPerWindow, Clock clock) {
        this.maxPerWindow = maxPerWindow;
        this.clock = clock;
    }

    public boolean tryAcquire(String ip) {
        Instant now = clock.instant();
        Deque<Instant> requests = requestsByIp.computeIfAbsent(ip, key -> new ArrayDeque<>());
        synchronized (requests) {
            dropExpired(requests, now);
            if (requests.size() >= maxPerWindow) {
                return false;
            }
            requests.addLast(now);
            return true;
        }
    }

    public void evictExpired() {
        Instant now = clock.instant();
        requestsByIp.values().removeIf(requests -> {
            synchronized (requests) {
                dropExpired(requests, now);
                return requests.isEmpty();
            }
        });
    }

    private static void dropExpired(Deque<Instant> requests, Instant now) {
        while (!requests.isEmpty() && !requests.peekFirst().isAfter(now.minus(WINDOW))) {
            requests.removeFirst();
        }
    }
}
