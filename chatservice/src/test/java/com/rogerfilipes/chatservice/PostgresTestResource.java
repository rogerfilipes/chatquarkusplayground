package com.rogerfilipes.chatservice;

import java.util.Map;

import org.testcontainers.postgresql.PostgreSQLContainer;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;

public class PostgresTestResource implements QuarkusTestResourceLifecycleManager {

    private final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Override
    public Map<String, String> start() {
        postgres.start();
        return Map.of(
                "quarkus.datasource.username", postgres.getUsername(),
                "quarkus.datasource.password", postgres.getPassword(),
                "quarkus.datasource.jdbc.url", postgres.getJdbcUrl());
    }

    @Override
    public void stop() {
        postgres.stop();
    }
}
