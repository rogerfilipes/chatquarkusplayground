package com.rogerfilipes.chatservice.conversation.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "conversation_members",
    uniqueConstraints = @UniqueConstraint(columnNames = {"conversationId", "userId"})
)
public class ConversationMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long conversationId;

    public String userId;

    public ConversationMember() {
    }

    public ConversationMember(Long conversationId, String userId) {
        this.conversationId = conversationId;
        this.userId = userId;
    }
}
