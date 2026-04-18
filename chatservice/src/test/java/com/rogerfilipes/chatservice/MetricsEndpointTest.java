package com.rogerfilipes.chatservice;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class MetricsEndpointTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TestHTTPResource("/")
    URI root;

    private int createDirect(String a, String b) {
        return given().contentType(ContentType.JSON)
            .body(Map.of("type", "DIRECT", "memberIds", List.of(a, b)))
            .when().post("/conversations")
            .then().statusCode(200)
            .extract().path("id");
    }

    private String frame(Map<String, Object> fields) {
        try {
            return MAPPER.writeValueAsString(fields);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void prometheusEndpointExposesChatMeters() {
        int convId = createDirect("met-alice", "met-bob");

        TestWsClient bob = TestWsClient.connect(root, "met-bob");
        TestWsClient alice = TestWsClient.connect(root, "met-alice");

        alice.send(frame(Map.of("type", "message.send", "conversationId", convId,
            "content", "metrics", "clientMsgId", "mc1")));
        bob.awaitType("message.new");
        alice.awaitType("message.delivered");

        String metrics = given().when().get("/q/metrics")
            .then().statusCode(200)
            .extract().asString();

        assertTrue(metrics.contains("chat_connections_active"), metrics);
        assertTrue(metrics.contains("chat_messages_sent_total"), metrics);
        assertTrue(metrics.contains("chat_router_published_total"), metrics);
        assertTrue(metrics.contains("chat_commands_seconds_count"), metrics);
        assertTrue(metrics.contains("node=\""), metrics);

        alice.close();
        bob.close();
    }
}
