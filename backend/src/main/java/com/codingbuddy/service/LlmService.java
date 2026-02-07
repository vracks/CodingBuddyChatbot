package com.codingbuddy.service;

import com.codingbuddy.config.LlmConfig;
import com.codingbuddy.model.Message;
import com.codingbuddy.service.llm.ClaudeProvider;
import com.codingbuddy.service.llm.GeminiProvider;
import com.codingbuddy.service.llm.LlmProvider;
import com.codingbuddy.service.llm.OpenAiProvider;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class LlmService {

    private final LlmConfig config;
    private final Map<String, LlmProvider> providers = new HashMap<>();
    private LlmProvider activeProvider;

    public LlmService(LlmConfig config,
                      OpenAiProvider openAiProvider,
                      ClaudeProvider claudeProvider,
                      GeminiProvider geminiProvider) {
        this.config = config;

        providers.put("openai", openAiProvider);
        providers.put("claude", claudeProvider);
        providers.put("gemini", geminiProvider);
    }

    @PostConstruct
    public void init() {
        String providerName = config.getProvider().toLowerCase();
        activeProvider = providers.get(providerName);

        if (activeProvider == null) {
            log.warn("Unknown provider '{}', defaulting to OpenAI", providerName);
            activeProvider = providers.get("openai");
        }

        if (!activeProvider.isConfigured()) {
            log.warn("Active provider '{}' is not properly configured. Check API key.", providerName);
        } else {
            log.info("LLM Service initialized with provider: {}", activeProvider.getProviderName());
        }
    }

    public LlmProvider.LlmResponse chat(List<Message> messages) {
        validateProvider();
        return activeProvider.chat(messages);
    }

    public Flux<String> chatStream(List<Message> messages) {
        validateProvider();
        return activeProvider.chatStream(messages);
    }

    public void switchProvider(String providerName) {
        LlmProvider provider = providers.get(providerName.toLowerCase());
        if (provider == null) {
            throw new IllegalArgumentException("Unknown provider: " + providerName);
        }
        if (!provider.isConfigured()) {
            throw new IllegalStateException("Provider '" + providerName + "' is not configured. Check API key.");
        }
        this.activeProvider = provider;
        log.info("Switched to provider: {}", providerName);
    }

    public String getActiveProvider() {
        return activeProvider.getProviderName();
    }

    public List<String> getAvailableProviders() {
        return providers.entrySet().stream()
                .filter(e -> e.getValue().isConfigured())
                .map(Map.Entry::getKey)
                .toList();
    }

    private void validateProvider() {
        if (!activeProvider.isConfigured()) {
            throw new IllegalStateException(
                    "Provider '" + activeProvider.getProviderName() + "' is not configured. " +
                    "Please set the appropriate API key environment variable."
            );
        }
    }
}
