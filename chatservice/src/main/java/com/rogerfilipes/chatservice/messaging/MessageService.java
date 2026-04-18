package com.rogerfilipes.chatservice.messaging;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import com.rogerfilipes.chatservice.conversation.persistence.ConversationMemberRepository;
import com.rogerfilipes.chatservice.event.MessageNew;
import com.rogerfilipes.chatservice.messaging.model.SendResult;
import com.rogerfilipes.chatservice.messaging.persistence.Message;
import com.rogerfilipes.chatservice.messaging.persistence.MessageReceipt;
import com.rogerfilipes.chatservice.messaging.persistence.MessageReceiptRepository;
import com.rogerfilipes.chatservice.messaging.persistence.MessageRepository;

@ApplicationScoped
public class MessageService {

    private final MessageRepository messages;
    private final MessageReceiptRepository receipts;
    private final ConversationMemberRepository members;

    public MessageService(MessageRepository messages,
                          MessageReceiptRepository receipts,
                          ConversationMemberRepository members) {
        this.messages = messages;
        this.receipts = receipts;
        this.members = members;
    }

    @Transactional
    public SendResult send(String senderId, Long conversationId, String content) {
        if (conversationId == null) {
            return new SendResult.Refused("conversationId is required");
        }
        if (content == null || content.isBlank()) {
            return new SendResult.Refused("content must be non-empty text");
        }
        if (!members.isMember(conversationId, senderId)) {
            return new SendResult.Refused("sender is not a member of the conversation");
        }

        Instant sentAt = Instant.now();
        Message message = new Message(conversationId, senderId, content, sentAt);
        messages.persist(message);

        List<String> recipients = new ArrayList<>(members.memberIds(conversationId));
        recipients.remove(senderId);
        // One receipt row per recipient, delivered_at left null. This isn't just an audit trail:
        // the null-delivered rows ARE the offline backlog a recipient drains on next sync.
        for (String recipient : recipients) {
            receipts.persist(new MessageReceipt(message.id, recipient));
        }

        MessageNew event = new MessageNew(message.id, conversationId, senderId, content, sentAt);
        return new SendResult.Sent(event, recipients);
    }
}
