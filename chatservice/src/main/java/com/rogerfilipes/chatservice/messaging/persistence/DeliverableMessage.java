package com.rogerfilipes.chatservice.messaging.persistence;

import java.time.Instant;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public final class DeliverableMessage {

    private final Long messageId;
    private final Long conversationId;
    private final String senderId;
    private final String content;
    private final Instant sentAt;

    public DeliverableMessage(Long messageId, Long conversationId, String senderId, String content, Instant sentAt) {
        this.messageId = messageId;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.content = content;
        this.sentAt = sentAt;
    }

    public Long getMessageId() {
        return messageId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getContent() {
        return content;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
