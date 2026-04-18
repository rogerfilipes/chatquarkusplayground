package com.rogerfilipes.chatservice.conversation.model;

import com.rogerfilipes.chatservice.conversation.persistence.ConversationType;

import java.util.List;

public final class CreateConversationRequest {

    private final ConversationType type;
    private final String name;
    private final List<String> memberIds;

    public CreateConversationRequest(ConversationType type, String name, List<String> memberIds) {
        this.type = type;
        this.name = name;
        this.memberIds = memberIds;
    }

    public ConversationType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public List<String> getMemberIds() {
        return memberIds;
    }
}
