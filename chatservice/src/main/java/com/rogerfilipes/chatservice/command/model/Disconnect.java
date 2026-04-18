package com.rogerfilipes.chatservice.command.model;

import com.rogerfilipes.chatservice.command.Command;

public final class Disconnect implements Command {

    private final String userId;
    private final String connectionId;

    public Disconnect(String userId, String connectionId) {
        this.userId = userId;
        this.connectionId = connectionId;
    }

    public String getUserId() {
        return userId;
    }

    public String getConnectionId() {
        return connectionId;
    }
}
