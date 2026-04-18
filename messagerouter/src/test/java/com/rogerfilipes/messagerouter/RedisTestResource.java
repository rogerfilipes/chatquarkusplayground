package com.rogerfilipes.messagerouter;

import java.util.Map;

import org.testcontainers.containers.GenericContainer;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;

public class RedisTestResource implements QuarkusTestResourceLifecycleManager {

    private final GenericContainer<?> redis = new GenericContainer<>("redis:7").withExposedPorts(6379);

    @Override
    public Map<String, String> start() {
        redis.start();
        return Map.of("quarkus.redis.hosts",
                "redis://" + redis.getHost() + ":" + redis.getMappedPort(6379));
    }

    @Override
    public void stop() {
        redis.stop();
    }
}
