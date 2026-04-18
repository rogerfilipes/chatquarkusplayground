package com.rogerfilipes.chatservice.conversation.persistence;

import java.util.List;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ConversationRepository implements PanacheRepository<Conversation> {

    public Long findDirectBetween(String a, String b) {
        List<Long> ids = getEntityManager().createQuery(
                "select cm.conversationId from ConversationMember cm "
                    + "join Conversation c on c.id = cm.conversationId "
                    + "where c.type = com.rogerfilipes.chatservice.conversation.persistence.ConversationType.DIRECT "
                    + "and cm.userId in (?1, ?2) "
                    + "group by cm.conversationId "
                    + "having count(distinct cm.userId) = 2", Long.class)
            .setParameter(1, a)
            .setParameter(2, b)
            .getResultList();
        return ids.isEmpty() ? null : ids.get(0);
    }
}
