package dev.abstratium.core.filter;

import java.util.Map;

import io.quarkus.test.junit.QuarkusTestProfile;

/**
 * Enables rate limiting for tests; it is disabled by default in the test
 * profile ({@code %test.rate-limit.enabled=false}).
 */
public class RateLimitEnabledProfile implements QuarkusTestProfile {

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of("rate-limit.enabled", "true");
    }
}
