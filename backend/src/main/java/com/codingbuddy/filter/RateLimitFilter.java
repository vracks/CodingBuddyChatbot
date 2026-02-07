package com.codingbuddy.filter;

import com.codingbuddy.service.RateLimitService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // Only apply to API endpoints
        if (!request.getRequestURI().startsWith("/api/chat")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Skip health check
        if (request.getRequestURI().endsWith("/health")) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientId = getClientId(request);

        // Check rate limit
        if (!rateLimitService.isRequestAllowed(clientId)) {
            log.warn("Rate limit exceeded for client: {}", clientId);
            sendErrorResponse(response, HttpStatus.TOO_MANY_REQUESTS,
                    "Rate limit exceeded. Please try again later.");
            return;
        }

        // Track concurrent requests
        try {
            rateLimitService.incrementConcurrent();
            filterChain.doFilter(request, response);
        } finally {
            rateLimitService.decrementConcurrent();
        }
    }

    private String getClientId(HttpServletRequest request) {
        // Try to get session ID from header or parameter
        String sessionId = request.getHeader("X-Session-ID");
        if (sessionId != null && !sessionId.isBlank()) {
            return sessionId;
        }

        // Fall back to IP address
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }

    private void sendErrorResponse(
            HttpServletResponse response,
            HttpStatus status,
            String message
    ) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> errorBody = Map.of(
                "status", status.value(),
                "error", status.getReasonPhrase(),
                "message", message
        );

        response.getWriter().write(objectMapper.writeValueAsString(errorBody));
    }
}
