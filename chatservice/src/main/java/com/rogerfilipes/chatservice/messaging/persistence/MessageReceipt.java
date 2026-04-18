package com.rogerfilipes.chatservice.messaging.persistence;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "message_receipts",
    uniqueConstraints = @UniqueConstraint(columnNames = {"messageId", "userId"})
)
public class MessageReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long messageId;

    public String userId;

    public Instant deliveredAt;

    public Instant readAt;

    public MessageReceipt() {
    }

    public MessageReceipt(Long messageId, String userId) {
        this.messageId = messageId;
        this.userId = userId;
    }
}
