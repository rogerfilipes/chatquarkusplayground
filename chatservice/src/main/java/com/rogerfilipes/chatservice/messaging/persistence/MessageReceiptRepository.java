package com.rogerfilipes.chatservice.messaging.persistence;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import com.rogerfilipes.chatservice.messaging.model.ReceiptCounts;

@ApplicationScoped
public class MessageReceiptRepository implements PanacheRepository<MessageReceipt> {

    @Transactional
    public int markDelivered(Long messageId, String userId, Instant when) {
        return update("deliveredAt = ?1 where messageId = ?2 and userId = ?3 and deliveredAt is null",
            when, messageId, userId);
    }

    @Transactional
    public int markRead(Long messageId, String userId, Instant when) {
        return update("readAt = ?1 where messageId = ?2 and userId = ?3 and readAt is null",
            when, messageId, userId);
    }

    public Map<Long, ReceiptCounts> aggregateFor(List<Long> messageIds) {
        Map<Long, ReceiptCounts> result = new HashMap<>();
        if (messageIds.isEmpty()) {
            return result;
        }
        List<Object[]> rows = getEntityManager().createQuery(
                "select r.messageId, "
                    + "sum(case when r.deliveredAt is not null then 1 else 0 end), "
                    + "sum(case when r.readAt is not null then 1 else 0 end), "
                    + "count(r) "
                    + "from MessageReceipt r where r.messageId in ?1 group by r.messageId", Object[].class)
            .setParameter(1, messageIds)
            .getResultList();
        for (Object[] row : rows) {
            result.put((Long) row[0],
                new ReceiptCounts(((Number) row[1]).longValue(),
                    ((Number) row[2]).longValue(),
                    ((Number) row[3]).longValue()));
        }
        return result;
    }
}
