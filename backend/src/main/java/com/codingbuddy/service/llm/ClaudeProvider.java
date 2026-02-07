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
public class ClaudeProvider implements LlmProvider {

    private final LlmConfig.ClaudeConfig config;
    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public ClaudeProvider(LlmConfig llmConfig, WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.config = llmConfig.getClaude();
        this.objectMapper = objectMapper;
        this.webClient = webClientBuilder
                .baseUrl(config.getBaseUrl())
                .defaultHeader("x-api-key", config.getApiKey() != null ? config.getApiKey() : "")
                .defaultHeader("anthropic-version", "2023-06-01")
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Override
    public String getProviderName() {
        return "claude";
    }

    @Override
    public LlmResponse chat(List<Message> messages) {
        try {
            String requestBody = buildRequestBody(messages, false);

            String response = webClient.post()
                    .uri("/messages")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            return parseResponse(response);
        } catch (Exception e) {
            log.error("Claude API call failed", e);
            throw new RuntimeException("Failed to get response from Claude: " + e.getMessage(), e);
        }
    }

    @Override
    public Flux<String> chatStream(List<Message> messages) {
        try {
            String requestBody = buildRequestBody(messages, true);

            return webClient.post()
                    .uri("/messages")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToFlux(String.class)
                    .filter(line -> !line.isBlank())
                    .map(this::extractStreamContent)
                    .filter(content -> content != null && !content.isEmpty());
        } catch (Exception e) {
            log.error("Claude streaming call failed", e);
            return Flux.error(new RuntimeException("Failed to stream from Claude: " + e.getMessage(), e));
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
            root.put("max_tokens", 4096);
            root.put("stream", stream);

            // Extract system message if present
            String systemMessage = messages.stream()
                    .filter(m -> m.getRole() == Message.Role.SYSTEM)
                    .findFirst()
                    .map(Message::getContent)
                    .orElse(null);

            if (systemMessage != null) {
                root.put("system", systemMessage);
            }

            ArrayNode messagesArray = root.putArray("messages");
            for (Message msg : messages) {
                if (msg.getRole() != Message.Role.SYSTEM) {
                    ObjectNode msgNode = messagesArray.addObject();
                    msgNode.put("role", msg.getRole() == Message.Role.ASSISTANT ? "assistant" : "user");
                    msgNode.put("content", msg.getContent());
                }
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("Failed to build request body", e);
        }
    }

    private LlmResponse parseResponse(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode content = root.path("content");
            StringBuilder text = new StringBuilder();

            if (content.isArray()) {
                for (JsonNode block : content) {
                    if ("text".equals(block.path("type").asText())) {
                        text.append(block.path("text").asText());
                    }
                }
            }

            JsonNode usage = root.path("usage");
            TokenUsage tokenUsage = TokenUsage.of(
                    usage.path("input_tokens").asInt(0),
                    usage.path("output_tokens").asInt(0)
            );

            return new LlmResponse(text.toString(), tokenUsage);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Claude response", e);
        }
    }

    private String extractStreamContent(String line) {
        try {
            if (line.startsWith("data: ")) {
                line = line.substring(6);
            }
            if (line.isBlank()) {
                return null;
            }

            JsonNode root = objectMapper.readTree(line);
            String type = root.path("type").asText();

            if ("content_block_delta".equals(type)) {
                return root.path("delta").path("text").asText("");
            }

            return null;
        } catch (Exception e) {
            log.debug("Failed to parse stream chunk: {}", line);
            return null;
        }
    }
}
