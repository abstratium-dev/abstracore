package dev.abstratium.core.filter;

import java.util.Map;

import io.vertx.ext.web.RoutingContext;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Test-only JAX-RS resource with {@link RateLimited} declared at class level,
 * exercising the interceptor's fallback to the class annotation.
 */
@Path("/public/test/rate-limited-class")
@RateLimited(maxRequests = 1, windowSeconds = 60)
public class RateLimitClassLevelTestResource {

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response get(@Context HttpHeaders headers, @Context RoutingContext routingContext) {
        return Response.ok(Map.of("status", "ok")).build();
    }
}
