package com.rogerfilipes.chatservice.command.handler;

import com.rogerfilipes.chatservice.command.ClientReply;
import com.rogerfilipes.chatservice.command.CommandHandler;
import com.rogerfilipes.chatservice.command.model.Sync;
import com.rogerfilipes.chatservice.messaging.SyncService;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class SyncHandler implements CommandHandler<Sync> {

    private final SyncService sync;

    public SyncHandler(SyncService sync) {
        this.sync = sync;
    }

    @Override
    public Class<Sync> commandType() {
        return Sync.class;
    }

    @Override
    public void handle(Sync cmd, ClientReply reply) {
        sync.since(cmd.getUserId(), cmd.getAfterMessageId()).forEach(reply::send);
    }
}
