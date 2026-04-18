package com.rogerfilipes.chatservice.websocket;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import io.quarkus.websockets.next.OpenConnections;
import io.quarkus.websockets.next.WebSocketConnection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class LocalConnections {

    @Inject
    OpenConnections connections;

    private final ConcurrentMap<String, Set<String>> connIdsByUser = new ConcurrentHashMap<>();

    public void add(String userId, String connectionId) {
        connIdsByUser.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(connectionId);
    }

    public void remove(String userId, String connectionId) {
        connIdsByUser.computeIfPresent(userId, (k, ids) -> {
            ids.remove(connectionId);
            return ids.isEmpty() ? null : ids;
        });
    }

    public List<WebSocketConnection> forUser(String userId) {
        Set<String> ids = connIdsByUser.get(userId);
        if (ids == null) {
            return List.of();
        }
        List<WebSocketConnection> result = new ArrayList<>(ids.size());
        for (String id : ids) {
            connections.findByConnectionId(id).ifPresent(result::add);
        }
        return result;
    }
}
