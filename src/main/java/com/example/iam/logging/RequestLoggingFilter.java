package com.example.iam.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
    private static final Set<String> SENSITIVE_QUERY_NAMES = Set.of(
            "password", "oldPassword", "newPassword", "access_token", "refresh_token", "client_secret", "token"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String requestId = request.getHeader("X-Request-Id");
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        MDC.put("requestId", requestId);
        response.setHeader("X-Request-Id", requestId);
        long start = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - start;
            log.info("http_request method={} uri={} query={} status={} durationMs={} requestId={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    sanitizeQuery(request.getQueryString()),
                    response.getStatus(),
                    duration,
                    requestId);
            MDC.clear();
        }
    }

    private String sanitizeQuery(String query) {
        if (query == null || query.isBlank()) return "";
        String sanitized = query;
        for (String key : SENSITIVE_QUERY_NAMES) {
            sanitized = sanitized.replaceAll("(?i)(" + key + ")=[^&]*", "$1=***");
        }
        return sanitized;
    }
}
