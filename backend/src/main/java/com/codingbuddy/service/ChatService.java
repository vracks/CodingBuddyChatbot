package com.codingbuddy.service;

import com.codingbuddy.model.*;
import com.codingbuddy.service.llm.LlmProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final LlmService llmService;
    private final PromptTemplateService promptTemplateService;
    private final ConversationService conversationService;

    private static final String SYSTEM_PROMPT = """
        You are Coding Buddy, an AI-powered coding assistant. You help developers:
        - Understand code by providing clear explanations
        - Learn by generating practical examples
        - Improve code quality through constructive reviews
        - Optimize code for better performance
        - Analyze time and space complexity
        - Debug errors with helpful explanations

        Always be helpful, accurate, and educational. Use markdown formatting for code blocks.
        When showing code, always specify the programming language for syntax highlighting.

        You have access to the conversation history and can reference previous discussions.
        """;

    public ChatResponse processRequest(ChatRequest request) {
        String sessionId = request.getSessionId() != null ? request.getSessionId() : UUID.randomUUID().toString();

        try {
            String userPrompt = promptTemplateService.buildPrompt(
                    request.getAction(),
                    request.getCode(),
                    request.getLanguage(),
                    request.getErrorMessage()
            );

            // Build messages with conversation history
            List<Message> messages = buildMessagesWithContext(sessionId, userPrompt);

            // Store user message
            conversationService.addMessage(sessionId, Message.user(userPrompt));

            LlmProvider.LlmResponse response = llmService.chat(messages);

            // Store assistant response
            conversationService.addMessage(sessionId, Message.assistant(response.content()));

            // Track token usage
            if (response.tokenUsage() != null) {
                conversationService.addTokenUsage(sessionId, response.tokenUsage().getTotalTokens());
            }

            String detectedLanguage = request.getLanguage() != null ?
                    request.getLanguage() : detectLanguage(request.getCode());

            return ChatResponse.success(
                    sessionId,
                    response.content(),
                    detectedLanguage,
                    response.tokenUsage()
            );

        } catch (Exception e) {
            log.error("Failed to process chat request", e);
            return ChatResponse.error(sessionId, "Failed to process request: " + e.getMessage());
        }
    }

    public Flux<String> processRequestStream(ChatRequest request) {
        String sessionId = request.getSessionId() != null ? request.getSessionId() : UUID.randomUUID().toString();

        try {
            String userPrompt = promptTemplateService.buildPrompt(
                    request.getAction(),
                    request.getCode(),
                    request.getLanguage(),
                    request.getErrorMessage()
            );

            // Build messages with conversation history
            List<Message> messages = buildMessagesWithContext(sessionId, userPrompt);

            // Store user message
            conversationService.addMessage(sessionId, Message.user(userPrompt));

            // Collect streamed response for storage
            StringBuilder responseBuilder = new StringBuilder();

            return llmService.chatStream(messages)
                    .doOnNext(chunk -> responseBuilder.append(chunk))
                    .doOnComplete(() -> {
                        // Store complete response
                        String fullResponse = responseBuilder.toString();
                        if (!fullResponse.isBlank()) {
                            conversationService.addMessage(sessionId, Message.assistant(fullResponse));
                        }
                    });

        } catch (Exception e) {
            log.error("Failed to process streaming request", e);
            return Flux.error(new RuntimeException("Failed to process request: " + e.getMessage()));
        }
    }

    /**
     * Build messages list with system prompt, conversation history, and current message
     */
    private List<Message> buildMessagesWithContext(String sessionId, String userPrompt) {
        List<Message> messages = new ArrayList<>();

        // Add system prompt
        messages.add(Message.system(SYSTEM_PROMPT));

        // Add conversation history for context
        List<Message> history = conversationService.getContextMessages(sessionId);
        messages.addAll(history);

        // Add current user message
        messages.add(Message.user(userPrompt));

        log.debug("Built context with {} history messages for session {}", history.size(), sessionId);

        return messages;
    }

    public ChatResponse explainCode(String code, String language) {
        ChatRequest request = ChatRequest.builder()
                .code(code)
                .language(language)
                .action(ChatAction.EXPLAIN)
                .build();
        return processRequest(request);
    }

    public ChatResponse generateExamples(String code, String language) {
        ChatRequest request = ChatRequest.builder()
                .code(code)
                .language(language)
                .action(ChatAction.GENERATE)
                .build();
        return processRequest(request);
    }

    public ChatResponse reviewCode(String code, String language) {
        ChatRequest request = ChatRequest.builder()
                .code(code)
                .language(language)
                .action(ChatAction.REVIEW)
                .build();
        return processRequest(request);
    }

    public ChatResponse optimizeCode(String code, String language) {
        ChatRequest request = ChatRequest.builder()
                .code(code)
                .language(language)
                .action(ChatAction.OPTIMIZE)
                .build();
        return processRequest(request);
    }

    public ChatResponse analyzeComplexity(String code, String language) {
        ChatRequest request = ChatRequest.builder()
                .code(code)
                .language(language)
                .action(ChatAction.COMPLEXITY)
                .build();
        return processRequest(request);
    }

    public ChatResponse explainError(String code, String language, String errorMessage) {
        ChatRequest request = ChatRequest.builder()
                .code(code)
                .language(language)
                .action(ChatAction.ERROR_EXPLAIN)
                .errorMessage(errorMessage)
                .build();
        return processRequest(request);
    }

    /**
     * Get conversation history for a session
     */
    public List<Message> getConversationHistory(String sessionId) {
        return conversationService.getAllMessages(sessionId);
    }

    /**
     * Clear conversation history for a session
     */
    public void clearConversation(String sessionId) {
        conversationService.clearConversation(sessionId);
    }

    /**
     * Get token usage for a session
     */
    public int getSessionTokenUsage(String sessionId) {
        return conversationService.getTotalTokensUsed(sessionId);
    }

    private String detectLanguage(String code) {
        if (code == null || code.isBlank()) {
            return "plaintext";
        }

        // Simple heuristic-based language detection
        String lowerCode = code.toLowerCase();

        if (lowerCode.contains("public class") || lowerCode.contains("private void") ||
                lowerCode.contains("system.out.println")) {
            return "java";
        }
        if (lowerCode.contains("def ") && lowerCode.contains(":") ||
                lowerCode.contains("import numpy") || lowerCode.contains("print(")) {
            return "python";
        }
        if (lowerCode.contains("function") || lowerCode.contains("const ") ||
                lowerCode.contains("let ") || lowerCode.contains("=>")) {
            if (lowerCode.contains(": string") || lowerCode.contains(": number") ||
                    lowerCode.contains("interface ") || lowerCode.contains("<t>")) {
                return "typescript";
            }
            return "javascript";
        }
        if (lowerCode.contains("#include") || lowerCode.contains("std::") ||
                lowerCode.contains("int main(")) {
            return "cpp";
        }
        if (lowerCode.contains("package main") || lowerCode.contains("func ") ||
                lowerCode.contains("fmt.")) {
            return "go";
        }
        if (lowerCode.contains("fn ") && lowerCode.contains("->") ||
                lowerCode.contains("let mut")) {
            return "rust";
        }

        return "plaintext";
    }
}
