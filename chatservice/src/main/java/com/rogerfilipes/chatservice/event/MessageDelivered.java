package com.rogerfilipes.chatservice.event;

import java.time.Instant;

public final class MessageDelivered implements Event {

    private final Long messageId;
    private final Long conversationId;
    private final String userId;
    private final Instant deliveredAt;

    public MessageDelivered(Long messageId, Long conversationId, String userId, Instant deliveredAt) {
        this.messageId = messageId;
        this.conversationId = conversationId;
        this.userId = userId;
        this.deliveredAt = deliveredAt;
    }

    @Override
    public EventType getType() {
        return EventType.MESSAGE_DELIVERED;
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

    public Instant getDeliveredAt() {
        return deliveredAt;
    }
}
