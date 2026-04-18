package com.rogerfilipes.chatservice.event;

import java.time.Instant;

public final class MessageRead implements Event {

    private final Long messageId;
    private final Long conversationId;
    private final String userId;
    private final Instant readAt;

    public MessageRead(Long messageId, Long conversationId, String userId, Instant readAt) {
        this.messageId = messageId;
        this.conversationId = conversationId;
        this.userId = userId;
        this.readAt = readAt;
    }

    @Override
    public EventType getType() {
        return EventType.MESSAGE_READ;
    }

    public Long getMessageId() {
        return messageId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public String getUserId() {
        return userId;
    }

    public Instant getReadAt() {
        return readAt;
    }
}
