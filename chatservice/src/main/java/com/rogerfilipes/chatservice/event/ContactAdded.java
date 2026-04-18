package com.rogerfilipes.chatservice.event;

public final class ContactAdded implements Event {

    private final String userId;
    private final String displayName;

    public ContactAdded(String userId, String displayName) {
        this.userId = userId;
        this.displayName = displayName;
    }

    @Override
    public EventType getType() {
        return EventType.CONTACT_ADDED;
    }

    public String getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }
}
