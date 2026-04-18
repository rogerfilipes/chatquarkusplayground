package com.rogerfilipes.chatservice.event;

import com.rogerfilipes.chatservice.presence.persistence.SelectedStatus;
import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;

public final class SelfPresenceChanged implements Event {

    private final String userId;
    private final SelectedStatus selectedStatus;
    private final VisibleStatus visibleStatus;

    public SelfPresenceChanged(String userId, SelectedStatus selectedStatus, VisibleStatus visibleStatus) {
        this.userId = userId;
        this.selectedStatus = selectedStatus;
        this.visibleStatus = visibleStatus;
    }

    @Override
    public EventType getType() {
        return EventType.SELF_PRESENCE_CHANGED;
    }

    public String getUserId() {
        return userId;
    }

    public SelectedStatus getSelectedStatus() {
        return selectedStatus;
    }

    public VisibleStatus getVisibleStatus() {
        return visibleStatus;
    }
}
