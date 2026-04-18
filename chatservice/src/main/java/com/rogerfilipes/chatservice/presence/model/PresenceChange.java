package com.rogerfilipes.chatservice.presence.model;

import com.rogerfilipes.chatservice.presence.persistence.SelectedStatus;
import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;

public final class PresenceChange {

    private final boolean changed;
    private final String userId;
    private final SelectedStatus selectedStatus;
    private final VisibleStatus visibleStatus;

    public PresenceChange(boolean changed, String userId, SelectedStatus selectedStatus,
            VisibleStatus visibleStatus) {
        this.changed = changed;
        this.userId = userId;
        this.selectedStatus = selectedStatus;
        this.visibleStatus = visibleStatus;
    }

    public static PresenceChange unchanged() {
        return new PresenceChange(false, null, null, null);
    }

    public static PresenceChange changed(String userId, SelectedStatus selected, VisibleStatus visible) {
        return new PresenceChange(true, userId, selected, visible);
    }

    public boolean isChanged() {
        return changed;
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
