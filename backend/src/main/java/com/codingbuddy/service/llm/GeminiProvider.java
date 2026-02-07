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
public class GeminiProvider implements LlmProvider {

    private final LlmConfig.GeminiConfig config;
    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public GeminiProvider(LlmConfig llmConfig, WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.config = llmConfig.getGemini();
        this.objectMapper = objectMapper;
        this.webClient = webClientBuilder
                .baseUrl(config.getBaseUrl())
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Override
    public String getProviderName() {
        return "gemini";
    }

    @Override
    public LlmResponse chat(List<Message> messages) {
        try {
            String requestBody = buildRequestBody(messages);
            String url = "/models/" + config.getModel() + ":generateContent?key=" + config.getApiKey();

            String response = webClient.post()
                    .uri(url)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            return parseResponse(response);
        } catch (Exception e) {
            log.error("Gemini API call failed", e);
            throw new RuntimeException("Failed to get response from Gemini: " + e.getMessage(), e);
        }
    }

    @Override
    public Flux<String> chatStream(List<Message> messages) {
        try {
            String requestBody = buildRequestBody(messages);
            String url = "/models/" + config.getModel() + ":streamGenerateContent?key=" + config.getApiKey();

            return webClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToFlux(String.class)
                    .filter(line -> !line.isBlank())
                    .map(this::extractStreamContent)
                    .filter(content -> content != null && !content.isEmpty());
        } catch (Exception e) {
            log.error("Gemini streaming call failed", e);
            return Flux.error(new RuntimeException("Failed to stream from Gemini: " + e.getMessage(), e));
        }
    }

    @Override
    public boolean isConfigured() {
        return config.getApiKey() != null && !config.getApiKey().isBlank();
    }

    private String buildRequestBody(List<Message> messages) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            ArrayNode contents = root.putArray("contents");

            // Combine system message with first user message
            String systemPrefix = messages.stream()
                    .filter(m -> m.getRole() == Message.Role.SYSTEM)
                    .findFirst()
                    .map(m -> m.getContent() + "\n\n")
                    .orElse("");

            boolean firstUser = true;
            for (Message msg : messages) {
                if (msg.getRole() == Message.Role.SYSTEM) {
                    continue;
                }

                ObjectNode contentNode = contents.addObject();
                contentNode.put("role", msg.getRole() == Message.Role.ASSISTANT ? "model" : "user");

                ArrayNode parts = contentNode.putArray("parts");
                ObjectNode textPart = parts.addObject();

                String content = msg.getContent();
                if (firstUser && msg.getRole() == Message.Role.USER && !systemPrefix.isEmpty()) {
                    content = systemPrefix + content;
                    firstUser = false;
                }
                textPart.put("text", content);
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("Failed to build request body", e);
        }
    }

    private LlmResponse parseResponse(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode candidates = root.path("candidates");

            if (candidates.isArray() && candidates.size() > 0) {
                JsonNode content = candidates.get(0).path("content");
                JsonNode parts = content.path("parts");

                StringBuilder text = new StringBuilder();
                if (parts.isArray()) {
                    for (JsonNode part : parts) {
                        text.append(part.path("text").asText());
                    }
                }

                // Gemini returns token count differently
                JsonNode usageMetadata = root.path("usageMetadata");
                TokenUsage tokenUsage = TokenUsage.of(
                        usageMetadata.path("promptTokenCount").asInt(0),
                        usageMetadata.path("candidatesTokenCount").asInt(0)
                );

                return new LlmResponse(text.toString(), tokenUsage);
            }

            return new LlmResponse("", TokenUsage.of(0, 0));
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Gemini response", e);
        }
    }

    private String extractStreamContent(String line) {
        try {
            JsonNode root = objectMapper.readTree(line);
            JsonNode candidates = root.path("candidates");

            if (candidates.isArray() && candidates.size() > 0) {
                JsonNode parts = candidates.get(0).path("content").path("parts");
                if (parts.isArray() && parts.size() > 0) {
                    return parts.get(0).path("text").asText("");
                }
            }

            return null;
        } catch (Exception e) {
            log.debug("Failed to parse stream chunk: {}", line);
            return null;
        }
    }
}
