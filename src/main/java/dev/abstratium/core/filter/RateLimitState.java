package dev.abstratium.core.filter;

import java.time.Instant;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentMap;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * In-memory sliding-window rate limit state, keyed by
 * {@code resource#method:clientIp}.
 *
 * <p>Entries whose window has expired are removed on access. To bound memory,
 * a global sweep evicts fully expired keys once the number of tracked keys
 * exceeds {@link #MAX_TRACKED_KEYS}.
 */
@ApplicationScoped
public class RateLimitState {

    static final int MAX_TRACKED_KEYS = 10_000;

    private final ConcurrentMap<String, Deque<Instant>> requests = new ConcurrentHashMap<>();

    /**
     * Records a request for the given key and reports whether it exceeds the
     * limit. Calls are counted even when the limit is exceeded so that a client
     * hammering the endpoint keeps the window saturated.
     *
     * @return true if the request must be rejected with 429
     */
    public boolean isRateLimited(String key, int maxRequests, int windowSeconds) {
        if (requests.size() > MAX_TRACKED_KEYS) {
            evictExpired(windowSeconds);
        }

        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(windowSeconds);

        Deque<Instant> deque = requests.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst().isBefore(cutoff)) {
                deque.pollFirst();
            }
            if (deque.size() >= maxRequests) {
                return true;
            }
            deque.addLast(now);
            return false;
        }
    }

    /** Evicts keys whose sliding window has fully expired. */
    public void evictExpired(int windowSeconds) {
        Instant cutoff = Instant.now().minusSeconds(windowSeconds);
        requests.values().forEach(deque -> {
            while (!deque.isEmpty() && deque.peekFirst().isBefore(cutoff)) {
                deque.pollFirst();
            }
        });
        requests.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }

    /** Removes all recorded requests. Intended for tests. */
    public void clear() {
        requests.clear();
    }

    /** Number of keys (resource#method:IP) currently tracked. */
    public int size() {
        return requests.size();
    }
}
