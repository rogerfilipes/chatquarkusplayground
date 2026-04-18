package com.rogerfilipes.chatservice.presence;

import com.rogerfilipes.chatservice.presence.persistence.SelectedStatus;
import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;

public final class PresenceRules {

    private PresenceRules() {
    }

    public static VisibleStatus computeVisibleStatus(SelectedStatus selected, int liveConnectionCount) {
        if (liveConnectionCount == 0) {
            return VisibleStatus.OFFLINE;
        }
        return switch (selected) {
            case ONLINE -> VisibleStatus.ONLINE;
            case AWAY -> VisibleStatus.AWAY;
            case BUSY -> VisibleStatus.BUSY;
            case INVISIBLE -> VisibleStatus.OFFLINE;
        };
    }
}
