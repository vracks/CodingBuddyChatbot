package com.codingbuddy.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {

    private String sessionId;

    @NotBlank(message = "Code or message is required")
    private String code;

    private String language;

    @Builder.Default
    private ChatAction action = ChatAction.GENERAL;

    private String errorMessage;

    private String userMessage;
}
