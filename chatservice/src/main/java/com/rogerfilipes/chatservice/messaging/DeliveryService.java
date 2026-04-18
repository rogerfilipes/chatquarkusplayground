package com.rogerfilipes.chatservice.messaging;

import java.time.Instant;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;

import com.rogerfilipes.chatservice.event.MessageDelivered;
import com.rogerfilipes.chatservice.messaging.persistence.MessageReceiptRepository;
import com.rogerfilipes.chatservice.routing.RouterPublisher;

@ApplicationScoped
public class DeliveryService {

    private final MessageReceiptRepository receipts;
    private final RouterPublisher router;

    public DeliveryService(MessageReceiptRepository receipts, RouterPublisher router) {
        this.receipts = receipts;
        this.router = router;
    }

    public void recordDelivery(Long messageId, Long conversationId, String senderId, String recipientId) {
        Instant now = Instant.now();
        if (receipts.markDelivered(messageId, recipientId, now) > 0) {
            router.publish(
                new MessageDelivered(messageId, conversationId, recipientId, now),
                List.of(senderId));
        }
    }
}
