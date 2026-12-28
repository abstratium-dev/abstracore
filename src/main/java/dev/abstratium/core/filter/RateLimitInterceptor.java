package dev.abstratium.core.filter;

import java.util.Map;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import dev.abstratium.core.util.ClientIpUtil;
import io.vertx.ext.web.RoutingContext;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Enforces {@link RateLimited} on JAX-RS resource methods. The client IP is
 * extracted from the {@code @Context HttpHeaders} and
 * {@code @Context RoutingContext} method parameters, which are located
 * reflectively in the invocation arguments. If {@code HttpHeaders} is missing
 * the check cannot be performed, a warning is logged and the request proceeds.
 */
@RateLimited
@Interceptor
@Priority(Interceptor.Priority.PLATFORM_BEFORE + 200)
public class RateLimitInterceptor {

    private static final Logger log = Logger.getLogger(RateLimitInterceptor.class);

    @Inject
    RateLimitState rateLimitState;

    @ConfigProperty(name = "rate-limit.enabled", defaultValue = "true")
    boolean rateLimitEnabled;

    @AroundInvoke
    Object rateLimit(InvocationContext ctx) throws Exception {
        if (!rateLimitEnabled) {
            return ctx.proceed();
        }

        HttpHeaders headers = null;
        RoutingContext routingContext = null;
        for (Object param : ctx.getParameters()) {
            if (param instanceof HttpHeaders h) {
                headers = h;
            } else if (param instanceof RoutingContext r) {
                routingContext = r;
            }
        }

        if (headers == null) {
            log.warnf("@RateLimited on %s.%s requires @Context HttpHeaders and @Context RoutingContext "
                    + "method parameters; skipping rate limit",
                    ctx.getMethod().getDeclaringClass().getSimpleName(), ctx.getMethod().getName());
            return ctx.proceed();
        }

        RateLimited rateLimited = resolveRateLimited(ctx);
        String ip = ClientIpUtil.extractIpAddress(headers, routingContext);
        String key = ctx.getMethod().getDeclaringClass().getSimpleName()
                + "#" + ctx.getMethod().getName() + ":" + (ip != null ? ip : "unknown");

        if (rateLimitState.isRateLimited(key, rateLimited.maxRequests(), rateLimited.windowSeconds())) {
            log.warnf("rate limit exceeded for %s from IP %s", key, ip);
            throw new WebApplicationException(Response.status(429)
                    .entity(Map.of("error", "Too many requests. Please try again later."))
                    .type(MediaType.APPLICATION_JSON)
                    .build());
        }

        return ctx.proceed();
    }

    private RateLimited resolveRateLimited(InvocationContext ctx) {
        RateLimited rateLimited = ctx.getMethod().getAnnotation(RateLimited.class);
        if (rateLimited == null) {
            rateLimited = ctx.getMethod().getDeclaringClass().getAnnotation(RateLimited.class);
        }
        return rateLimited;
    }
}
