package com.codingbuddy.service.llm;

import com.codingbuddy.config.LlmConfig;
import com.codingbuddy.model.Message;
import com.codingbuddy.model.TokenUsage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.List;

@Slf4j
@Component
public class OpenAiProvider implements LlmProvider {

    private final LlmConfig.OpenAiConfig config;
    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public OpenAiProvider(LlmConfig llmConfig, WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.config = llmConfig.getOpenai();
        this.objectMapper = objectMapper;
        this.webClient = webClientBuilder
                .baseUrl(config.getBaseUrl())
                .defaultHeader("Authorization", "Bearer " + config.getApiKey())
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Override
    public String getProviderName() {
        return "openai";
    }

    @Override
    public LlmResponse chat(List<Message> messages) {
        try {
            String requestBody = buildRequestBody(messages, false);

            String response = webClient.post()
                    .uri("/chat/completions")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            return parseResponse(response);
        } catch (Exception e) {
            log.error("OpenAI API call failed", e);
            throw new RuntimeException("Failed to get response from OpenAI: " + e.getMessage(), e);
        }
    }

    @Override
    public Flux<String> chatStream(List<Message> messages) {
        try {
            String requestBody = buildRequestBody(messages, true);

            return webClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToFlux(String.class)
                    .filter(line -> !line.isBlank() && !line.equals("[DONE]"))
                    .map(this::extractStreamContent)
                    .filter(content -> content != null && !content.isEmpty());
        } catch (Exception e) {
            log.error("OpenAI streaming call failed", e);
            return Flux.error(new RuntimeException("Failed to stream from OpenAI: " + e.getMessage(), e));
        }
    }

    @Override
    public boolean isConfigured() {
        return config.getApiKey() != null && !config.getApiKey().isBlank();
    }

    private String buildRequestBody(List<Message> messages, boolean stream) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", config.getModel());
            root.put("stream", stream);

            ArrayNode messagesArray = root.putArray("messages");
            for (Message msg : messages) {
                ObjectNode msgNode = messagesArray.addObject();
                msgNode.put("role", msg.getRole().name().toLowerCase());
                msgNode.put("content", msg.getContent());
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("Failed to build request body", e);
        }
    }

    private LlmResponse parseResponse(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText();

            JsonNode usage = root.path("usage");
            TokenUsage tokenUsage = TokenUsage.of(
                    usage.path("prompt_tokens").asInt(0),
                    usage.path("completion_tokens").asInt(0)
            );

            return new LlmResponse(content, tokenUsage);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse OpenAI response", e);
        }
    }

    private String extractStreamContent(String line) {
        try {
            if (line.startsWith("data: ")) {
                line = line.substring(6);
            }
            if (line.equals("[DONE]") || line.isBlank()) {
                return null;
            }

            JsonNode root = objectMapper.readTree(line);
            JsonNode delta = root.path("choices").path(0).path("delta");
            return delta.path("content").asText("");
        } catch (Exception e) {
            log.debug("Failed to parse stream chunk: {}", line);
            return null;
        }
    }
}
