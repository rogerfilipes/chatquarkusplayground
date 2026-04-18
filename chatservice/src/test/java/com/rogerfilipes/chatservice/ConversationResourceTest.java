package com.rogerfilipes.chatservice;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.Matchers.hasSize;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

@QuarkusTest
class ConversationResourceTest {

    private int createDirect(String a, String b) {
        return given().contentType(ContentType.JSON)
            .body(Map.of("type", "DIRECT", "memberIds", List.of(a, b)))
            .when().post("/conversations")
            .then().statusCode(200)
            .extract().path("id");
    }

    @Test
    void createDirectIsIdempotent() {
        int first = createDirect("cv-alice", "cv-bob");
        int second = createDirect("cv-alice", "cv-bob");
        org.junit.jupiter.api.Assertions.assertEquals(first, second,
            "re-creating a direct conversation must return the existing one");
    }

    @Test
    void directRequiresExactlyTwoMembers() {
        given().contentType(ContentType.JSON)
            .body(Map.of("type", "DIRECT", "memberIds", List.of("cv-solo")))
            .when().post("/conversations")
            .then().statusCode(400);
    }

    @Test
    void createGroupWithNameAndMembers() {
        given().contentType(ContentType.JSON)
            .body(Map.of("type", "GROUP", "name", "Team", "memberIds",
                List.of("cv-g1", "cv-g2", "cv-g3")))
            .when().post("/conversations")
            .then().statusCode(200)
            .body("type", is("GROUP"))
            .body("name", is("Team"))
            .body("memberIds", hasSize(3))
            .body("memberIds", hasItem("cv-g2"));
    }

    @Test
    void listConversationsForUser() {
        createDirect("cv-list-owner", "cv-list-other");

        given().when().get("/users/cv-list-owner/conversations")
            .then().statusCode(200)
            .body("size()", is(1))
            .body("[0].memberIds", hasItem("cv-list-other"));
    }

    @Test
    void historyOfFreshConversationIsEmpty() {
        int id = createDirect("cv-hist-a", "cv-hist-b");

        given().when().get("/conversations/{id}/messages", id)
            .then().statusCode(200)
            .body("size()", is(0));
    }
}
