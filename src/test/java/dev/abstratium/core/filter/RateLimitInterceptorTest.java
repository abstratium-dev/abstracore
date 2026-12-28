package dev.abstratium.core.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.vertx.ext.web.RoutingContext;
import jakarta.inject.Inject;
import jakarta.interceptor.InvocationContext;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests the generic {@link RateLimited} interceptor via the test-only
 * {@link RateLimitTestResource} and the real contact endpoint.
 */
@QuarkusTest
@TestProfile(RateLimitEnabledProfile.class)
class RateLimitInterceptorTest {

    @Inject
    RateLimitState rateLimitState;

    @BeforeEach
    void setUp() {
        rateLimitState.clear();
    }

    @Test
    void requestsBeyondLimitAreRejectedWith429() {
        for (int i = 0; i < 2; i++) {
            given()
                .when()
                .get("/public/test/rate-limited/with-params")
                .then()
                .statusCode(200);
        }

        given()
            .when()
            .get("/public/test/rate-limited/with-params")
            .then()
            .statusCode(429)
            .body("error", is("Too many requests. Please try again later."));
    }

    @Test
    void differentClientIpsHaveIndependentLimits() {
        given()
            .header("X-Forwarded-For", "198.51.100.10")
            .when()
            .get("/public/test/rate-limited/with-params")
            .then()
            .statusCode(200);
        given()
            .header("X-Forwarded-For", "198.51.100.10")
            .when()
            .get("/public/test/rate-limited/with-params")
            .then()
            .statusCode(200);
        given()
            .header("X-Forwarded-For", "198.51.100.10")
            .when()
            .get("/public/test/rate-limited/with-params")
            .then()
            .statusCode(429);

        // another client IP still has budget
        given()
            .header("X-Forwarded-For", "203.0.113.20")
            .when()
            .get("/public/test/rate-limited/with-params")
            .then()
            .statusCode(200);
    }

    @Test
    void endpointMissingContextParamsIsNotRateLimited() {
        // the interceptor logs a warning and proceeds when it cannot find
        // the @Context HttpHeaders parameter
        for (int i = 0; i < 5; i++) {
            given()
                .when()
                .get("/public/test/rate-limited/without-params")
                .then()
                .statusCode(200);
        }
    }

    @Test
    void classLevelAnnotationIsApplied() {
        given()
            .when()
            .get("/public/test/rate-limited-class")
            .then()
            .statusCode(200);

        given()
            .when()
            .get("/public/test/rate-limited-class")
            .then()
            .statusCode(429);
    }

    @Test
    void interceptor_withUnresolvableIp_usesUnknownKeyAndStillLimits() throws Exception {
        // RoutingContext missing -> IP unresolvable -> counted under "unknown"
        RateLimitInterceptor interceptor = new RateLimitInterceptor();
        interceptor.rateLimitState = new RateLimitState();
        interceptor.rateLimitEnabled = true;

        HttpHeaders headers = mock(HttpHeaders.class);
        InvocationContext ctx = mock(InvocationContext.class);
        when(ctx.getParameters()).thenReturn(new Object[] { headers });
        when(ctx.getMethod()).thenReturn(RateLimitTestResource.class
                .getMethod("withParams", HttpHeaders.class, RoutingContext.class));
        when(ctx.proceed()).thenReturn(Response.ok().build());

        interceptor.rateLimit(ctx);
        interceptor.rateLimit(ctx);

        WebApplicationException ex = assertThrows(WebApplicationException.class,
                () -> interceptor.rateLimit(ctx));
        assertEquals(429, ex.getResponse().getStatus());
        assertEquals(1, interceptor.rateLimitState.size());
    }

    @Test
    void contactEndpointIsRateLimited() {
        String body = """
            {
              "name": "Rate Limiter",
              "country": "Switzerland",
              "email": "rate@example.com",
              "query": "Testing the rate limit."
            }
            """;

        for (int i = 0; i < 5; i++) {
            given()
                .contentType("application/json")
                .header("X-Forwarded-For", "198.51.100.99")
                .body(body)
                .when()
                .post("/public/contact")
                .then()
                .statusCode(201);
        }

        given()
            .contentType("application/json")
            .header("X-Forwarded-For", "198.51.100.99")
            .body(body)
            .when()
            .post("/public/contact")
            .then()
            .statusCode(429);
    }
}
