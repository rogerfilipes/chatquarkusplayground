package com.rogerfilipes.chatservice.messaging;

import java.time.Instant;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;

import com.rogerfilipes.chatservice.event.MessageRead;
import com.rogerfilipes.chatservice.messaging.persistence.MessageReceiptRepository;
import com.rogerfilipes.chatservice.messaging.persistence.MessageRepository;
import com.rogerfilipes.chatservice.routing.RouterPublisher;

@ApplicationScoped
public class ReceiptService {

    private final MessageReceiptRepository receipts;
    private final MessageRepository messages;
    private final RouterPublisher router;

    public ReceiptService(MessageReceiptRepository receipts, MessageRepository messages,
                          RouterPublisher router) {
        this.receipts = receipts;
        this.messages = messages;
        this.router = router;
    }

    public void markRead(String userId, Long conversationId, Long messageId) {
        if (messageId == null) {
            return;
        }
        String senderId = messages.findSenderId(messageId);
        if (senderId == null) {
            return;
        }
        Instant now = Instant.now();
        if (receipts.markRead(messageId, userId, now) > 0) {
            router.publish(
                new MessageRead(messageId, conversationId, userId, now),
                List.of(senderId));
        }
    }
}
