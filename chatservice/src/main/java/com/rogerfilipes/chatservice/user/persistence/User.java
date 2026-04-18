package com.rogerfilipes.chatservice.user.persistence;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    @Id
    public String id;

    public String displayName;

    public Instant lastSeenAt;

    public User() {
    }

    public User(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }
}
