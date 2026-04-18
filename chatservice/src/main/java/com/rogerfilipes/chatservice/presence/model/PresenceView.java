package com.rogerfilipes.chatservice.presence.model;

import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;

public final class PresenceView {

    private final VisibleStatus visibleStatus;

    public PresenceView(VisibleStatus visibleStatus) {
        this.visibleStatus = visibleStatus;
    }

    public VisibleStatus getVisibleStatus() {
        return visibleStatus;
    }
}
