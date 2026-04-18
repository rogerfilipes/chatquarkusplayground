package com.rogerfilipes.chatservice.command;

import java.util.Optional;

public enum CommandType {

    MESSAGE_SEND("message.send"),
    MESSAGE_READ("message.read"),
    TYPING("typing"),
    SYNC("sync"),
    STATUS_CHANGE("status.change");

    private final String value;

    CommandType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Optional<CommandType> fromValue(String value) {
        for (CommandType type : values()) {
            if (type.value.equals(value)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
