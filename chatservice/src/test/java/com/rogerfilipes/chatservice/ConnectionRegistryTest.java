package com.rogerfilipes.chatservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rogerfilipes.chatservice.presence.ConnectionRegistry;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class ConnectionRegistryTest {

    @Inject
    ConnectionRegistry registry;

    @Inject
    RedisDataSource redis;

    @Test
    void countDoesNotTrustStaleSetMembers() {
        registry.register("cr-conn", "cr-live", "node-test");
        assertEquals(1, registry.countLiveConnections("cr-live"));

        redis.key(String.class).del("presence:connection:cr-conn");
        assertEquals(0, registry.countLiveConnections("cr-live"));
    }

    @Test
    void purgeFindsExpiredConnections() {
        registry.register("cr-conn2", "cr-purge", "node-test");
        redis.sortedSet(String.class).zadd("presence:expirations", 1.0, "cr-purge|cr-conn2");
        redis.key(String.class).del("presence:connection:cr-conn2");

        assertTrue(registry.purgeExpired().contains("cr-purge"),
            "the purge must surface a user whose connection TTL lapsed so presence can recompute");
    }
}
