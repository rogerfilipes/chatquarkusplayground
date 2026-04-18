package com.rogerfilipes.chatservice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rogerfilipes.chatservice.contact.persistence.FriendshipRepository;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class FriendshipRepositoryTest {

    @Inject
    FriendshipRepository friendships;

    @Test
    void linkIsMutualAndStoredInBothDirections() {
        assertTrue(friendships.link("fr-alice", "fr-bob"), "first link creates the friendship");

        assertTrue(friendships.friendsOf("fr-alice").contains("fr-bob"));
        assertTrue(friendships.friendsOf("fr-bob").contains("fr-alice"));
        assertTrue(friendships.areFriends("fr-alice", "fr-bob"));
        assertTrue(friendships.areFriends("fr-bob", "fr-alice"));

        assertFalse(friendships.link("fr-bob", "fr-alice"), "re-linking creates nothing new");
    }

    @Test
    void unlinkRemovesBothDirections() {
        friendships.link("fr-carol", "fr-dave");

        assertTrue(friendships.unlink("fr-dave", "fr-carol"), "unlink from either side removes it");
        assertFalse(friendships.areFriends("fr-carol", "fr-dave"));
        assertTrue(friendships.friendsOf("fr-carol").isEmpty());
        assertTrue(friendships.friendsOf("fr-dave").isEmpty());
        assertFalse(friendships.unlink("fr-carol", "fr-dave"), "already gone");
    }

    @Test
    void selfLinkIsRejected() {
        assertFalse(friendships.link("fr-solo", "fr-solo"));
        assertTrue(friendships.friendsOf("fr-solo").isEmpty());
    }
}
