package com.rogerfilipes.chatservice.websocket;

import io.quarkus.websockets.next.OnClose;
import io.quarkus.websockets.next.OnOpen;
import io.quarkus.websockets.next.OnTextMessage;
import io.quarkus.websockets.next.WebSocket;
import io.quarkus.websockets.next.WebSocketConnection;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import com.rogerfilipes.chatservice.command.ClientReply;
import com.rogerfilipes.chatservice.command.CommandCodec;
import com.rogerfilipes.chatservice.command.CommandDispatcher;
import com.rogerfilipes.chatservice.command.model.Connect;
import com.rogerfilipes.chatservice.command.model.Disconnect;

@WebSocket(path = "/chat/{userId}")
public class ChatSocket {

    @Inject
    WebSocketConnection connection;

    @Inject
    CommandDispatcher dispatcher;

    @Inject
    CommandCodec codec;

    @Inject
    SocketSender sender;

    @Inject
    LocalConnections localConnections;

    @ConfigProperty(name = "chat.node.id")
    String nodeId;

    @OnOpen
    @RunOnVirtualThread
    public void onOpen() {
        localConnections.add(userId(), connection.id());
        dispatcher.dispatch(new Connect(userId(), connection.id(), nodeId), reply());
    }

    @OnTextMessage
    @RunOnVirtualThread
    public void onMessage(String raw) {
        codec.decode(userId(), raw).ifPresent(command -> dispatcher.dispatch(command, reply()));
    }

    @OnClose
    @RunOnVirtualThread
    public void onClose() {
        dispatcher.dispatch(new Disconnect(userId(), connection.id()), reply());
        localConnections.remove(userId(), connection.id());
    }

    private String userId() {
        return connection.pathParam("userId");
    }

    private ClientReply reply() {
        return event -> sender.send(connection, event);
    }
}
