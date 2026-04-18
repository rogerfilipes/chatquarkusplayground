package com.rogerfilipes.chatservice.presence.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_presence")
public class UserPresence {

    @Id
    @Column(name = "user_id")
    public String userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "selected_status")
    public SelectedStatus selectedStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "visible_status")
    public VisibleStatus visibleStatus;

    @Column(name = "updated_at")
    public Instant updatedAt;

    public UserPresence() {
    }
}
