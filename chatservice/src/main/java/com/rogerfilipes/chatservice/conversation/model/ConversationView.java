package com.rogerfilipes.chatservice.conversation.model;

import com.rogerfilipes.chatservice.conversation.persistence.ConversationType;

import java.time.Instant;
import java.util.List;

public final class ConversationView {

    private final Long id;
    private final ConversationType type;
    private final String name;
    private final Instant createdAt;
    private final List<String> memberIds;

    public ConversationView(Long id, ConversationType type, String name, Instant createdAt, List<String> memberIds) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.createdAt = createdAt;
        this.memberIds = memberIds;
    }

    public Long getId() {
        return id;
    }

    public ConversationType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<String> getMemberIds() {
        return memberIds;
    }
}
