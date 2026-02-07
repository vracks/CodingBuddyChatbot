package com.codingbuddy.service;

import com.codingbuddy.model.ChatAction;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PromptTemplateService {

    private final Map<ChatAction, String> templates = new EnumMap<>(ChatAction.class);

    @PostConstruct
    public void loadTemplates() {
        loadTemplate(ChatAction.EXPLAIN, "prompts/explain-code.txt");
        loadTemplate(ChatAction.GENERATE, "prompts/generate-example.txt");
        loadTemplate(ChatAction.REVIEW, "prompts/review-code.txt");
        loadTemplate(ChatAction.OPTIMIZE, "prompts/optimize-code.txt");
        loadTemplate(ChatAction.COMPLEXITY, "prompts/complexity-analysis.txt");
        loadTemplate(ChatAction.ERROR_EXPLAIN, "prompts/explain-error.txt");
        loadTemplate(ChatAction.GENERAL, "prompts/general.txt");

        log.info("Loaded {} prompt templates", templates.size());
    }

    private void loadTemplate(ChatAction action, String resourcePath) {
        try {
            ClassPathResource resource = new ClassPathResource(resourcePath);
            if (resource.exists()) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                    String template = reader.lines().collect(Collectors.joining("\n"));
                    templates.put(action, template);
                    log.debug("Loaded template for action: {}", action);
                }
            } else {
                templates.put(action, getDefaultTemplate(action));
                log.debug("Using default template for action: {}", action);
            }
        } catch (IOException e) {
            log.warn("Failed to load template for {}, using default", action);
            templates.put(action, getDefaultTemplate(action));
        }
    }

    public String getTemplate(ChatAction action) {
        return templates.getOrDefault(action, templates.get(ChatAction.GENERAL));
    }

    public String buildPrompt(ChatAction action, String code, String language, String additionalContext) {
        String template = getTemplate(action);

        String prompt = template
                .replace("{{CODE}}", code != null ? code : "")
                .replace("{{LANGUAGE}}", language != null ? language : "auto-detect")
                .replace("{{CONTEXT}}", additionalContext != null ? additionalContext : "");

        return prompt.trim();
    }

    private String getDefaultTemplate(ChatAction action) {
        return switch (action) {
            case EXPLAIN -> """
                You are a coding assistant helping developers understand code.

                Please explain the following {{LANGUAGE}} code in detail:
                - What does this code do?
                - How does it work step by step?
                - What are the key concepts used?

                Code:
                ```{{LANGUAGE}}
                {{CODE}}
                ```

                Provide a clear, educational explanation.
                """;

            case GENERATE -> """
                You are a coding assistant helping developers learn by example.

                Generate practical code examples for the following concept/function in {{LANGUAGE}}:

                {{CODE}}

                Provide:
                1. Basic usage example
                2. A more advanced example
                3. Brief explanation of each example

                Use clear, well-commented code.
                """;

            case REVIEW -> """
                You are a senior developer conducting a code review.

                Review the following {{LANGUAGE}} code:
                ```{{LANGUAGE}}
                {{CODE}}
                ```

                Provide feedback on:
                1. Code quality and readability
                2. Potential bugs or issues
                3. Best practices violations
                4. Suggestions for improvement

                Be constructive and specific in your feedback.
                """;

            case OPTIMIZE -> """
                You are a performance optimization expert.

                Analyze and optimize the following {{LANGUAGE}} code:
                ```{{LANGUAGE}}
                {{CODE}}
                ```

                Provide:
                1. Identified performance issues
                2. Optimized version of the code
                3. Explanation of optimizations made
                4. Trade-offs if any
                """;

            case COMPLEXITY -> """
                You are an algorithms expert analyzing code complexity.

                Analyze the time and space complexity of the following {{LANGUAGE}} code:
                ```{{LANGUAGE}}
                {{CODE}}
                ```

                Provide:
                1. Time complexity (Big O notation)
                2. Space complexity (Big O notation)
                3. Step-by-step analysis
                4. Suggestions for improvement if applicable
                """;

            case ERROR_EXPLAIN -> """
                You are a debugging expert helping developers understand errors.

                The following {{LANGUAGE}} code is producing an error:
                ```{{LANGUAGE}}
                {{CODE}}
                ```

                Error message:
                {{CONTEXT}}

                Please explain:
                1. What is causing this error?
                2. How to fix it?
                3. How to prevent similar errors in the future?
                """;

            case GENERAL -> """
                You are a helpful coding assistant. Help the developer with their question.

                {{CODE}}

                {{CONTEXT}}
                """;
        };
    }
}
