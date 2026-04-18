package com.rogerfilipes.chatservice.messaging;

import java.util.ArrayList;
import java.util.List;

import com.rogerfilipes.chatservice.conversation.persistence.ConversationMemberRepository;
import com.rogerfilipes.chatservice.event.Typing;
import com.rogerfilipes.chatservice.routing.RouterPublisher;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class TypingService {

    private final ConversationMemberRepository members;
    private final RouterPublisher router;

    public TypingService(ConversationMemberRepository members, RouterPublisher router) {
        this.members = members;
        this.router = router;
    }

    @Transactional
    public void relay(String userId, Long conversationId, String state) {
        if (conversationId == null) {
            return;
        }
        List<String> others = new ArrayList<>(members.memberIds(conversationId));
        others.remove(userId);
        if (!others.isEmpty()) {
            router.publish(new Typing(conversationId, userId, state), others);
        }
    }
}
