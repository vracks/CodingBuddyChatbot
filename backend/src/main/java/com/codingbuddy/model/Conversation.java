package com.codingbuddy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Conversation {

    private String sessionId;

    @Builder.Default
    private List<Message> messages = new ArrayList<>();

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant lastActivityAt = Instant.now();

    @Builder.Default
    private AtomicInteger totalTokensUsed = new AtomicInteger(0);

    public void addMessage(Message message) {
        messages.add(message);
        lastActivityAt = Instant.now();
    }

    public void addTokensUsed(int tokens) {
        totalTokensUsed.addAndGet(tokens);
    }

    public int getMessageCount() {
        return messages.size();
    }

    public List<Message> getRecentMessages(int limit) {
        if (messages.size() <= limit) {
            return new ArrayList<>(messages);
        }
        return new ArrayList<>(messages.subList(messages.size() - limit, messages.size()));
    }
}
