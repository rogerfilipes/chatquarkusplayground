package com.rogerfilipes.chatservice.presence;

import java.time.Instant;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import com.rogerfilipes.chatservice.event.Event;
import com.rogerfilipes.chatservice.event.PresenceSnapshot;
import com.rogerfilipes.chatservice.presence.model.PresenceChange;
import com.rogerfilipes.chatservice.presence.persistence.SelectedStatus;
import com.rogerfilipes.chatservice.presence.persistence.UserPresence;
import com.rogerfilipes.chatservice.presence.persistence.UserPresenceRepository;
import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;

@ApplicationScoped
public class PresenceService {

    private final UserPresenceRepository presence;
    private final ConnectionRegistry connections;

    public PresenceService(UserPresenceRepository presence, ConnectionRegistry connections) {
        this.presence = presence;
        this.connections = connections;
    }

    @Transactional
    public PresenceChange recompute(String userId) {
        presence.createIfAbsent(userId);
        UserPresence row = presence.findByUserId(userId);

        int live = connections.countLiveConnections(userId);
        VisibleStatus newVisible = PresenceRules.computeVisibleStatus(row.selectedStatus, live);
        if (newVisible == row.visibleStatus) {
            return PresenceChange.unchanged();
        }
        row.visibleStatus = newVisible;
        row.updatedAt = Instant.now();
        return PresenceChange.changed(userId, row.selectedStatus, newVisible);
    }

    @Transactional
    public PresenceChange changeSelectedStatus(String userId, SelectedStatus newSelected) {
        presence.createIfAbsent(userId);
        UserPresence row = presence.findByUserId(userId);

        int live = connections.countLiveConnections(userId);
        VisibleStatus newVisible = PresenceRules.computeVisibleStatus(newSelected, live);
        boolean changed = newSelected != row.selectedStatus || newVisible != row.visibleStatus;
        if (!changed) {
            return PresenceChange.unchanged();
        }
        row.selectedStatus = newSelected;
        row.visibleStatus = newVisible;
        row.updatedAt = Instant.now();
        return PresenceChange.changed(userId, newSelected, newVisible);
    }

    @Transactional
    public Event snapshot(String userId, List<String> friendIds) {
        presence.createIfAbsent(userId);
        UserPresence self = presence.findById(userId);
        PresenceSnapshot.Self selfBlock =
            new PresenceSnapshot.Self(self.selectedStatus, self.visibleStatus);
        List<PresenceSnapshot.Friend> friends = presence.snapshotFor(friendIds).stream()
            .map(f -> new PresenceSnapshot.Friend(f.getUserId(), f.getVisibleStatus()))
            .toList();
        return new PresenceSnapshot(selfBlock, friends);
    }

    @Transactional
    public UserPresence current(String userId) {
        return presence.findById(userId);
    }
}
