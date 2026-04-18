package com.rogerfilipes.chatservice.presence;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;

import com.rogerfilipes.chatservice.contact.persistence.FriendshipRepository;
import com.rogerfilipes.chatservice.event.FriendPresenceChanged;
import com.rogerfilipes.chatservice.event.SelfPresenceChanged;
import com.rogerfilipes.chatservice.presence.model.PresenceChange;
import com.rogerfilipes.chatservice.routing.RouterPublisher;

@ApplicationScoped
public class PresencePublisher {

    private final FriendshipRepository friendships;
    private final RouterPublisher router;

    public PresencePublisher(FriendshipRepository friendships, RouterPublisher router) {
        this.friendships = friendships;
        this.router = router;
    }

    public void publish(PresenceChange change) {
        if (!change.isChanged()) {
            return;
        }
        List<String> watchers = friendships.friendsOf(change.getUserId());
        if (!watchers.isEmpty()) {
            router.publish(
                new FriendPresenceChanged(change.getUserId(), change.getVisibleStatus()),
                watchers);
        }
        router.publish(
            new SelfPresenceChanged(change.getUserId(), change.getSelectedStatus(),
                change.getVisibleStatus()),
            List.of(change.getUserId()));
    }
}
