package com.rogerfilipes.chatservice.event;

import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection(targets = {
    MessageNew.class,
    MessageDelivered.class,
    MessageRead.class,
    MessageAck.class,
    FriendPresenceChanged.class,
    SelfPresenceChanged.class,
    PresenceSnapshot.class,
    PresenceSnapshot.Self.class,
    PresenceSnapshot.Friend.class,
    Typing.class,
    ContactAdded.class,
    ContactRemoved.class,
    ErrorEvent.class,
    EventType.class,
})
final class NativeReflection {
    private NativeReflection() {
    }
}
