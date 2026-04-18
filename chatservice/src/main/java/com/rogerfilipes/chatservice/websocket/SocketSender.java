package com.rogerfilipes.chatservice.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rogerfilipes.chatservice.event.Event;

import io.quarkus.logging.Log;
import io.quarkus.websockets.next.WebSocketConnection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class SocketSender {

    @Inject
    ObjectMapper mapper;

    public void send(WebSocketConnection connection, Event event) {
        String json = serialize(event);
        connection.sendText(json).subscribe().with(
            ignored -> {
            },
            failure -> Log.warnf(failure, "Failed to push event to connection %s", connection.id()));
    }

    private String serialize(Event event) {
        try {
            return mapper.writeValueAsString(event);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize event", e);
        }
    }
}
