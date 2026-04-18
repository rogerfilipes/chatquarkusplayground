package com.rogerfilipes.chatservice.event;

import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;

public final class FriendPresenceChanged implements Event {

    private final String userId;
    private final VisibleStatus visibleStatus;

    public FriendPresenceChanged(String userId, VisibleStatus visibleStatus) {
        this.userId = userId;
        this.visibleStatus = visibleStatus;
    }

    @Override
    public EventType getType() {
        return EventType.FRIEND_PRESENCE_CHANGED;
    }

    public String getUserId() {
        return userId;
    }

    public VisibleStatus getVisibleStatus() {
        return visibleStatus;
    }
}
