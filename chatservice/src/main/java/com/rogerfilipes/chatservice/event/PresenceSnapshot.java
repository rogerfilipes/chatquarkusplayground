package com.rogerfilipes.chatservice.event;

import java.util.List;

import com.rogerfilipes.chatservice.presence.persistence.SelectedStatus;
import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;

public final class PresenceSnapshot implements Event {

    private final Self self;
    private final List<Friend> friends;

    public PresenceSnapshot(Self self, List<Friend> friends) {
        this.self = self;
        this.friends = friends;
    }

    @Override
    public EventType getType() {
        return EventType.PRESENCE_SNAPSHOT;
    }

    public Self getSelf() {
        return self;
    }

    public List<Friend> getFriends() {
        return friends;
    }

    public static final class Self {

        private final SelectedStatus selectedStatus;
        private final VisibleStatus visibleStatus;

        public Self(SelectedStatus selectedStatus, VisibleStatus visibleStatus) {
            this.selectedStatus = selectedStatus;
            this.visibleStatus = visibleStatus;
        }

        public SelectedStatus getSelectedStatus() {
            return selectedStatus;
        }

        public VisibleStatus getVisibleStatus() {
            return visibleStatus;
        }
    }

    public static final class Friend {

        private final String userId;
        private final VisibleStatus visibleStatus;

        public Friend(String userId, VisibleStatus visibleStatus) {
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
}
