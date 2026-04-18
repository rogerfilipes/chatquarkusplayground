package com.rogerfilipes.chatservice.command.handler;

import com.rogerfilipes.chatservice.command.model.ChangeStatus;
import com.rogerfilipes.chatservice.command.ClientReply;
import com.rogerfilipes.chatservice.command.CommandHandler;
import com.rogerfilipes.chatservice.presence.PresencePublisher;
import com.rogerfilipes.chatservice.presence.PresenceService;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ChangeStatusHandler implements CommandHandler<ChangeStatus> {

    private final PresenceService presence;
    private final PresencePublisher publisher;

    public ChangeStatusHandler(PresenceService presence, PresencePublisher publisher) {
        this.presence = presence;
        this.publisher = publisher;
    }

    @Override
    public Class<ChangeStatus> commandType() {
        return ChangeStatus.class;
    }

    @Override
    public void handle(ChangeStatus cmd, ClientReply reply) {
        publisher.publish(presence.changeSelectedStatus(cmd.getUserId(), cmd.getSelectedStatus()));
    }
}
