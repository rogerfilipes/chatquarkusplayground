package com.rogerfilipes.chatservice.command.model;

import com.rogerfilipes.chatservice.command.Command;

public final class SendMessage implements Command {

    private final String userId;
    private final Long conversationId;
    private final String content;
    private final String clientMsgId;

    public SendMessage(String userId, Long conversationId, String content, String clientMsgId) {
        this.userId = userId;
        this.conversationId = conversationId;
        this.content = content;
        this.clientMsgId = clientMsgId;
    }

    public String getUserId() {
        return userId;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public String getContent() {
        return content;
    }

    public String getClientMsgId() {
        return clientMsgId;
    }
}
