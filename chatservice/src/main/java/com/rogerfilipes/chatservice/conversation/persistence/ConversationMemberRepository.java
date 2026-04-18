package com.rogerfilipes.chatservice.conversation.persistence;

import java.util.List;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ConversationMemberRepository implements PanacheRepository<ConversationMember> {

    public List<String> memberIds(Long conversationId) {
        return getEntityManager().createQuery(
                "select cm.userId from ConversationMember cm where cm.conversationId = ?1", String.class)
            .setParameter(1, conversationId)
            .getResultList();
    }

    public boolean isMember(Long conversationId, String userId) {
        return count("conversationId = ?1 and userId = ?2", conversationId, userId) > 0;
    }

    public List<Long> conversationIdsFor(String userId) {
        return getEntityManager().createQuery(
                "select cm.conversationId from ConversationMember cm where cm.userId = ?1", Long.class)
            .setParameter(1, userId)
            .getResultList();
    }
}
