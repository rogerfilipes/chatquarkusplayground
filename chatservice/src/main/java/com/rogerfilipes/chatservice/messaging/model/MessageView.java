package com.rogerfilipes.chatservice.messaging.model;

import java.time.Instant;

public final class MessageView {

    private final Long messageId;
    private final Long conversationId;
    private final String senderId;
    private final String content;
    private final Instant sentAt;
    private final long delivered;
    private final long read;
    private final long recipients;

    public MessageView(Long messageId, Long conversationId, String senderId, String content,
            Instant sentAt, long delivered, long read, long recipients) {
        this.messageId = messageId;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.content = content;
        this.sentAt = sentAt;
        this.delivered = delivered;
        this.read = read;
        this.recipients = recipients;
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

    public long getDelivered() {
        return delivered;
    }

    public long getRead() {
        return read;
    }

    public long getRecipients() {
        return recipients;
    }
}
