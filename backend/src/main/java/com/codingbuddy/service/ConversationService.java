package com.codingbuddy.service;

import com.codingbuddy.model.Conversation;
import com.codingbuddy.model.Message;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class ConversationService {

    private final Map<String, Conversation> conversations = new ConcurrentHashMap<>();

    // Configuration
    private static final int MAX_MESSAGES_PER_CONVERSATION = 50;
    private static final Duration SESSION_TIMEOUT = Duration.ofHours(2);
    private static final int CONTEXT_WINDOW_SIZE = 10; // Number of recent messages to include in context

    /**
     * Get or create a conversation for a session
     */
    public Conversation getOrCreateConversation(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = UUID.randomUUID().toString();
        }

        final String finalSessionId = sessionId;
        return conversations.computeIfAbsent(finalSessionId, id -> {
            log.debug("Creating new conversation for session: {}", id);
            return Conversation.builder()
                    .sessionId(id)
                    .messages(new ArrayList<>())
                    .build();
        });
    }

    /**
     * Get conversation by session ID
     */
    public Optional<Conversation> getConversation(String sessionId) {
        return Optional.ofNullable(conversations.get(sessionId));
    }

    /**
     * Add a message to a conversation
     */
    public void addMessage(String sessionId, Message message) {
        Conversation conversation = getOrCreateConversation(sessionId);

        // Trim old messages if conversation is too long
        if (conversation.getMessageCount() >= MAX_MESSAGES_PER_CONVERSATION) {
            trimConversation(conversation);
        }

        conversation.addMessage(message);
        log.debug("Added message to session {}: role={}, length={}",
                sessionId, message.getRole(), message.getContent().length());
    }

    /**
     * Get conversation history for context
     */
    public List<Message> getContextMessages(String sessionId) {
        Conversation conversation = conversations.get(sessionId);
        if (conversation == null) {
            return new ArrayList<>();
        }
        return conversation.getRecentMessages(CONTEXT_WINDOW_SIZE);
    }

    /**
     * Get all messages for a session
     */
    public List<Message> getAllMessages(String sessionId) {
        Conversation conversation = conversations.get(sessionId);
        if (conversation == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(conversation.getMessages());
    }

    /**
     * Clear conversation history for a session
     */
    public void clearConversation(String sessionId) {
        conversations.remove(sessionId);
        log.debug("Cleared conversation for session: {}", sessionId);
    }

    /**
     * Update token usage for a session
     */
    public void addTokenUsage(String sessionId, int tokens) {
        Conversation conversation = conversations.get(sessionId);
        if (conversation != null) {
            conversation.addTokensUsed(tokens);
        }
    }

    /**
     * Get total tokens used in a session
     */
    public int getTotalTokensUsed(String sessionId) {
        Conversation conversation = conversations.get(sessionId);
        return conversation != null ? conversation.getTotalTokensUsed().get() : 0;
    }

    /**
     * Get active session count
     */
    public int getActiveSessionCount() {
        return conversations.size();
    }

    /**
     * Trim old messages from conversation to prevent memory issues
     */
    private void trimConversation(Conversation conversation) {
        List<Message> messages = conversation.getMessages();
        int toRemove = messages.size() - MAX_MESSAGES_PER_CONVERSATION + 10;
        if (toRemove > 0) {
            messages.subList(0, toRemove).clear();
            log.debug("Trimmed {} messages from conversation {}", toRemove, conversation.getSessionId());
        }
    }

    /**
     * Cleanup expired sessions periodically
     */
    @Scheduled(fixedRate = 300000) // Every 5 minutes
    public void cleanupExpiredSessions() {
        Instant cutoff = Instant.now().minus(SESSION_TIMEOUT);
        int removedCount = 0;

        Iterator<Map.Entry<String, Conversation>> iterator = conversations.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Conversation> entry = iterator.next();
            if (entry.getValue().getLastActivityAt().isBefore(cutoff)) {
                iterator.remove();
                removedCount++;
            }
        }

        if (removedCount > 0) {
            log.info("Cleaned up {} expired sessions", removedCount);
        }
    }

    /**
     * Get session statistics
     */
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("activeSessions", conversations.size());

        int totalMessages = conversations.values().stream()
                .mapToInt(Conversation::getMessageCount)
                .sum();
        stats.put("totalMessages", totalMessages);

        int totalTokens = conversations.values().stream()
                .mapToInt(c -> c.getTotalTokensUsed().get())
                .sum();
        stats.put("totalTokensUsed", totalTokens);

        return stats;
    }
}
