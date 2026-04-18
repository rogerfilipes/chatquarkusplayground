package com.rogerfilipes.chatservice.event;

public final class ErrorEvent implements Event {

    private final String error;
    private final String clientMsgId;

    public ErrorEvent(String error, String clientMsgId) {
        this.error = error;
        this.clientMsgId = clientMsgId;
    }

    @Override
    public EventType getType() {
        return EventType.ERROR;
    }

    public String getError() {
        return error;
    }

    public String getClientMsgId() {
        return clientMsgId;
    }
}
