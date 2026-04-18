package com.rogerfilipes.chatservice.event;

public final class ContactRemoved implements Event {

    private final String userId;

    public ContactRemoved(String userId) {
        this.userId = userId;
    }

    @Override
    public EventType getType() {
        return EventType.CONTACT_REMOVED;
    }

    public String getUserId() {
        return userId;
    }
}
