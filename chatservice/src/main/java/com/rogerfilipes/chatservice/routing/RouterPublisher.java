package com.rogerfilipes.chatservice.routing;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.stream.StreamCommands;
import jakarta.enterprise.context.ApplicationScoped;

import com.rogerfilipes.chatservice.event.Event;

@ApplicationScoped
public class RouterPublisher {

    static final String INBOUND_STREAM = "router:inbound";

    private final StreamCommands<String, String, String> stream;
    private final ObjectMapper mapper;
    private final OpenTelemetry otel;
    private final Tracer tracer;
    private final MeterRegistry meters;

    public RouterPublisher(RedisDataSource redis, ObjectMapper mapper, OpenTelemetry otel, MeterRegistry meters) {
        this.stream = redis.stream(String.class);
        this.mapper = mapper;
        this.otel = otel;
        this.tracer = otel.getTracer("chatservice");
        this.meters = meters;
    }

    public void publish(Event event, List<String> recipients) {
        Span span = tracer.spanBuilder("router.publish " + event.getType().value())
            .setSpanKind(SpanKind.PRODUCER)
            .startSpan();
        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("messaging.system", "redis");
            span.setAttribute("messaging.destination.name", INBOUND_STREAM);
            span.setAttribute("chat.event.type", event.getType().value());
            span.setAttribute("chat.recipients", (long) recipients.size());

            Map<String, String> trace = Tracing.inject(otel, Context.current());
            String payload = mapper.writeValueAsString(Map.of(
                "event", event,
                "recipients", recipients,
                "trace", trace));
            // XADD router:inbound payload <envelope-json>
            stream.xadd(INBOUND_STREAM, Map.of("payload", payload));
            meters.counter("chat.router.published", "event", event.getType().value()).increment();
        } catch (Exception e) {
            span.recordException(e);
            throw new RuntimeException("Failed to publish routed event", e);
        } finally {
            span.end();
        }
    }
}
