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
 * Test-only JAX-RS resource exercising the generic {@link RateLimited}
 * interceptor: one correctly declared endpoint and one endpoint missing the
 * {@code @Context} parameters, which must be skipped with a warning.
 */
@Path("/public/test/rate-limited")
public class RateLimitTestResource {

    @GET
    @Path("/with-params")
    @RateLimited(maxRequests = 2, windowSeconds = 60)
    @Produces(MediaType.APPLICATION_JSON)
    public Response withParams(@Context HttpHeaders headers, @Context RoutingContext routingContext) {
        return Response.ok(Map.of("status", "ok")).build();
    }

    @GET
    @Path("/without-params")
    @RateLimited(maxRequests = 1, windowSeconds = 60)
    @Produces(MediaType.APPLICATION_JSON)
    public Response withoutParams() {
        return Response.ok(Map.of("status", "ok")).build();
    }
}
