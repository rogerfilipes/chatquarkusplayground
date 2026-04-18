package com.rogerfilipes.messagerouter.routing;

import java.util.HashSet;
import java.util.Set;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.hash.HashCommands;
import io.quarkus.redis.datasource.set.SetCommands;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class RouteRegistry {

    private final SetCommands<String, String> userSets;
    private final HashCommands<String, String, String> connectionHashes;

    public RouteRegistry(RedisDataSource redis) {
        this.userSets = redis.set(String.class);
        this.connectionHashes = redis.hash(String.class);
    }

    public Set<String> nodesFor(String userId) {
        Set<String> nodes = new HashSet<>();
        // SMEMBERS presence:user:<userId>:connections
        for (String connId : userSets.smembers("presence:user:" + userId + ":connections")) {
            // HGET presence:connection:<connId> nodeId
            String nodeId = connectionHashes.hget("presence:connection:" + connId, "nodeId");
            if (nodeId != null) {
                nodes.add(nodeId);
            }
        }
        return nodes;
    }
}
