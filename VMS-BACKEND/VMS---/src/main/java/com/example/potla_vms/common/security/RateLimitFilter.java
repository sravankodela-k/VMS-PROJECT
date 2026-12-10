package com.example.potla_vms.common.security;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.web.filter.OncePerRequestFilter;

import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.response.ErrorResponseWriter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Sliding-window rate limit (per client IP and endpoint) for the sensitive, unauthenticated
 * authentication endpoints: login, OTP verification, forgot/reset password.
 * In-memory: sufficient for a single instance; use a shared store if the app is scaled out.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    static final Set<String> LIMITED_PATHS = Set.of(
            "/api/auth/login", "/api/auth/verify-otp", "/api/auth/forgot-password", "/api/auth/reset-password",
            "/api/clients/register", "/api/vendors/register");

    private final AppProperties.RateLimit config;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private long lastCleanup = System.currentTimeMillis();

    public RateLimitFilter(AppProperties props) {
        this.config = props.rateLimit();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !config.enabled() || !"POST".equalsIgnoreCase(request.getMethod())
                || !LIMITED_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long now = System.currentTimeMillis();
        long windowMillis = config.windowSeconds() * 1000L;
        String key = request.getRemoteAddr() + "|" + request.getRequestURI();

        boolean allowed;
        long retryAfterSeconds = 0;
        Deque<Long> deque = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && now - deque.peekFirst() >= windowMillis) {
                deque.pollFirst();
            }
            if (deque.size() >= config.maxRequests()) {
                allowed = false;
                retryAfterSeconds = Math.max(1, (windowMillis - (now - deque.peekFirst()) + 999) / 1000);
            } else {
                deque.addLast(now);
                allowed = true;
            }
        }
        cleanup(now, windowMillis);

        if (!allowed) {
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            ErrorResponseWriter.write(response, 429, "RATE_LIMIT_EXCEEDED",
                    "Too many attempts. Please wait " + retryAfterSeconds + " seconds and try again.");
            return;
        }
        chain.doFilter(request, response);
    }

    private void cleanup(long now, long windowMillis) {
        if (now - lastCleanup < windowMillis) {
            return;
        }
        lastCleanup = now;
        hits.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                return e.getValue().isEmpty() || now - e.getValue().peekLast() >= windowMillis;
            }
        });
    }
}
