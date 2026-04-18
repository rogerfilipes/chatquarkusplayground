package com.rogerfilipes.chatservice.contact.persistence;

import java.util.List;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class FriendshipRepository implements PanacheRepository<Friendship> {

    public boolean areFriends(String a, String b) {
        return count("userId = ?1 and friendId = ?2", a, b) > 0;
    }

    @Transactional
    public boolean link(String a, String b) {
        if (a.equals(b) || areFriends(a, b)) {
            return false;
        }
        persist(new Friendship(a, b));
        persist(new Friendship(b, a));
        return true;
    }

    @Transactional
    public boolean unlink(String a, String b) {
        return delete("(userId = ?1 and friendId = ?2) or (userId = ?2 and friendId = ?1)", a, b) > 0;
    }

    @Transactional
    public List<String> friendsOf(String user) {
        return getEntityManager()
            .createQuery("select f.friendId from Friendship f where f.userId = ?1", String.class)
            .setParameter(1, user)
            .getResultList();
    }
}
