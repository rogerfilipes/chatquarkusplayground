package com.rogerfilipes.messagerouter.metrics;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.logging.Log;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.stream.StreamCommands;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

@ApplicationScoped
public class RouterBacklogMetrics {

    private static final String INBOUND_STREAM = "router:inbound";
    private static final String GROUP = "routers";

    private final StreamCommands<String, String, String> stream;
    private final MeterRegistry meters;

    private volatile double streamLength;
    private volatile double pending;

    public RouterBacklogMetrics(RedisDataSource redis, MeterRegistry meters) {
        this.stream = redis.stream(String.class);
        this.meters = meters;
    }

    void onStart(@Observes StartupEvent ev) {
        Gauge.builder("chat.router.stream.length", this, m -> m.streamLength)
            .description("Entries retained in the router:inbound stream")
            .register(meters);
        Gauge.builder("chat.router.stream.pending", this, m -> m.pending)
            .description("Delivered-but-unacked entries for the routers consumer group")
            .register(meters);
    }

    @Scheduled(every = "{router.metrics.poll.interval}")
    void poll() {
        try {
            // XLEN router:inbound
            streamLength = stream.xlen(INBOUND_STREAM);
        } catch (Exception e) {
            Log.debugf(e, "Failed to read XLEN of %s", INBOUND_STREAM);
        }
        try {
            // XPENDING router:inbound routers
            pending = stream.xpending(INBOUND_STREAM, GROUP).getPendingCount();
        } catch (Exception e) {
            pending = 0;
        }
    }
}
