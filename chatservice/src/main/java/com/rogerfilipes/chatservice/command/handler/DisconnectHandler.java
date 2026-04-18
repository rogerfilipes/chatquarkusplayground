package com.rogerfilipes.chatservice.command.handler;

import com.rogerfilipes.chatservice.command.ClientReply;
import com.rogerfilipes.chatservice.command.CommandHandler;
import com.rogerfilipes.chatservice.command.model.Disconnect;
import com.rogerfilipes.chatservice.presence.ConnectionRegistry;
import com.rogerfilipes.chatservice.presence.PresencePublisher;
import com.rogerfilipes.chatservice.presence.PresenceService;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class DisconnectHandler implements CommandHandler<Disconnect> {

    private final ConnectionRegistry connections;
    private final PresenceService presence;
    private final PresencePublisher publisher;

    public DisconnectHandler(ConnectionRegistry connections, PresenceService presence,
                             PresencePublisher publisher) {
        this.connections = connections;
        this.presence = presence;
        this.publisher = publisher;
    }

    @Override
    public Class<Disconnect> commandType() {
        return Disconnect.class;
    }

    @Override
    public void handle(Disconnect cmd, ClientReply reply) {
        connections.deregister(cmd.getConnectionId(), cmd.getUserId());
        publisher.publish(presence.recompute(cmd.getUserId()));
        Log.infof("WebSocket close: user=%s connection=%s", cmd.getUserId(), cmd.getConnectionId());
    }
}
