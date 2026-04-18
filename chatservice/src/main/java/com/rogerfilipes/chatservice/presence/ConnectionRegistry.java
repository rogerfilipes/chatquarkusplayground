package com.rogerfilipes.chatservice.presence;

import java.time.Duration;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.hash.HashCommands;
import io.quarkus.redis.datasource.keys.KeyCommands;
import io.quarkus.redis.datasource.keys.TransactionalKeyCommands;
import io.quarkus.redis.datasource.set.SetCommands;
import io.quarkus.redis.datasource.sortedset.ScoreRange;
import io.quarkus.redis.datasource.sortedset.SortedSetCommands;
import io.quarkus.redis.datasource.sortedset.TransactionalSortedSetCommands;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class ConnectionRegistry {

    private static final String EXPIRATIONS = "presence:expirations";

    private final RedisDataSource redis;
    private final HashCommands<String, String, String> connectionHashes;
    private final SetCommands<String, String> userSets;
    private final SortedSetCommands<String, String> expirations;
    private final KeyCommands<String> keys;
    private final Duration connectionTtl;

    public ConnectionRegistry(RedisDataSource redis,
                              @ConfigProperty(name = "chat.presence.connection.ttl") Duration connectionTtl) {
        this.redis = redis;
        this.connectionHashes = redis.hash(String.class);
        this.userSets = redis.set(String.class);
        this.expirations = redis.sortedSet(String.class);
        this.keys = redis.key(String.class);
        this.connectionTtl = connectionTtl;
    }

    private static String connectionKey(String connId) {
        return "presence:connection:" + connId;
    }

    private static String userKey(String userId) {
        return "presence:user:" + userId + ":connections";
    }

    private static String member(String userId, String connId) {
        return userId + "|" + connId;
    }

    private long expiresAt() {
        return System.currentTimeMillis() + connectionTtl.toMillis();
    }

    public void register(String connId, String userId, String nodeId) {
        double score = expiresAt();
        redis.withTransaction(tx -> {
            // HSET presence:connection:<connId> userId <userId> nodeId <nodeId>
            tx.hash(String.class).hset(connectionKey(connId), Map.of("userId", userId, "nodeId", nodeId));
            // EXPIRE presence:connection:<connId> <ttl>
            tx.key(String.class).expire(connectionKey(connId), connectionTtl);
            // SADD presence:user:<userId>:connections <connId>
            tx.set(String.class).sadd(userKey(userId), connId);
            // ZADD presence:expirations <expiresAtMs> <userId>|<connId>
            tx.sortedSet(String.class).zadd(EXPIRATIONS, score, member(userId, connId));
        });
    }

    public void renew(Map<String, String> byConnId) {
        if (byConnId.isEmpty()) {
            return;
        }
        double score = expiresAt();
        redis.withTransaction(tx -> {
            TransactionalKeyCommands<String> txKeys = tx.key(String.class);
            TransactionalSortedSetCommands<String, String> txExpirations = tx.sortedSet(String.class);
            byConnId.forEach((connId, userId) -> {
                // EXPIRE presence:connection:<connId> <ttl>
                txKeys.expire(connectionKey(connId), connectionTtl);
                // ZADD presence:expirations <expiresAtMs> <userId>|<connId>
                txExpirations.zadd(EXPIRATIONS, score, member(userId, connId));
            });
        });
    }

    public void deregister(String connId, String userId) {
        redis.withTransaction(tx -> {
            // DEL presence:connection:<connId>
            tx.key(String.class).del(connectionKey(connId));
            // SREM presence:user:<userId>:connections <connId>
            tx.set(String.class).srem(userKey(userId), connId);
            // ZREM presence:expirations <userId>|<connId>
            tx.sortedSet(String.class).zrem(EXPIRATIONS, member(userId, connId));
        });
    }

    public int countLiveConnections(String userId) {
        int live = 0;
        // SMEMBERS presence:user:<userId>:connections
        for (String connId : userSets.smembers(userKey(userId))) {
            // EXISTS presence:connection:<connId>
            if (keys.exists(connectionKey(connId))) {
                live++;
            } else {
                // SREM presence:user:<userId>:connections <connId>
                userSets.srem(userKey(userId), connId);
                // ZREM presence:expirations <userId>|<connId>
                expirations.zrem(EXPIRATIONS, member(userId, connId));
            }
        }
        return live;
    }

    public Set<String> nodesFor(String userId) {
        Set<String> nodes = new HashSet<>();
        // SMEMBERS presence:user:<userId>:connections
        for (String connId : userSets.smembers(userKey(userId))) {
            // HGET presence:connection:<connId> nodeId
            String nodeId = connectionHashes.hget(connectionKey(connId), "nodeId");
            if (nodeId != null) {
                nodes.add(nodeId);
            }
        }
        return nodes;
    }

    public Set<String> purgeExpired() {
        long now = System.currentTimeMillis();
        Set<String> affected = new HashSet<>();
        // ZRANGEBYSCORE presence:expirations 0 <nowMs>
        for (String member : expirations.zrangebyscore(EXPIRATIONS, ScoreRange.from(0.0, (double) now))) {
            int sep = member.indexOf('|');
            if (sep < 0) {
                // ZREM presence:expirations <member>
                expirations.zrem(EXPIRATIONS, member);
                continue;
            }
            String userId = member.substring(0, sep);
            String connId = member.substring(sep + 1);
            // EXISTS presence:connection:<connId>
            if (!keys.exists(connectionKey(connId))) {
                // SREM presence:user:<userId>:connections <connId>
                userSets.srem(userKey(userId), connId);
                // ZREM presence:expirations <userId>|<connId>
                expirations.zrem(EXPIRATIONS, member);
                affected.add(userId);
            }
        }
        return affected;
    }
}
