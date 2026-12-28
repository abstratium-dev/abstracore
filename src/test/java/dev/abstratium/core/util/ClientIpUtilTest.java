package dev.abstratium.core.util;

import io.quarkus.test.junit.QuarkusTest;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.net.SocketAddress;
import io.vertx.ext.web.RoutingContext;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests for ClientIpUtil.
 * Tests IP extraction from various HTTP headers set by reverse proxies.
 */
@QuarkusTest
public class ClientIpUtilTest {

    @Test
    void getClientIp_withXForwardedFor_returnsFirstIp() {
        ContainerRequestContext requestContext = mock(ContainerRequestContext.class);
        when(requestContext.getHeaderString("X-Forwarded-For")).thenReturn("203.0.113.195");

        String result = ClientIpUtil.getClientIp(requestContext);

        assertEquals("203.0.113.195", result);
    }

    @Test
    void getClientIp_withXForwardedForMultipleIps_returnsFirstIp() {
        ContainerRequestContext requestContext = mock(ContainerRequestContext.class);
        when(requestContext.getHeaderString("X-Forwarded-For"))
                .thenReturn("203.0.113.195, 70.41.3.18, 150.172.238.178");

        String result = ClientIpUtil.getClientIp(requestContext);

        assertEquals("203.0.113.195", result);
    }

    @Test
    void getClientIp_withXRealIpAndNoXForwardedFor_returnsXRealIp() {
        ContainerRequestContext requestContext = mock(ContainerRequestContext.class);
        when(requestContext.getHeaderString("X-Forwarded-For")).thenReturn(null);
        when(requestContext.getHeaderString("X-Real-IP")).thenReturn("198.51.100.42");

        String result = ClientIpUtil.getClientIp(requestContext);

        assertEquals("198.51.100.42", result);
    }

    @Test
    void getClientIp_withNoHeaders_returnsRemoteHost() {
        ContainerRequestContext requestContext = mock(ContainerRequestContext.class);
        when(requestContext.getHeaderString("X-Forwarded-For")).thenReturn(null);
        when(requestContext.getHeaderString("X-Real-IP")).thenReturn(null);
        UriInfo uriInfo = mock(UriInfo.class);
        when(uriInfo.getRequestUri()).thenReturn(URI.create("http://192.168.1.1/api/test"));
        when(requestContext.getUriInfo()).thenReturn(uriInfo);

        String result = ClientIpUtil.getClientIp(requestContext);

        assertEquals("192.168.1.1", result);
    }

    @Test
    void getClientIp_withEmptyXForwardedFor_fallsBackToXRealIp() {
        ContainerRequestContext requestContext = mock(ContainerRequestContext.class);
        when(requestContext.getHeaderString("X-Forwarded-For")).thenReturn("");
        when(requestContext.getHeaderString("X-Real-IP")).thenReturn("198.51.100.42");

        String result = ClientIpUtil.getClientIp(requestContext);

        assertEquals("198.51.100.42", result);
    }

    @Test
    void getClientIp_withEmptyXForwardedForAndEmptyXRealIp_fallsBackToRemoteHost() {
        ContainerRequestContext requestContext = mock(ContainerRequestContext.class);
        when(requestContext.getHeaderString("X-Forwarded-For")).thenReturn("");
        when(requestContext.getHeaderString("X-Real-IP")).thenReturn("");
        UriInfo uriInfo = mock(UriInfo.class);
        when(uriInfo.getRequestUri()).thenReturn(URI.create("http://10.0.0.1/health"));
        when(requestContext.getUriInfo()).thenReturn(uriInfo);

        String result = ClientIpUtil.getClientIp(requestContext);

        assertEquals("10.0.0.1", result);
    }

    @Test
    void getClientIp_withXForwardedForWithSpaces_trimsCorrectly() {
        ContainerRequestContext requestContext = mock(ContainerRequestContext.class);
        when(requestContext.getHeaderString("X-Forwarded-For"))
                .thenReturn("  203.0.113.195  , 70.41.3.18  ");

        String result = ClientIpUtil.getClientIp(requestContext);

        assertEquals("203.0.113.195", result);
    }

    // ═══════════════════════════════════════════════════════════
    // extractIpAddress(HttpHeaders, RoutingContext)
    // ═══════════════════════════════════════════════════════════

    @Test
    void extractIpAddress_withXForwardedFor_returnsFirstIp() {
        HttpHeaders headers = mock(HttpHeaders.class);
        when(headers.getHeaderString("X-Forwarded-For"))
                .thenReturn("203.0.113.195, 70.41.3.18");

        String result = ClientIpUtil.extractIpAddress(headers, null);

        assertEquals("203.0.113.195", result);
    }

    @Test
    void extractIpAddress_withXRealIp_returnsIt() {
        HttpHeaders headers = mock(HttpHeaders.class);
        when(headers.getHeaderString("X-Forwarded-For")).thenReturn(null);
        when(headers.getHeaderString("X-Real-IP")).thenReturn("198.51.100.42");

        String result = ClientIpUtil.extractIpAddress(headers, mock(RoutingContext.class));

        assertEquals("198.51.100.42", result);
    }

    @Test
    void extractIpAddress_withNoHeaders_returnsRemoteAddress() {
        HttpHeaders headers = mock(HttpHeaders.class);
        when(headers.getHeaderString("X-Forwarded-For")).thenReturn(null);
        when(headers.getHeaderString("X-Real-IP")).thenReturn(null);

        SocketAddress remote = SocketAddress.inetSocketAddress(443, "192.168.1.5");
        HttpServerRequest request = mock(HttpServerRequest.class);
        when(request.remoteAddress()).thenReturn(remote);
        RoutingContext routingContext = mock(RoutingContext.class);
        when(routingContext.request()).thenReturn(request);

        String result = ClientIpUtil.extractIpAddress(headers, routingContext);

        assertEquals("192.168.1.5", result);
    }

    @Test
    void extractIpAddress_withNoHeadersAndNullRoutingContext_returnsNull() {
        HttpHeaders headers = mock(HttpHeaders.class);
        when(headers.getHeaderString("X-Forwarded-For")).thenReturn("");
        when(headers.getHeaderString("X-Real-IP")).thenReturn(" ");

        String result = ClientIpUtil.extractIpAddress(headers, null);

        assertNull(result);
    }

    @Test
    void extractIpAddress_withNullRequest_returnsNull() {
        HttpHeaders headers = mock(HttpHeaders.class);
        RoutingContext routingContext = mock(RoutingContext.class);
        when(routingContext.request()).thenReturn(null);

        String result = ClientIpUtil.extractIpAddress(headers, routingContext);

        assertNull(result);
    }

    @Test
    void extractIpAddress_withNullRemoteAddress_returnsNull() {
        HttpHeaders headers = mock(HttpHeaders.class);
        HttpServerRequest request = mock(HttpServerRequest.class);
        when(request.remoteAddress()).thenReturn(null);
        RoutingContext routingContext = mock(RoutingContext.class);
        when(routingContext.request()).thenReturn(request);

        String result = ClientIpUtil.extractIpAddress(headers, routingContext);

        assertNull(result);
    }
}
