package com.rogerfilipes.messagerouter.routing;

import java.time.Duration;
import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import io.quarkus.logging.Log;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.pubsub.PubSubCommands;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class InboundRouter {

    static final String INBOUND_STREAM = "router:inbound";
    static final String GROUP = "routers";

    private final PubSubCommands<String> pubsub;
    private final ObjectMapper mapper;
    private final RouteRegistry routes;
    private final OpenTelemetry otel;
    private final Tracer tracer;
    private final MeterRegistry meters;
    private final StreamConsumer consumer;

    public InboundRouter(RedisDataSource redis, ObjectMapper mapper, RouteRegistry routes, OpenTelemetry otel,
                         MeterRegistry meters,
                         @ConfigProperty(name = "router.consumer.id") String consumerId,
                         @ConfigProperty(name = "router.claim.min-idle") Duration claimMinIdle,
                         @ConfigProperty(name = "router.claim.interval") Duration claimInterval) {
        this.pubsub = redis.pubsub(String.class);
        this.mapper = mapper;
        this.routes = routes;
        this.otel = otel;
        this.tracer = otel.getTracer("messagerouter");
        this.meters = meters;
        this.consumer = new StreamConsumer(
                redis.stream(String.class),
                INBOUND_STREAM,
                GROUP,
                consumerId,
                claimMinIdle,
                claimInterval,
                fields -> route(fields.get("payload")));
    }

    void onStart(@Observes StartupEvent ev) {
        consumer.start();
    }

    void onStop(@Observes ShutdownEvent ev) {
        consumer.stop();
    }

    private void route(String payload) {
        JsonNode envelope;
        JsonNode event;
        JsonNode recipients;
        try {
            envelope = mapper.readTree(payload);
            event = envelope.get("event");
            recipients = envelope.get("recipients");
        } catch (Exception e) {
            meters.counter("chat.router.malformed").increment();
            Log.errorf(e, "Failed to parse event: %s", payload);
            return;
        }
        if (event == null || recipients == null || !recipients.isArray()) {
            meters.counter("chat.router.malformed").increment();
            Log.warnf("Malformed routed event, skipping: %s", payload);
            return;
        }
        meters.counter("chat.router.processed").increment();

        Context parent = Tracing.extract(otel, envelope.get("trace"));
        Span span = tracer.spanBuilder("router.route " + event.path("type").asText("event"))
            .setSpanKind(SpanKind.CONSUMER)
            .setParent(parent)
            .startSpan();
        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("messaging.system", "redis");
            span.setAttribute("messaging.source.name", INBOUND_STREAM);
            long delivered = fanOut(event, recipients);
            span.setAttribute("chat.route.fanout", delivered);
        } catch (Exception e) {
            span.recordException(e);
            Log.errorf(e, "Failed to route event: %s", payload);
        } finally {
            span.end();
        }
    }

    private long fanOut(JsonNode event, JsonNode recipients) {
        JsonNode trace = mapper.valueToTree(Tracing.inject(otel, Context.current()));
        long delivered = 0;
        for (JsonNode recipientNode : recipients) {
            String userId = recipientNode.asText();
            Set<String> nodes = routes.nodesFor(userId);
            if (nodes.isEmpty()) {
                meters.counter("chat.router.recipients.offline").increment();
                continue;
            }
            for (String node : nodes) {
                ObjectNode delivery = mapper.createObjectNode();
                delivery.put("userId", userId);
                delivery.set("event", event);
                delivery.set("trace", trace);
                publish("node:" + node, delivery);
                delivered++;
                meters.counter("chat.router.deliveries").increment();
            }
        }
        return delivered;
    }

    private void publish(String channel, ObjectNode delivery) {
        try {
            // PUBLISH node:<nodeId> <delivery-json>
            pubsub.publish(channel, mapper.writeValueAsString(delivery));
        } catch (Exception e) {
            throw new RuntimeException("Failed to publish delivery to " + channel, e);
        }
    }
}
