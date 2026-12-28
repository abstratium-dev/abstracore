package dev.abstratium.core.filter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.enterprise.util.Nonbinding;
import jakarta.interceptor.InterceptorBinding;

/**
 * Limits the number of invocations of the annotated resource method per client
 * IP within a sliding time window. Requests beyond the limit are rejected with
 * HTTP 429.
 *
 * <p>Enforced by {@link RateLimitInterceptor}, which locates the
 * {@code @Context HttpHeaders} and {@code @Context RoutingContext} method
 * parameters reflectively. Annotated methods must declare both parameters,
 * otherwise the rate limit is skipped and only a warning is logged.
 */
@Inherited
@InterceptorBinding
@Target({ ElementType.METHOD, ElementType.TYPE })
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimited {

    @Nonbinding
    int maxRequests() default 10;

    @Nonbinding
    int windowSeconds() default 60;
}
