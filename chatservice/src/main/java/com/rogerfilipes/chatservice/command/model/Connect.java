package com.rogerfilipes.chatservice.command.model;

import com.rogerfilipes.chatservice.command.Command;

public final class Connect implements Command {

    private final String userId;
    private final String connectionId;
    private final String nodeId;

    public Connect(String userId, String connectionId, String nodeId) {
        this.userId = userId;
        this.connectionId = connectionId;
        this.nodeId = nodeId;
    }

    public String getUserId() {
        return userId;
    }

    public String getConnectionId() {
        return connectionId;
    }

    public String getNodeId() {
        return nodeId;
    }
}
