package com.rogerfilipes.chatservice.event;

import java.time.Instant;

public final class MessageAck implements Event {

    private final String clientMsgId;
    private final Long messageId;
    private final Long conversationId;
    private final Instant sentAt;

    public MessageAck(String clientMsgId, Long messageId, Long conversationId, Instant sentAt) {
        this.clientMsgId = clientMsgId;
        this.messageId = messageId;
        this.conversationId = conversationId;
        this.sentAt = sentAt;
    }

    @Override
    public EventType getType() {
        return EventType.MESSAGE_ACK;
    }

    public String getClientMsgId() {
        return clientMsgId;
    }

    public Long getMessageId() {
        return messageId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
