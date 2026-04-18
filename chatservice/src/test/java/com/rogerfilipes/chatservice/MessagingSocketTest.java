package com.rogerfilipes.chatservice;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class MessagingSocketTest {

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
    void deliveredLiveWithAckAndReadReceipt() {
        int convId = createDirect("m-alice", "m-bob");

        TestWsClient bob = TestWsClient.connect(root, "m-bob");
        TestWsClient alice = TestWsClient.connect(root, "m-alice");

        alice.send(frame(Map.of("type", "message.send", "conversationId", convId,
            "content", "hello", "clientMsgId", "c1")));

        JsonNode newMsg = bob.awaitType("message.new");
        assertEquals("hello", newMsg.get("content").asText());
        assertEquals("m-alice", newMsg.get("senderId").asText());
        long messageId = newMsg.get("messageId").asLong();

        JsonNode ack = alice.awaitType("message.ack");
        assertEquals("c1", ack.get("clientMsgId").asText());
        assertEquals(messageId, ack.get("messageId").asLong());

        JsonNode delivered = alice.awaitType("message.delivered");
        assertEquals("m-bob", delivered.get("userId").asText());
        assertEquals(messageId, delivered.get("messageId").asLong());

        bob.send(frame(Map.of("type", "message.read", "conversationId", convId, "messageId", messageId)));
        JsonNode read = alice.awaitType("message.read");
        assertEquals("m-bob", read.get("userId").asText());
        assertEquals(messageId, read.get("messageId").asLong());

        alice.close();
        bob.close();
    }

    @Test
    void offlineRecipientGetsBacklogOnReconnect() {
        int convId = createDirect("m-carol", "m-dave");

        TestWsClient carol = TestWsClient.connect(root, "m-carol");
        carol.send(frame(Map.of("type", "message.send", "conversationId", convId,
            "content", "ping", "clientMsgId", "c2")));
        carol.awaitType("message.ack");
        assertTrue(carol.neverReceives("message.delivered", Duration.ofSeconds(1)));

        TestWsClient dave = TestWsClient.connect(root, "m-dave");
        dave.send(frame(Map.of("type", "sync", "after", 0)));
        JsonNode backlog = dave.awaitType("message.new");
        assertEquals("ping", backlog.get("content").asText());
        JsonNode delivered = carol.awaitType("message.delivered");
        assertEquals("m-dave", delivered.get("userId").asText());

        carol.close();
        dave.close();
    }

    @Test
    void secondDeviceCatchesUpViaSyncAfterFirstDeviceAlreadyReceived() {
        int convId = createDirect("md-alice", "md-bob");

        TestWsClient alice = TestWsClient.connect(root, "md-alice");
        TestWsClient bobA = TestWsClient.connect(root, "md-bob");

        alice.send(frame(Map.of("type", "message.send", "conversationId", convId,
            "content", "seen-by-A", "clientMsgId", "m1")));
        JsonNode live = bobA.awaitType("message.new");
        long messageId = live.get("messageId").asLong();
        alice.awaitType("message.delivered");

        TestWsClient bobB = TestWsClient.connect(root, "md-bob");
        bobB.send(frame(Map.of("type", "sync", "after", 0)));
        JsonNode caught = bobB.awaitType("message.new");
        assertEquals("seen-by-A", caught.get("content").asText());
        assertEquals(messageId, caught.get("messageId").asLong());

        alice.close(); bobA.close(); bobB.close();
    }

    @Test
    void typingIsRelayedToOtherMembers() {
        int convId = createDirect("m-tx", "m-ty");

        TestWsClient ty = TestWsClient.connect(root, "m-ty");
        TestWsClient tx = TestWsClient.connect(root, "m-tx");

        tx.send(frame(Map.of("type", "typing", "conversationId", convId, "state", "started")));

        JsonNode typing = ty.awaitType("typing");
        assertEquals("m-tx", typing.get("userId").asText());
        assertEquals("started", typing.get("state").asText());

        tx.close();
        ty.close();
    }

    @Test
    void nonMemberAndNonTextAreRejected() {
        int convId = createDirect("m-rx", "m-ry");

        TestWsClient outsider = TestWsClient.connect(root, "m-out");
        outsider.send(frame(Map.of("type", "message.send", "conversationId", convId,
            "content", "intrude", "clientMsgId", "c3")));
        JsonNode notMember = outsider.awaitType("error");
        assertTrue(notMember.get("error").asText().toLowerCase().contains("member"));

        TestWsClient rx = TestWsClient.connect(root, "m-rx");
        Map<String, Object> badFrame = new LinkedHashMap<>();
        badFrame.put("type", "message.send");
        badFrame.put("conversationId", convId);
        badFrame.put("content", 123);
        badFrame.put("clientMsgId", "c4");
        rx.send(frame(badFrame));
        JsonNode notText = rx.awaitType("error");
        assertTrue(notText.get("error").asText().toLowerCase().contains("text"));

        outsider.close();
        rx.close();
    }

    @Test
    void historyReflectsSentMessageWithReceiptCounts() {
        int convId = createDirect("m-h1", "m-h2");

        TestWsClient h2 = TestWsClient.connect(root, "m-h2");
        TestWsClient h1 = TestWsClient.connect(root, "m-h1");
        h1.send(frame(Map.of("type", "message.send", "conversationId", convId,
            "content", "historic", "clientMsgId", "c5")));
        h2.awaitType("message.new");
        h1.awaitType("message.delivered");

        given().when().get("/conversations/{id}/messages", convId)
            .then().statusCode(200)
            .body("size()", org.hamcrest.CoreMatchers.is(1))
            .body("[0].content", org.hamcrest.CoreMatchers.is("historic"))
            .body("[0].senderId", org.hamcrest.CoreMatchers.is("m-h1"))
            .body("[0].recipients", org.hamcrest.CoreMatchers.is(1))
            .body("[0].delivered", org.hamcrest.CoreMatchers.is(1));

        h1.close();
        h2.close();
    }
}
