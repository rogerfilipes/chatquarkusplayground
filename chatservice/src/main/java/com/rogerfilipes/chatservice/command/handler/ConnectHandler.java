package com.rogerfilipes.chatservice.command.handler;

import java.util.List;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;

import com.rogerfilipes.chatservice.command.ClientReply;
import com.rogerfilipes.chatservice.command.CommandHandler;
import com.rogerfilipes.chatservice.command.model.Connect;
import com.rogerfilipes.chatservice.contact.persistence.FriendshipRepository;
import com.rogerfilipes.chatservice.presence.ConnectionRegistry;
import com.rogerfilipes.chatservice.presence.PresencePublisher;
import com.rogerfilipes.chatservice.presence.PresenceService;
import com.rogerfilipes.chatservice.presence.model.PresenceChange;

@ApplicationScoped
public class ConnectHandler implements CommandHandler<Connect> {

    private final ConnectionRegistry connections;
    private final FriendshipRepository friendships;
    private final PresenceService presence;
    private final PresencePublisher publisher;

    public ConnectHandler(ConnectionRegistry connections, FriendshipRepository friendships,
                          PresenceService presence, PresencePublisher publisher) {
        this.connections = connections;
        this.friendships = friendships;
        this.presence = presence;
        this.publisher = publisher;
    }

    @Override
    public Class<Connect> commandType() {
        return Connect.class;
    }

    @Override
    public void handle(Connect cmd, ClientReply reply) {
        String userId = cmd.getUserId();
        connections.register(cmd.getConnectionId(), userId, cmd.getNodeId());

        List<String> friendIds = friendships.friendsOf(userId);

        PresenceChange change = presence.recompute(userId);
        reply.send(presence.snapshot(userId, friendIds));
        publisher.publish(change);

        Log.infof("WebSocket open: user=%s connection=%s node=%s", userId, cmd.getConnectionId(), cmd.getNodeId());
    }
}
