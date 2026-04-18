package com.rogerfilipes.chatservice.command.model;

import com.rogerfilipes.chatservice.command.Command;

public final class MarkRead implements Command {

    private final String userId;
    private final Long conversationId;
    private final Long messageId;

    public MarkRead(String userId, Long conversationId, Long messageId) {
        this.userId = userId;
        this.conversationId = conversationId;
        this.messageId = messageId;
    }

    public String getUserId() {
        return userId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public Long getMessageId() {
        return messageId;
    }
}
