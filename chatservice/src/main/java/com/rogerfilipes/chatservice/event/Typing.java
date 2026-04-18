package com.rogerfilipes.chatservice.event;

public final class Typing implements Event {

    private final Long conversationId;
    private final String userId;
    private final String state;

    public Typing(Long conversationId, String userId, String state) {
        this.conversationId = conversationId;
        this.userId = userId;
        this.state = state;
    }

    @Override
    public EventType getType() {
        return EventType.TYPING;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public String getUserId() {
        return userId;
    }

    public String getState() {
        return state;
    }
}
