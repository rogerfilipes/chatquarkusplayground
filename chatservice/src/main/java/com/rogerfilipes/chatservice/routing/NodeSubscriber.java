package com.rogerfilipes.chatservice.routing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import io.quarkus.websockets.next.WebSocketConnection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.context.ManagedExecutor;

import com.rogerfilipes.chatservice.event.EventType;
import com.rogerfilipes.chatservice.messaging.DeliveryService;
import com.rogerfilipes.chatservice.websocket.LocalConnections;

@ApplicationScoped
public class NodeSubscriber {

    private final PubSubCommands<String> pubsub;
    private final ObjectMapper mapper;
    private final LocalConnections localConnections;
    private final DeliveryService deliveryService;
    private final ManagedExecutor executor;
    private final OpenTelemetry otel;
    private final Tracer tracer;
    private final MeterRegistry meters;
    private final String nodeId;
    private final String channel;

    private PubSubCommands.RedisSubscriber subscriber;

    public NodeSubscriber(RedisDataSource redis, ObjectMapper mapper,
                          LocalConnections localConnections,
                          DeliveryService deliveryService,
                          ManagedExecutor executor,
                          OpenTelemetry otel,
                          MeterRegistry meters,
                          @ConfigProperty(name = "chat.node.id") String nodeId) {
        this.pubsub = redis.pubsub(String.class);
        this.mapper = mapper;
        this.localConnections = localConnections;
        this.deliveryService = deliveryService;
        this.executor = executor;
        this.otel = otel;
        this.tracer = otel.getTracer("chatservice");
        this.meters = meters;
        this.nodeId = nodeId;
        this.channel = "node:" + nodeId;
    }

    void onStart(@Observes StartupEvent ev) {
        // The pub/sub callback runs on the Vert.x event loop, but onDelivery does blocking JDBC
        // (delivery stamping) and socket writes, so hand each message off to a worker thread.
        // SUBSCRIBE node:<nodeId>
        subscriber = pubsub.subscribe(channel, message -> executor.execute(() -> onDelivery(message)));
        Log.infof("Subscribed to delivery channel %s", channel);
    }

    void onStop(@Observes ShutdownEvent ev) {
        if (subscriber != null) {
            subscriber.unsubscribe();
        }
    }

    private void onDelivery(String message) {
        JsonNode node;
        try {
            node = mapper.readTree(message);
        } catch (Exception e) {
            Log.errorf(e, "Malformed delivery message on %s: %s", channel, message);
            return;
        }
        JsonNode event = node.get("event");
        JsonNode userIdNode = node.get("userId");
        if (event == null || userIdNode == null) {
            Log.errorf("Malformed delivery message on %s: %s", channel, message);
            return;
        }
        String userId = userIdNode.asText();

        Context parent = Tracing.extract(otel, node.get("trace"));
        Span span = tracer.spanBuilder("node.deliver " + event.path("type").asText("event"))
            .setSpanKind(SpanKind.CONSUMER)
            .setParent(parent)
            .startSpan();
        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("chat.node.id", nodeId);
            String eventJson = mapper.writeValueAsString(event);
            String eventType = text(event, "type");
            final String eventTag = eventType != null ? eventType : "unknown";

            int pushed = 0;
            for (WebSocketConnection connection : localConnections.forUser(userId)) {
                connection.sendText(eventJson)
                    .subscribe().with(
                        ignored -> meters.counter("chat.delivery.sent", "event", eventTag).increment(),
                        failure -> {
                            meters.counter("chat.delivery.failures", "event", eventTag).increment();
                            Log.warnf(failure, "Failed to deliver event to user=%s", userId);
                        });
                pushed++;
            }
            span.setAttribute("chat.delivery.sockets", (long) pushed);
            if (pushed == 0) {
                meters.counter("chat.delivery.no_local_socket", "event", eventTag).increment();
            }

            if (pushed > 0 && EventType.MESSAGE_NEW.value().equals(text(event, "type"))) {
                deliveryService.recordDelivery(
                    event.get("messageId").asLong(),
                    event.get("conversationId").asLong(),
                    text(event, "senderId"),
                    userId);
            }
        } catch (Exception e) {
            span.recordException(e);
            Log.errorf(e, "Failed to deliver on %s: %s", channel, message);
        } finally {
            span.end();
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null ? null : value.asText();
    }
}
