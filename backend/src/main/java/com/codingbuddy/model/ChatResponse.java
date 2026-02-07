package com.codingbuddy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    private String sessionId;
    private String response;
    private String detectedLanguage;
    private TokenUsage tokenUsage;
    private boolean success;
    private String errorMessage;

    public static ChatResponse success(String sessionId, String response, String language, TokenUsage usage) {
        return ChatResponse.builder()
                .sessionId(sessionId)
                .response(response)
                .detectedLanguage(language)
                .tokenUsage(usage)
                .success(true)
                .build();
    }

    public static ChatResponse error(String sessionId, String errorMessage) {
        return ChatResponse.builder()
                .sessionId(sessionId)
                .errorMessage(errorMessage)
                .success(false)
                .build();
    }
}
