package com.codingbuddy.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "llm")
public class LlmConfig {

    private String provider = "openai";
    private OpenAiConfig openai = new OpenAiConfig();
    private ClaudeConfig claude = new ClaudeConfig();
    private GeminiConfig gemini = new GeminiConfig();

    @Data
    public static class OpenAiConfig {
        private String apiKey;
        private String model = "gpt-4o";
        private String baseUrl = "https://api.openai.com/v1";
    }

    @Data
    public static class ClaudeConfig {
        private String apiKey;
        private String model = "claude-sonnet-4-20250514";
        private String baseUrl = "https://api.anthropic.com/v1";
    }

    @Data
    public static class GeminiConfig {
        private String apiKey;
        private String model = "gemini-pro";
        private String baseUrl = "https://generativelanguage.googleapis.com/v1beta";
    }
}
