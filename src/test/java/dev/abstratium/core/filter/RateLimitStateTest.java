package dev.abstratium.core.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the sliding-window rate limit state.
 */
@QuarkusTest
class RateLimitStateTest {

    @Inject
    RateLimitState state;

    @BeforeEach
    void setUp() {
        state.clear();
    }

    @Test
    void requestsUpToMaxAreAllowed_thenRejected() {
        assertFalse(state.isRateLimited("r#m:1.2.3.4", 2, 60));
        assertFalse(state.isRateLimited("r#m:1.2.3.4", 2, 60));
        assertTrue(state.isRateLimited("r#m:1.2.3.4", 2, 60));
        assertTrue(state.isRateLimited("r#m:1.2.3.4", 2, 60));
    }

    @Test
    void keysAreIndependent() {
        assertFalse(state.isRateLimited("r#m:1.1.1.1", 1, 60));
        assertTrue(state.isRateLimited("r#m:1.1.1.1", 1, 60));
        assertFalse(state.isRateLimited("r#m:2.2.2.2", 1, 60));
        assertFalse(state.isRateLimited("other#m:1.1.1.1", 1, 60));
    }

    @Test
    void expiredWindowAllowsRequestsAgain() {
        // a zero-second window expires every recorded request immediately
        assertFalse(state.isRateLimited("r#m:1.2.3.4", 1, 0));
        assertFalse(state.isRateLimited("r#m:1.2.3.4", 1, 0));
    }

    @Test
    void clearRemovesAllState() {
        state.isRateLimited("r#m:1.2.3.4", 1, 60);
        assertTrue(state.isRateLimited("r#m:1.2.3.4", 1, 60));

        state.clear();

        assertFalse(state.isRateLimited("r#m:1.2.3.4", 1, 60));
    }

    @Test
    void evictExpiredRemovesFullyExpiredQueues() {
        state.isRateLimited("r#m:1.2.3.4", 5, 600);
        assertEquals(1, state.size());

        // everything older than now+1s is expired
        state.evictExpired(-1);
        assertEquals(0, state.size());
    }

    @Test
    void evictExpiredKeepsActiveQueues() {
        state.isRateLimited("r#m:1.2.3.4", 5, 600);

        state.evictExpired(600);

        assertEquals(1, state.size());
    }

    @Test
    void exceedingMaxTrackedKeysTriggersGlobalEviction() {
        for (int i = 0; i < RateLimitState.MAX_TRACKED_KEYS + 1; i++) {
            state.isRateLimited("r#m:10.0." + i, 100, 600);
        }
        assertTrue(state.size() > RateLimitState.MAX_TRACKED_KEYS);

        // the next lookup with a zero window sweeps all expired entries first
        state.isRateLimited("r#m:new", 5, 0);

        assertEquals(1, state.size());
    }
}
