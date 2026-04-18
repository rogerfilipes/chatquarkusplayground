package com.rogerfilipes.chatservice.messaging.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "messages")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long conversationId;

    public String senderId;

    @Column(length = 4000)
    public String content;

    public Instant sentAt;

    public Message() {
    }

    public Message(Long conversationId, String senderId, String content, Instant sentAt) {
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.content = content;
        this.sentAt = sentAt;
    }
}
