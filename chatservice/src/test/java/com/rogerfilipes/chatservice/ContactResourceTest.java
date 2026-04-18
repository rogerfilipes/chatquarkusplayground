package com.rogerfilipes.chatservice;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class ContactResourceTest {

    @TestHTTPResource("/")
    URI root;

    private void addContact(String owner, String contact) {
        given().contentType(ContentType.JSON)
            .body(Map.of("contactId", contact))
            .when().post("/users/{userId}/contacts", owner)
            .then().statusCode(201);
    }

    @Test
    void addIsIdempotent() {
        addContact("con-owner1", "con-x");
        addContact("con-owner1", "con-x");

        given().when().get("/users/con-owner1/contacts")
            .then()
            .statusCode(200)
            .body("findAll { it.contactId == 'con-x' }.size()", is(1));
    }

    @Test
    void deleteIsIdempotent() {
        addContact("con-owner2", "con-y");

        given().when().delete("/users/con-owner2/contacts/con-y").then().statusCode(204);
        given().when().delete("/users/con-owner2/contacts/con-y").then().statusCode(204);

        given().when().get("/users/con-owner2/contacts")
            .then().statusCode(200)
            .body("contactId", not(hasItem("con-y")));
    }

    @Test
    void searchFiltersByContactIdOrDisplayName() {
        given().contentType(ContentType.JSON)
            .body(Map.of("id", "con-charlie", "displayName", "Charlie"))
            .when().post("/users").then().statusCode(200);

        addContact("con-owner3", "con-charlie");
        addContact("con-owner3", "con-dave");

        given().queryParam("search", "char").when().get("/users/con-owner3/contacts")
            .then().statusCode(200)
            .body("contactId", hasItem("con-charlie"))
            .body("contactId", not(hasItem("con-dave")));

        given().queryParam("search", "dave").when().get("/users/con-owner3/contacts")
            .then().statusCode(200)
            .body("contactId", hasItem("con-dave"))
            .body("contactId", not(hasItem("con-charlie")));

        given().when().get("/users/con-owner3/contacts")
            .then().statusCode(200)
            .body("contactId", hasItem("con-charlie"))
            .body("contactId", hasItem("con-dave"));
    }

    @Test
    void addingAContactNotifiesTheAddedUser() {
        given().contentType(ContentType.JSON)
            .body(Map.of("id", "con-adder", "displayName", "The Adder"))
            .when().post("/users").then().statusCode(200);

        TestWsClient added = TestWsClient.connect(root, "con-added");
        added.awaitType("presence.snapshot");

        addContact("con-adder", "con-added");

        JsonNode ev = added.awaitType("contact.added");
        assertEquals("con-adder", ev.get("userId").asText());
        assertEquals("The Adder", ev.get("displayName").asText());
        added.close();
    }

    @Test
    void listIncludesPresenceFields() {
        addContact("con-owner4", "con-offline");

        given().when().get("/users/con-owner4/contacts")
            .then().statusCode(200)
            .body("find { it.contactId == 'con-offline' }.visibleStatus", is("OFFLINE"));
    }

    @Test
    void addMakesBothUsersFriends() {
        addContact("recip-a", "recip-b");

        given().when().get("/users/recip-a/contacts")
            .then().statusCode(200).body("contactId", hasItem("recip-b"));
        given().when().get("/users/recip-b/contacts")
            .then().statusCode(200).body("contactId", hasItem("recip-a"));
    }

    @Test
    void addIsIdempotentRegardlessOfDirection() {
        addContact("dir-a", "dir-b");
        addContact("dir-b", "dir-a");

        given().when().get("/users/dir-a/contacts")
            .then().statusCode(200)
            .body("findAll { it.contactId == 'dir-b' }.size()", is(1));
    }

    @Test
    void removeUnfriendsBothSides() {
        addContact("unf-a", "unf-b");

        given().when().delete("/users/unf-a/contacts/unf-b").then().statusCode(204);

        given().when().get("/users/unf-a/contacts")
            .then().statusCode(200).body("contactId", not(hasItem("unf-b")));
        given().when().get("/users/unf-b/contacts")
            .then().statusCode(200).body("contactId", not(hasItem("unf-a")));
    }
}
