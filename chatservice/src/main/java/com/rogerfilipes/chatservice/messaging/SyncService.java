package com.rogerfilipes.chatservice.messaging;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;

import com.rogerfilipes.chatservice.event.Event;
import com.rogerfilipes.chatservice.event.MessageDelivered;
import com.rogerfilipes.chatservice.event.MessageNew;
import com.rogerfilipes.chatservice.messaging.persistence.DeliverableMessage;
import com.rogerfilipes.chatservice.messaging.persistence.MessageReceiptRepository;
import com.rogerfilipes.chatservice.messaging.persistence.MessageRepository;
import com.rogerfilipes.chatservice.routing.RouterPublisher;

@ApplicationScoped
public class SyncService {

    private final MessageRepository messages;
    private final MessageReceiptRepository receipts;
    private final RouterPublisher router;

    public SyncService(MessageRepository messages, MessageReceiptRepository receipts, RouterPublisher router) {
        this.messages = messages;
        this.receipts = receipts;
        this.router = router;
    }

    public List<Event> since(String userId, Long afterMessageId) {
        long cursor = afterMessageId == null ? 0L : afterMessageId;
        List<Event> events = new ArrayList<>();
        for (DeliverableMessage m : messages.findForUserAfter(userId, cursor)) {
            events.add(new MessageNew(m.getMessageId(), m.getConversationId(), m.getSenderId(), m.getContent(), m.getSentAt()));

            Instant now = Instant.now();
            if (receipts.markDelivered(m.getMessageId(), userId, now) > 0) {
                router.publish(
                    new MessageDelivered(m.getMessageId(), m.getConversationId(), userId, now),
                    List.of(m.getSenderId()));
            }
        }
        return events;
    }
}
