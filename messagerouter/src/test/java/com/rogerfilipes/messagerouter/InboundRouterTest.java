package com.rogerfilipes.messagerouter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.pubsub.PubSubCommands;
import io.quarkus.redis.datasource.stream.TransactionalStreamCommands;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class InboundRouterTest {

    @Inject
    RedisDataSource redis;

    @Inject
    ObjectMapper mapper;

    @Test
    void routesEventToTheRecipientsNode() throws Exception {
        PubSubCommands<String> pubsub = redis.pubsub(String.class);

        redis.set(String.class).sadd("presence:user:u1:connections", "conn-1");
        redis.hash(String.class).hset("presence:connection:conn-1", "nodeId", "nodeA");

        LinkedBlockingQueue<String> delivered = new LinkedBlockingQueue<>();
        PubSubCommands.RedisSubscriber subscriber = pubsub.subscribe("node:nodeA", delivered::add);
        try {
            String envelope = mapper.writeValueAsString(java.util.Map.of(
                "event", java.util.Map.of("type", "message.new", "messageId", 42),
                "recipients", java.util.List.of("u1")));
            redis.stream(String.class).xadd("router:inbound", java.util.Map.of("payload", envelope));

            String received = delivered.poll(10, TimeUnit.SECONDS);
            assertNotNull(received, "router did not forward to node:nodeA");

            JsonNode node = mapper.readTree(received);
            assertEquals("u1", node.get("userId").asText());
            assertEquals("message.new", node.get("event").get("type").asText());
            assertEquals(42, node.get("event").get("messageId").asInt());
        } finally {
            subscriber.unsubscribe();
            redis.set(String.class).srem("presence:user:u1:connections", "conn-1");
            redis.key(String.class).del("presence:connection:conn-1");
        }
    }

    @Test
    void reclaimsStalePendingEntryFromCrashedRouter() throws Exception {
        PubSubCommands<String> pubsub = redis.pubsub(String.class);

        redis.set(String.class).sadd("presence:user:u2:connections", "conn-2");
        redis.hash(String.class).hset("presence:connection:conn-2", "nodeId", "nodeB");

        LinkedBlockingQueue<String> delivered = new LinkedBlockingQueue<>();
        PubSubCommands.RedisSubscriber subscriber = pubsub.subscribe("node:nodeB", delivered::add);
        try {
            String envelope = mapper.writeValueAsString(java.util.Map.of(
                "event", java.util.Map.of("type", "message.new", "messageId", 99),
                "recipients", java.util.List.of("u2")));

            redis.withTransaction(tx -> {
                TransactionalStreamCommands<String, String, String> s = tx.stream(String.class);
                s.xadd("router:inbound", java.util.Map.of("payload", envelope));
                s.xreadgroup("routers", "dead-router", "router:inbound", ">");
            });

            String received = delivered.poll(20, TimeUnit.SECONDS);
            assertNotNull(received, "stale pending entry was not reclaimed and delivered");

            JsonNode node = mapper.readTree(received);
            assertEquals("u2", node.get("userId").asText());
            assertEquals(99, node.get("event").get("messageId").asInt());
        } finally {
            subscriber.unsubscribe();
            redis.set(String.class).srem("presence:user:u2:connections", "conn-2");
            redis.key(String.class).del("presence:connection:conn-2");
        }
    }
}
