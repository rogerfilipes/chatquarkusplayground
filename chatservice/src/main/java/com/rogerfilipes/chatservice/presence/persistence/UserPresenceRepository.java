package com.rogerfilipes.chatservice.presence.persistence;

import java.util.Collection;
import java.util.List;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;

@ApplicationScoped
public class UserPresenceRepository implements PanacheRepositoryBase<UserPresence, String> {

    public void createIfAbsent(String userId) {
        getEntityManager().createNativeQuery(
                "INSERT INTO user_presence (user_id, selected_status, visible_status, updated_at) "
                    + "VALUES (?1, 'ONLINE', 'OFFLINE', now()) ON CONFLICT (user_id) DO NOTHING")
            .setParameter(1, userId)
            .executeUpdate();
    }

    public UserPresence findByUserId(String userId) {
        return findById(userId, LockModeType.PESSIMISTIC_WRITE);
    }

    public List<PresenceSnapshotRow> snapshotFor(Collection<String> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        return getEntityManager().createQuery(
                "select new com.rogerfilipes.chatservice.presence.persistence.PresenceSnapshotRow("
                    + "p.userId, p.visibleStatus) "
                    + "from UserPresence p where p.userId in ?1", PresenceSnapshotRow.class)
            .setParameter(1, userIds)
            .getResultList();
    }
}
