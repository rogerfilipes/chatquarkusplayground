package com.rogerfilipes.chatservice.event;

import com.fasterxml.jackson.annotation.JsonValue;

public enum EventType {

    MESSAGE_NEW("message.new"),
    MESSAGE_ACK("message.ack"),
    MESSAGE_DELIVERED("message.delivered"),
    MESSAGE_READ("message.read"),
    TYPING("typing"),
    ERROR("error"),
    FRIEND_PRESENCE_CHANGED("friend.presence.changed"),
    SELF_PRESENCE_CHANGED("self.presence.changed"),
    CONTACT_ADDED("contact.added"),
    CONTACT_REMOVED("contact.removed"),
    PRESENCE_SNAPSHOT("presence.snapshot");

    private final String value;

    EventType(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }
}
