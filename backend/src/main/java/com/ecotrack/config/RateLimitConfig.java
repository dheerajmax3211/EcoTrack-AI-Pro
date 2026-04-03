package com.ecotrack.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class RateLimitConfig extends OncePerRequestFilter implements Ordered {

    private int authenticatedCapacity;
    private int authenticatedRefillTokens;
    private int authenticatedRefillMinutes;
    private int unauthenticatedCapacity;
    private int unauthenticatedRefillTokens;
    private int unauthenticatedRefillMinutes;
    private int aiCapacity;
    private int aiRefillTokens;
    private int aiRefillMinutes;

    public void setAuthenticatedCapacity(int authenticatedCapacity) { this.authenticatedCapacity = authenticatedCapacity; }
    public void setAuthenticatedRefillTokens(int authenticatedRefillTokens) { this.authenticatedRefillTokens = authenticatedRefillTokens; }
    public void setAuthenticatedRefillMinutes(int authenticatedRefillMinutes) { this.authenticatedRefillMinutes = authenticatedRefillMinutes; }
    public void setUnauthenticatedCapacity(int unauthenticatedCapacity) { this.unauthenticatedCapacity = unauthenticatedCapacity; }
    public void setUnauthenticatedRefillTokens(int unauthenticatedRefillTokens) { this.unauthenticatedRefillTokens = unauthenticatedRefillTokens; }
    public void setUnauthenticatedRefillMinutes(int unauthenticatedRefillMinutes) { this.unauthenticatedRefillMinutes = unauthenticatedRefillMinutes; }
    public void setAiCapacity(int aiCapacity) { this.aiCapacity = aiCapacity; }
    public void setAiRefillTokens(int aiRefillTokens) { this.aiRefillTokens = aiRefillTokens; }
    public void setAiRefillMinutes(int aiRefillMinutes) { this.aiRefillMinutes = aiRefillMinutes; }

    private final Map<String, Bucket> userBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> ipBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> aiBuckets = new ConcurrentHashMap<>();

    private Bucket resolveBucket(Map<String, Bucket> buckets, String key, int capacity, int refillTokens, int refillMinutes) {
        return buckets.computeIfAbsent(key, k -> {
            Refill refill = Refill.greedy(refillTokens, Duration.ofMinutes(refillMinutes));
            Bandwidth limit = Bandwidth.classic(capacity, refill);
            return Bucket.builder().addLimit(limit).build();
        });
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String uri = request.getRequestURI();
        String clientIp = getClientIp(request);
        boolean isAiEndpoint = uri.startsWith("/api/v1/ai") || uri.startsWith("/api/v1/analyze");
        boolean isAuthenticated = request.getUserPrincipal() != null;

        Bucket bucket;
        int retryAfterSeconds;

        if (isAiEndpoint) {
            bucket = resolveBucket(aiBuckets, clientIp, aiCapacity, aiRefillTokens, aiRefillMinutes);
            retryAfterSeconds = aiRefillMinutes * 60;
        } else if (isAuthenticated) {
            String username = request.getUserPrincipal().getName();
            bucket = resolveBucket(userBuckets, username, authenticatedCapacity, authenticatedRefillTokens, authenticatedRefillMinutes);
            retryAfterSeconds = authenticatedRefillMinutes * 60;
        } else {
            bucket = resolveBucket(ipBuckets, clientIp, unauthenticatedCapacity, unauthenticatedRefillTokens, unauthenticatedRefillMinutes);
            retryAfterSeconds = unauthenticatedRefillMinutes * 60;
        }

        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
        } else {
            log.warn("Rate limit exceeded for {} at {}", isAuthenticated ? request.getUserPrincipal().getName() : clientIp, uri);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Too Many Requests\",\"retryAfter\":" + retryAfterSeconds + "}");
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isBlank()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }

    @Override
    public int getOrder() {
        return -200;
    }
}
