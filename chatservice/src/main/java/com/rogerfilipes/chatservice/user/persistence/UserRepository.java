package com.rogerfilipes.chatservice.user.persistence;

import java.time.Instant;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class UserRepository implements PanacheRepositoryBase<User, String> {

    @Transactional
    public User upsert(String id, String displayName) {
        User user = findById(id);
        if (user == null) {
            user = new User(id, displayName);
            persist(user);
        } else {
            user.displayName = displayName;
        }
        return user;
    }

    @Transactional
    public void stampLastSeen(String id, Instant when) {
        User user = findById(id);
        if (user != null) {
            user.lastSeenAt = when;
        }
    }
}
