package com.rogerfilipes.chatservice.conversation.persistence;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "conversations")
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Enumerated(EnumType.STRING)
    public ConversationType type;

    public String name;

    public Instant createdAt;

    public Conversation() {
    }

    public Conversation(ConversationType type, String name, Instant createdAt) {
        this.type = type;
        this.name = name;
        this.createdAt = createdAt;
    }
}
