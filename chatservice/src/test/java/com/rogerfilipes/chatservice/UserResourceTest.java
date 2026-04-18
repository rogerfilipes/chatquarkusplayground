package com.rogerfilipes.chatservice;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class UserResourceTest {

    @Test
    void registerCreatesUser() {
        given().contentType(ContentType.JSON)
            .body(Map.of("id", "usr-alice", "displayName", "Alice"))
            .when().post("/users")
            .then()
            .statusCode(200)
            .body("id", is("usr-alice"))
            .body("displayName", is("Alice"));
    }

    @Test
    void reRegisterUpdatesDisplayNameWithoutDuplicate() {
        given().contentType(ContentType.JSON)
            .body(Map.of("id", "usr-bob", "displayName", "Bob"))
            .when().post("/users").then().statusCode(200);

        given().contentType(ContentType.JSON)
            .body(Map.of("id", "usr-bob", "displayName", "Bobby"))
            .when().post("/users")
            .then()
            .statusCode(200)
            .body("id", is("usr-bob"))
            .body("displayName", is("Bobby"));

        given().contentType(ContentType.JSON)
            .body(Map.of("contactId", "usr-bob"))
            .when().post("/users/usr-watcher/contacts").then().statusCode(201);

        given().when().get("/users/usr-watcher/contacts")
            .then()
            .statusCode(200)
            .body("findAll { it.contactId == 'usr-bob' }.size()", is(1))
            .body("find { it.contactId == 'usr-bob' }.displayName", is("Bobby"));
    }
}
