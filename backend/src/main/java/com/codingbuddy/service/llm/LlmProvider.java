package com.codingbuddy.service.llm;

import com.codingbuddy.model.Message;
import com.codingbuddy.model.TokenUsage;
import reactor.core.publisher.Flux;

import java.util.List;

public interface LlmProvider {

    /**
     * Get the provider name (e.g., "openai", "claude", "gemini")
     */
    String getProviderName();

    /**
     * Send a chat completion request and get the full response
     */
    LlmResponse chat(List<Message> messages);

    /**
     * Send a chat completion request and stream the response
     */
    Flux<String> chatStream(List<Message> messages);

    /**
     * Check if the provider is properly configured
     */
    boolean isConfigured();

    /**
     * Response wrapper for LLM responses
     */
    record LlmResponse(String content, TokenUsage tokenUsage) {}
}
