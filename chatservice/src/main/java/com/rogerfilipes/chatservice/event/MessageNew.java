package com.rogerfilipes.chatservice.event;

import java.time.Instant;

public final class MessageNew implements Event {

    private final Long messageId;
    private final Long conversationId;
    private final String senderId;
    private final String content;
    private final Instant sentAt;

    public MessageNew(Long messageId, Long conversationId, String senderId, String content, Instant sentAt) {
        this.messageId = messageId;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.content = content;
        this.sentAt = sentAt;
    }

    @Override
    public EventType getType() {
        return EventType.MESSAGE_NEW;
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
