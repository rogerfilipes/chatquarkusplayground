package com.rogerfilipes.chatservice.command.model;

import com.rogerfilipes.chatservice.command.Command;

public final class Sync implements Command {

    private final String userId;
    private final Long afterMessageId;

    public Sync(String userId, Long afterMessageId) {
        this.userId = userId;
        this.afterMessageId = afterMessageId;
    }

    public String getUserId() {
        return userId;
    }

    public Long getAfterMessageId() {
        return afterMessageId;
    }
}
