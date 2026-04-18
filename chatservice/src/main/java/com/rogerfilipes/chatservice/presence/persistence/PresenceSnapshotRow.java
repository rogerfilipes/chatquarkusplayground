package com.rogerfilipes.chatservice.presence.persistence;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public final class PresenceSnapshotRow {

    private final String userId;
    private final VisibleStatus visibleStatus;

    public PresenceSnapshotRow(String userId, VisibleStatus visibleStatus) {
        this.userId = userId;
        this.visibleStatus = visibleStatus;
    }

    public String getUserId() {
        return userId;
    }

    public VisibleStatus getVisibleStatus() {
        return visibleStatus;
    }
}
