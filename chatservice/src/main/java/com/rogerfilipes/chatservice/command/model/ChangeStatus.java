package com.rogerfilipes.chatservice.command.model;

import com.rogerfilipes.chatservice.command.Command;
import com.rogerfilipes.chatservice.presence.persistence.SelectedStatus;

public final class ChangeStatus implements Command {

    private final String userId;
    private final SelectedStatus selectedStatus;

    public ChangeStatus(String userId, SelectedStatus selectedStatus) {
        this.userId = userId;
        this.selectedStatus = selectedStatus;
    }

    public String getUserId() {
        return userId;
    }

    public SelectedStatus getSelectedStatus() {
        return selectedStatus;
    }
}
