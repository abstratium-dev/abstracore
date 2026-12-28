package dev.abstratium.core.util;

import io.vertx.ext.web.RoutingContext;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.HttpHeaders;

/**
 * Utility class for extracting client IP addresses from HTTP requests.
 * Handles requests behind reverse proxies (nginx, load balancers, etc.).
 */
public class ClientIpUtil {

    private ClientIpUtil() {
        // Utility class - prevent instantiation
    }

    /**
     * Get the client IP address from the request.
     * Checks X-Forwarded-For header first (for requests behind a proxy/load balancer).
     * 
     * @param requestContext the JAX-RS request context
     * @return the client IP address
     */
    public static String getClientIp(ContainerRequestContext requestContext) {
        // Check X-Forwarded-For header (set by reverse proxies)
        String forwardedFor = requestContext.getHeaderString("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            // X-Forwarded-For can contain multiple IPs, take the first one
            return forwardedFor.split(",")[0].trim();
        }
        
        // Check X-Real-IP header (set by some reverse proxies)
        String realIp = requestContext.getHeaderString("X-Real-IP");
        if (realIp != null && !realIp.isEmpty()) {
            return realIp;
        }
        
        // Fall back to remote address
        // Note: In production behind a reverse proxy, this will be the proxy's IP
        return requestContext.getUriInfo().getRequestUri().getHost();
    }

    /**
     * Get the client IP address from JAX-RS headers and the Vert.x routing context.
     * Checks X-Forwarded-For first (for requests behind a proxy/load balancer),
     * then X-Real-IP, and finally falls back to the remote address of the connection.
     *
     * @param headers the JAX-RS request headers
     * @param rc the Vert.x routing context (may be null)
     * @return the client IP address, or null if it cannot be determined
     */
    public static String extractIpAddress(HttpHeaders headers, RoutingContext rc) {
        // Check X-Forwarded-For header (set by reverse proxies)
        String forwardedFor = headers.getHeaderString("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            // X-Forwarded-For can contain multiple IPs, take the first one
            return forwardedFor.split(",")[0].trim();
        }

        // Check X-Real-IP header (set by some reverse proxies)
        String realIp = headers.getHeaderString("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp;
        }

        // Fall back to remote address
        // Note: In production behind a reverse proxy, this will be the proxy's IP
        if (rc != null && rc.request() != null && rc.request().remoteAddress() != null) {
            return rc.request().remoteAddress().host();
        }

        return null;
    }
}
