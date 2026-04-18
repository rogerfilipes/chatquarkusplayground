package com.rogerfilipes.chatservice;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

class TestWsClient implements WebSocket.Listener {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final List<JsonNode> received = new ArrayList<>();
    private final StringBuilder buffer = new StringBuilder();
    private WebSocket webSocket;

    static TestWsClient connect(URI httpRoot, String userId) {
        TestWsClient client = new TestWsClient();
        URI wsUri = URI.create("ws://" + httpRoot.getHost() + ":" + httpRoot.getPort() + "/chat/" + userId);
        client.webSocket = HttpClient.newHttpClient()
            .newWebSocketBuilder()
            .buildAsync(wsUri, client)
            .join();
        return client;
    }

    void send(String json) {
        webSocket.sendText(json, true).join();
    }

    void close() {
        webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "bye").join();
    }

    JsonNode awaitType(String type) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            synchronized (received) {
                for (JsonNode frame : received) {
                    if (type.equals(text(frame, "type"))) {
                        return frame;
                    }
                }
            }
            sleep();
        }
        throw new AssertionError("did not receive a frame of type=" + type + "; got " + received);
    }

    boolean neverReceives(String type, Duration window) {
        long deadline = System.nanoTime() + window.toNanos();
        while (System.nanoTime() < deadline) {
            synchronized (received) {
                for (JsonNode frame : received) {
                    if (type.equals(text(frame, "type"))) {
                        return false;
                    }
                }
            }
            sleep();
        }
        return true;
    }

    @Override
    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
        buffer.append(data);
        if (last) {
            try {
                synchronized (received) {
                    received.add(MAPPER.readTree(buffer.toString()));
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            buffer.setLength(0);
        }
        ws.request(1);
        return null;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null ? null : value.asText();
    }

    private static void sleep() {
        try {
            TimeUnit.MILLISECONDS.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
