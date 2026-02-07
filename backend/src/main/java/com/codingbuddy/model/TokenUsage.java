package com.codingbuddy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenUsage {

    private int promptTokens;
    private int completionTokens;
    private int totalTokens;

    public static TokenUsage of(int prompt, int completion) {
        return TokenUsage.builder()
                .promptTokens(prompt)
                .completionTokens(completion)
                .totalTokens(prompt + completion)
                .build();
    }
}
