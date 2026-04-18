package com.rogerfilipes.messagerouter;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.pubsub.PubSubCommands;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class MetricsEndpointTest {

    @Inject
    RedisDataSource redis;

    @Inject
    ObjectMapper mapper;

    @Test
    void prometheusEndpointExposesRouterMeters() throws Exception {
        redis.set(String.class).sadd("presence:user:met-u1:connections", "met-conn-1");
        redis.hash(String.class).hset("presence:connection:met-conn-1", "nodeId", "met-nodeA");

        PubSubCommands<String> pubsub = redis.pubsub(String.class);
        LinkedBlockingQueue<String> delivered = new LinkedBlockingQueue<>();
        PubSubCommands.RedisSubscriber subscriber = pubsub.subscribe("node:met-nodeA", delivered::add);
        try {
            String envelope = mapper.writeValueAsString(Map.of(
                "event", Map.of("type", "message.new", "messageId", 7),
                "recipients", List.of("met-u1")));
            redis.stream(String.class).xadd("router:inbound", Map.of("payload", envelope));
            assertNotNull(delivered.poll(10, TimeUnit.SECONDS), "router did not forward the event");

            String metrics = given().when().get("/q/metrics")
                .then().statusCode(200)
                .extract().asString();

            assertTrue(metrics.contains("chat_router_processed_total"), metrics);
            assertTrue(metrics.contains("chat_router_deliveries_total"), metrics);
            assertTrue(metrics.contains("chat_router_stream_length"), metrics);
        } finally {
            subscriber.unsubscribe();
            redis.set(String.class).srem("presence:user:met-u1:connections", "met-conn-1");
            redis.key(String.class).del("presence:connection:met-conn-1");
        }
    }
}
