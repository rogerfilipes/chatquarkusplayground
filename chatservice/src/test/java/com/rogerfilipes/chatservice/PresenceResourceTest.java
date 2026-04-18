package com.rogerfilipes.chatservice;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;

import org.junit.jupiter.api.Test;

import com.rogerfilipes.chatservice.presence.ConnectionRegistry;
import com.rogerfilipes.chatservice.presence.PresenceService;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class PresenceResourceTest {

    @Inject
    ConnectionRegistry connections;

    @Inject
    PresenceService presence;

    @Test
    void unknownUserIsOffline() {
        given().when().get("/presence/pres-never-seen")
            .then().statusCode(200)
            .body("visibleStatus", is("OFFLINE"));
    }

    @Test
    void onlineAfterConnectAndRecompute() {
        connections.register("conn-pr", "pres-online", "node-test");
        presence.recompute("pres-online");

        given().when().get("/presence/pres-online")
            .then().statusCode(200)
            .body("visibleStatus", is("ONLINE"));
    }
}
