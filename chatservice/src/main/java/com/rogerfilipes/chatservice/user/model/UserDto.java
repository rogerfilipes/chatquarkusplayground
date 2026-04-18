package com.rogerfilipes.chatservice.user.model;

public final class UserDto {

    private final String id;
    private final String displayName;

    public UserDto(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }
}
