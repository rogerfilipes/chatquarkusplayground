package com.rogerfilipes.chatservice.messaging.persistence;

import java.util.List;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class MessageRepository implements PanacheRepository<Message> {

    public List<Message> listByConversation(Long conversationId) {
        return list("conversationId", Sort.by("sentAt").and("id"), conversationId);
    }

    @Transactional
    public List<DeliverableMessage> findForUserAfter(String userId, long afterId) {
        return getEntityManager().createQuery(
                "select new com.rogerfilipes.chatservice.messaging.persistence.DeliverableMessage("
                    + "m.id, m.conversationId, m.senderId, m.content, m.sentAt) "
                    + "from Message m "
                    + "where m.id > ?1 and m.conversationId in "
                    + "  (select cm.conversationId from ConversationMember cm where cm.userId = ?2) "
                    + "order by m.id",
                        DeliverableMessage.class)
            .setParameter(1, afterId)
            .setParameter(2, userId)
            .getResultList();
    }

    @Transactional
    public String findSenderId(Long messageId) {
        Message message = findById(messageId);
        return message == null ? null : message.senderId;
    }
}
