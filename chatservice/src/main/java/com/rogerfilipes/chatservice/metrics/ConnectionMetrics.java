package com.rogerfilipes.chatservice.metrics;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.websockets.next.OpenConnections;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

@ApplicationScoped
public class ConnectionMetrics {

    private final OpenConnections connections;
    private final MeterRegistry registry;

    public ConnectionMetrics(OpenConnections connections, MeterRegistry registry) {
        this.connections = connections;
        this.registry = registry;
    }

    void onStart(@Observes StartupEvent ev) {
        Gauge.builder("chat.connections.active", connections, c -> c.listAll().size())
            .description("Live WebSocket connections currently open on this node")
            .register(registry);
    }
}
