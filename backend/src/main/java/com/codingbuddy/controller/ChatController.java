package com.codingbuddy.controller;

import com.codingbuddy.model.ChatAction;
import com.codingbuddy.model.ChatRequest;
import com.codingbuddy.model.ChatResponse;
import com.codingbuddy.model.Message;
import com.codingbuddy.service.ChatService;
import com.codingbuddy.service.ConversationService;
import com.codingbuddy.service.LlmService;
import com.codingbuddy.service.RateLimitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final LlmService llmService;
    private final ConversationService conversationService;
    private final RateLimitService rateLimitService;

    /**
     * General chat endpoint
     */
    @PostMapping("/message")
    public ResponseEntity<ChatResponse> sendMessage(@Valid @RequestBody ChatRequest request) {
        log.info("Received chat message request: action={}", request.getAction());
        ChatResponse response = chatService.processRequest(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Explain code endpoint
     */
    @PostMapping("/explain")
    public ResponseEntity<ChatResponse> explainCode(@RequestBody Map<String, String> request) {
        String code = request.get("code");
        String language = request.get("language");
        log.info("Received explain request for language: {}", language);

        ChatResponse response = chatService.explainCode(code, language);
        return ResponseEntity.ok(response);
    }

    /**
     * Generate code examples endpoint
     */
    @PostMapping("/generate")
    public ResponseEntity<ChatResponse> generateExamples(@RequestBody Map<String, String> request) {
        String code = request.get("code");
        String language = request.get("language");
        log.info("Received generate examples request");

        ChatResponse response = chatService.generateExamples(code, language);
        return ResponseEntity.ok(response);
    }

    /**
     * Code review endpoint
     */
    @PostMapping("/review")
    public ResponseEntity<ChatResponse> reviewCode(@RequestBody Map<String, String> request) {
        String code = request.get("code");
        String language = request.get("language");
        log.info("Received code review request");

        ChatResponse response = chatService.reviewCode(code, language);
        return ResponseEntity.ok(response);
    }

    /**
     * Code optimization endpoint
     */
    @PostMapping("/optimize")
    public ResponseEntity<ChatResponse> optimizeCode(@RequestBody Map<String, String> request) {
        String code = request.get("code");
        String language = request.get("language");
        log.info("Received code optimization request");

        ChatResponse response = chatService.optimizeCode(code, language);
        return ResponseEntity.ok(response);
    }

    /**
     * Complexity analysis endpoint
     */
    @PostMapping("/complexity")
    public ResponseEntity<ChatResponse> analyzeComplexity(@RequestBody Map<String, String> request) {
        String code = request.get("code");
        String language = request.get("language");
        log.info("Received complexity analysis request");

        ChatResponse response = chatService.analyzeComplexity(code, language);
        return ResponseEntity.ok(response);
    }

    /**
     * Error explanation endpoint
     */
    @PostMapping("/explain-error")
    public ResponseEntity<ChatResponse> explainError(@RequestBody Map<String, String> request) {
        String code = request.get("code");
        String language = request.get("language");
        String errorMessage = request.get("errorMessage");
        log.info("Received error explanation request");

        ChatResponse response = chatService.explainError(code, language, errorMessage);
        return ResponseEntity.ok(response);
    }

    /**
     * Streaming endpoint using Server-Sent Events
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamResponse(@RequestBody ChatRequest request) {
        log.info("Received streaming request: action={}", request.getAction());
        return chatService.processRequestStream(request)
                .map(chunk -> chunk);
    }

    /**
     * Get current LLM provider
     */
    @GetMapping("/provider")
    public ResponseEntity<Map<String, Object>> getProvider() {
        return ResponseEntity.ok(Map.of(
                "active", llmService.getActiveProvider(),
                "available", llmService.getAvailableProviders()
        ));
    }

    /**
     * Switch LLM provider
     */
    @PostMapping("/provider")
    public ResponseEntity<Map<String, String>> switchProvider(@RequestBody Map<String, String> request) {
        String provider = request.get("provider");
        try {
            llmService.switchProvider(provider);
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "provider", provider
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", "error",
                    "message", e.getMessage()
            ));
        }
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        return ResponseEntity.ok(Map.of(
                "status", "healthy",
                "provider", llmService.getActiveProvider()
        ));
    }

    /**
     * Get conversation history for a session
     */
    @GetMapping("/history/{sessionId}")
    public ResponseEntity<List<Message>> getConversationHistory(@PathVariable String sessionId) {
        log.info("Getting conversation history for session: {}", sessionId);
        List<Message> history = chatService.getConversationHistory(sessionId);
        return ResponseEntity.ok(history);
    }

    /**
     * Clear conversation history for a session
     */
    @DeleteMapping("/history/{sessionId}")
    public ResponseEntity<Map<String, String>> clearConversation(@PathVariable String sessionId) {
        log.info("Clearing conversation for session: {}", sessionId);
        chatService.clearConversation(sessionId);
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Conversation cleared"
        ));
    }

    /**
     * Get session statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = conversationService.getStats();
        stats.put("activeProvider", llmService.getActiveProvider());
        return ResponseEntity.ok(stats);
    }

    /**
     * Get token usage for a session
     */
    @GetMapping("/usage/{sessionId}")
    public ResponseEntity<Map<String, Object>> getSessionUsage(@PathVariable String sessionId) {
        int tokensUsed = chatService.getSessionTokenUsage(sessionId);
        return ResponseEntity.ok(Map.of(
                "sessionId", sessionId,
                "tokensUsed", tokensUsed
        ));
    }

    /**
     * Get rate limit statistics
     */
    @GetMapping("/rate-limit/stats")
    public ResponseEntity<Map<String, Object>> getRateLimitStats() {
        return ResponseEntity.ok(rateLimitService.getStats());
    }

    /**
     * Get remaining tokens for a client
     */
    @GetMapping("/rate-limit/tokens/{clientId}")
    public ResponseEntity<Map<String, Object>> getRemainingTokens(@PathVariable String clientId) {
        return ResponseEntity.ok(Map.of(
                "clientId", clientId,
                "remainingTokens", rateLimitService.getRemainingTokens(clientId),
                "usedTokens", rateLimitService.getCurrentTokenUsage(clientId)
        ));
    }
}
