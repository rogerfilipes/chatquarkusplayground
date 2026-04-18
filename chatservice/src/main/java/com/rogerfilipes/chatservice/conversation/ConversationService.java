package com.rogerfilipes.chatservice.conversation;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;

import com.rogerfilipes.chatservice.conversation.model.ConversationView;
import com.rogerfilipes.chatservice.conversation.model.CreateConversationRequest;
import com.rogerfilipes.chatservice.conversation.persistence.Conversation;
import com.rogerfilipes.chatservice.conversation.persistence.ConversationMember;
import com.rogerfilipes.chatservice.conversation.persistence.ConversationMemberRepository;
import com.rogerfilipes.chatservice.conversation.persistence.ConversationRepository;
import com.rogerfilipes.chatservice.conversation.persistence.ConversationType;
import com.rogerfilipes.chatservice.messaging.model.MessageView;
import com.rogerfilipes.chatservice.messaging.model.ReceiptCounts;
import com.rogerfilipes.chatservice.messaging.persistence.Message;
import com.rogerfilipes.chatservice.messaging.persistence.MessageReceiptRepository;
import com.rogerfilipes.chatservice.messaging.persistence.MessageRepository;

@ApplicationScoped
public class ConversationService {

    private final ConversationRepository conversations;
    private final ConversationMemberRepository members;
    private final MessageRepository messages;
    private final MessageReceiptRepository receipts;

    public ConversationService(ConversationRepository conversations, ConversationMemberRepository members,
                              MessageRepository messages, MessageReceiptRepository receipts) {
        this.conversations = conversations;
        this.members = members;
        this.messages = messages;
        this.receipts = receipts;
    }

    @Transactional
    public ConversationView create(CreateConversationRequest request) {
        if (request == null || request.getType() == null || request.getMemberIds() == null
            || request.getMemberIds().isEmpty()) {
            throw new BadRequestException("type and memberIds are required");
        }
        List<String> distinct = request.getMemberIds().stream().distinct().toList();

        if (request.getType() == ConversationType.DIRECT) {
            if (distinct.size() != 2) {
                throw new BadRequestException("a DIRECT conversation requires exactly two members");
            }
            Long existing = conversations.findDirectBetween(distinct.get(0), distinct.get(1));
            if (existing != null) {
                return view(conversations.findById(existing), distinct);
            }
            return persist(ConversationType.DIRECT, null, distinct);
        }

        return persist(ConversationType.GROUP, request.getName(), distinct);
    }

    private ConversationView persist(ConversationType type, String name, List<String> memberIds) {
        Conversation conversation = new Conversation(type, name, Instant.now());
        conversations.persist(conversation);
        for (String userId : memberIds) {
            members.persist(new ConversationMember(conversation.id, userId));
        }
        return view(conversation, memberIds);
    }

    @Transactional
    public List<ConversationView> listFor(String userId) {
        List<ConversationView> result = new ArrayList<>();
        for (Long conversationId : members.conversationIdsFor(userId)) {
            Conversation conversation = conversations.findById(conversationId);
            if (conversation != null) {
                result.add(view(conversation, members.memberIds(conversationId)));
            }
        }
        return result;
    }

    @Transactional
    public List<MessageView> history(Long conversationId) {
        if (conversations.findById(conversationId) == null) {
            throw new NotFoundException("conversation not found");
        }
        List<Message> msgs = messages.listByConversation(conversationId);
        Map<Long, ReceiptCounts> counts = receipts.aggregateFor(msgs.stream().map(m -> m.id).toList());
        return msgs.stream().map(m -> {
            ReceiptCounts c = counts.getOrDefault(m.id, ReceiptCounts.EMPTY);
            return new MessageView(m.id, m.conversationId, m.senderId, m.content, m.sentAt,
                c.getDelivered(), c.getRead(), c.getTotal());
        }).toList();
    }

    private ConversationView view(Conversation conversation, List<String> memberIds) {
        return new ConversationView(conversation.id, conversation.type, conversation.name,
            conversation.createdAt, memberIds);
    }
}
