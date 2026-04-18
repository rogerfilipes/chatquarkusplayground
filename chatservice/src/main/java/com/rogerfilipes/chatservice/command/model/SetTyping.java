package com.rogerfilipes.chatservice.command.model;

import com.rogerfilipes.chatservice.command.Command;

public final class SetTyping implements Command {

    private final String userId;
    private final Long conversationId;
    private final String state;

    public SetTyping(String userId, Long conversationId, String state) {
        this.userId = userId;
        this.conversationId = conversationId;
        this.state = state;
    }

    public String getUserId() {
        return userId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public String getState() {
        return state;
    }
}
