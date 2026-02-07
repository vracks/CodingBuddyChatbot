package com.codingbuddy.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "rate-limit")
public class RateLimitConfig {

    private boolean enabled = true;
    private int requestsPerMinute = 20;
    private int tokensPerDay = 100000;
    private int maxConcurrentRequests = 5;
}
