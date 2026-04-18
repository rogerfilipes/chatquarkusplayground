package com.rogerfilipes.messagerouter.routing;

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapGetter;
import io.opentelemetry.context.propagation.TextMapSetter;

final class Tracing {

    private static final TextMapSetter<Map<String, String>> SETTER =
        (carrier, key, value) -> {
            if (carrier != null) {
                carrier.put(key, value);
            }
        };

    private static final TextMapGetter<Map<String, String>> GETTER = new TextMapGetter<>() {
        @Override
        public Iterable<String> keys(Map<String, String> carrier) {
            return carrier.keySet();
        }

        @Override
        public String get(Map<String, String> carrier, String key) {
            return carrier == null ? null : carrier.get(key);
        }
    };

    private Tracing() {
    }

    static Map<String, String> inject(OpenTelemetry otel, Context context) {
        Map<String, String> carrier = new HashMap<>();
        otel.getPropagators().getTextMapPropagator().inject(context, carrier, SETTER);
        return carrier;
    }

    static Context extract(OpenTelemetry otel, JsonNode traceNode) {
        Map<String, String> carrier = new HashMap<>();
        if (traceNode != null && traceNode.isObject()) {
            traceNode.fields().forEachRemaining(e -> carrier.put(e.getKey(), e.getValue().asText()));
        }
        return otel.getPropagators().getTextMapPropagator().extract(Context.root(), carrier, GETTER);
    }
}
