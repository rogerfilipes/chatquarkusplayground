package com.rogerfilipes.chatservice;

import static io.restassured.RestAssured.given;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class ChatSocketTest {

    @TestHTTPResource("/")
    URI root;

    private WebSocket connect(String userId) {
        URI wsUri = URI.create("ws://" + root.getHost() + ":" + root.getPort() + "/chat/" + userId);
        return HttpClient.newHttpClient()
            .newWebSocketBuilder()
            .buildAsync(wsUri, new WebSocket.Listener() {
            })
            .join();
    }

    private String visibleStatus(String userId) {
        return given().when().get("/presence/{u}", userId).then().extract().path("visibleStatus");
    }

    private void awaitStatus(String userId, String expected) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            if (expected.equals(visibleStatus(userId))) {
                return;
            }
            try {
                TimeUnit.MILLISECONDS.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new AssertionError("expected " + userId + " to be " + expected + " but was " + visibleStatus(userId));
    }

    @Test
    void onlineOnConnectOfflineOnClose() {
        String user = "ws-online";
        WebSocket ws = connect(user);
        try {
            awaitStatus(user, "ONLINE");
        } finally {
            ws.sendClose(WebSocket.NORMAL_CLOSURE, "bye").join();
        }
        awaitStatus(user, "OFFLINE");
    }

    @Test
    void staysOnlineUntilLastConnectionCloses() {
        String user = "ws-multi";
        WebSocket first = connect(user);
        WebSocket second = connect(user);
        awaitStatus(user, "ONLINE");

        first.sendClose(WebSocket.NORMAL_CLOSURE, "bye").join();
        awaitStatus(user, "ONLINE");

        second.sendClose(WebSocket.NORMAL_CLOSURE, "bye").join();
        awaitStatus(user, "OFFLINE");
    }
}
