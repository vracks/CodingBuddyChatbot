package com.codingbuddy.service;

import com.codingbuddy.config.RateLimitConfig;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Service
public class RateLimitService {

    private final RateLimitConfig config;
    private final Map<String, Bucket> rateLimitBuckets = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> dailyTokenUsage = new ConcurrentHashMap<>();
    private final AtomicInteger concurrentRequests = new AtomicInteger(0);

    public RateLimitService(RateLimitConfig config) {
        this.config = config;
    }

    /**
     * Check if request is allowed based on rate limiting
     */
    public boolean isRequestAllowed(String clientId) {
        if (!config.isEnabled()) {
            return true;
        }

        // Check concurrent requests
        if (concurrentRequests.get() >= config.getMaxConcurrentRequests()) {
            log.warn("Max concurrent requests reached");
            return false;
        }

        // Check rate limit bucket
        Bucket bucket = rateLimitBuckets.computeIfAbsent(clientId, this::createBucket);
        return bucket.tryConsume(1);
    }

    /**
     * Check if token usage is within daily limit
     */
    public boolean isWithinTokenLimit(String clientId, int estimatedTokens) {
        if (!config.isEnabled()) {
            return true;
        }

        AtomicLong usage = dailyTokenUsage.computeIfAbsent(clientId, k -> new AtomicLong(0));
        long currentUsage = usage.get();

        return (currentUsage + estimatedTokens) <= config.getTokensPerDay();
    }

    /**
     * Record token usage
     */
    public void recordTokenUsage(String clientId, int tokens) {
        dailyTokenUsage.computeIfAbsent(clientId, k -> new AtomicLong(0))
                .addAndGet(tokens);
        log.debug("Recorded {} tokens for client {}", tokens, clientId);
    }

    /**
     * Get remaining tokens for the day
     */
    public long getRemainingTokens(String clientId) {
        AtomicLong usage = dailyTokenUsage.get(clientId);
        if (usage == null) {
            return config.getTokensPerDay();
        }
        return Math.max(0, config.getTokensPerDay() - usage.get());
    }

    /**
     * Get current token usage
     */
    public long getCurrentTokenUsage(String clientId) {
        AtomicLong usage = dailyTokenUsage.get(clientId);
        return usage != null ? usage.get() : 0;
    }

    /**
     * Increment concurrent request counter
     */
    public void incrementConcurrent() {
        concurrentRequests.incrementAndGet();
    }

    /**
     * Decrement concurrent request counter
     */
    public void decrementConcurrent() {
        concurrentRequests.decrementAndGet();
    }

    /**
     * Get current concurrent request count
     */
    public int getConcurrentRequestCount() {
        return concurrentRequests.get();
    }

    /**
     * Create rate limit bucket for a client
     */
    private Bucket createBucket(String clientId) {
        Bandwidth limit = Bandwidth.classic(
                config.getRequestsPerMinute(),
                Refill.greedy(config.getRequestsPerMinute(), Duration.ofMinutes(1))
        );
        return Bucket.builder().addLimit(limit).build();
    }

    /**
     * Reset daily token usage (should be called at midnight)
     */
    public void resetDailyUsage() {
        dailyTokenUsage.clear();
        log.info("Daily token usage reset");
    }

    /**
     * Get rate limit statistics
     */
    public Map<String, Object> getStats() {
        return Map.of(
                "enabled", config.isEnabled(),
                "requestsPerMinute", config.getRequestsPerMinute(),
                "tokensPerDay", config.getTokensPerDay(),
                "maxConcurrentRequests", config.getMaxConcurrentRequests(),
                "currentConcurrentRequests", concurrentRequests.get(),
                "activeClients", rateLimitBuckets.size()
        );
    }
}
