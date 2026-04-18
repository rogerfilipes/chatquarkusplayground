package com.rogerfilipes.chatservice;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.hash.HashCommands;
import io.quarkus.redis.datasource.pubsub.PubSubCommands;
import io.quarkus.redis.datasource.set.SetCommands;
import io.quarkus.redis.datasource.stream.StreamCommands;
import io.quarkus.redis.datasource.stream.StreamMessage;
import io.quarkus.redis.datasource.stream.XGroupCreateArgs;
import io.quarkus.redis.datasource.stream.XReadGroupArgs;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

@ApplicationScoped
public class TestRouter {

    private static final String INBOUND_STREAM = "router:inbound";
    private static final String GROUP = "routers";

    private final StreamCommands<String, String, String> stream;
    private final PubSubCommands<String> pubsub;
    private final HashCommands<String, String, String> connectionHashes;
    private final SetCommands<String, String> userSets;
    private final ObjectMapper mapper;

    private volatile boolean running = true;
    private ExecutorService loop;

    public TestRouter(RedisDataSource redis, ObjectMapper mapper) {
        this.stream = redis.stream(String.class);
        this.pubsub = redis.pubsub(String.class);
        this.connectionHashes = redis.hash(String.class);
        this.userSets = redis.set(String.class);
        this.mapper = mapper;
    }

    void onStart(@Observes StartupEvent ev) {
        try {
            stream.xgroupCreate(INBOUND_STREAM, GROUP, "$", new XGroupCreateArgs().mkstream());
        } catch (Exception ignored) {
        }
        loop = Executors.newSingleThreadExecutor(r -> new Thread(r, "test-router-consumer"));
        loop.submit(this::consume);
    }

    void onStop(@Observes ShutdownEvent ev) {
        running = false;
        if (loop != null) {
            loop.shutdownNow();
        }
    }

    private void consume() {
        XReadGroupArgs args = new XReadGroupArgs().count(16).block(Duration.ofSeconds(1));
        while (running) {
            try {
                List<StreamMessage<String, String, String>> messages =
                    stream.xreadgroup(GROUP, "test-router", INBOUND_STREAM, ">", args);
                for (StreamMessage<String, String, String> message : messages) {
                    route(message.payload().get("payload"));
                    stream.xack(INBOUND_STREAM, GROUP, message.id());
                }
            } catch (Exception e) {
                if (!running) {
                    break;
                }
                try {
                    Thread.sleep(100);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void route(String payload) {
        try {
            JsonNode envelope = mapper.readTree(payload);
            JsonNode event = envelope.get("event");
            for (JsonNode recipientNode : envelope.get("recipients")) {
                String userId = recipientNode.asText();
                Set<String> nodes = new HashSet<>();
                for (String connId : userSets.smembers("presence:user:" + userId + ":connections")) {
                    String nodeId = connectionHashes.hget("presence:connection:" + connId, "nodeId");
                    if (nodeId != null) {
                        nodes.add(nodeId);
                    }
                }
                for (String node : nodes) {
                    ObjectNode delivery = mapper.createObjectNode();
                    delivery.put("userId", userId);
                    delivery.set("event", event);
                    pubsub.publish("node:" + node, mapper.writeValueAsString(delivery));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
