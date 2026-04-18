package com.rogerfilipes.chatservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rogerfilipes.chatservice.presence.persistence.SelectedStatus;
import com.rogerfilipes.chatservice.presence.persistence.UserPresence;
import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;
import com.rogerfilipes.chatservice.presence.ConnectionRegistry;
import com.rogerfilipes.chatservice.presence.model.PresenceChange;
import com.rogerfilipes.chatservice.presence.PresenceService;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

@QuarkusTest
class PresenceServiceTest {

    @Inject
    ConnectionRegistry connections;

    @Inject
    PresenceService presence;

    @Test
    void invisibleAppearsOfflineWhileStillConnected() {
        connections.register("c-inv", "ps-inv", "node-test");
        presence.changeSelectedStatus("ps-inv", SelectedStatus.INVISIBLE);

        UserPresence row = presence.current("ps-inv");
        assertEquals(SelectedStatus.INVISIBLE, row.selectedStatus);
        assertEquals(VisibleStatus.OFFLINE, row.visibleStatus, "invisible hides the user from friends");
    }

    @Test
    void busyIsVisibleWhileConnected() {
        connections.register("c-busy", "ps-busy", "node-test");
        presence.changeSelectedStatus("ps-busy", SelectedStatus.BUSY);

        assertEquals(VisibleStatus.BUSY, presence.current("ps-busy").visibleStatus);
    }

    @Test
    void staysOnlineUntilLastConnectionGoes() {
        connections.register("c1", "ps-multi", "node-test");
        connections.register("c2", "ps-multi", "node-test");

        assertEquals(VisibleStatus.ONLINE, presence.recompute("ps-multi").getVisibleStatus());

        connections.deregister("c1", "ps-multi");
        assertTrue(presence.recompute("ps-multi").isChanged() == false);
        assertEquals(VisibleStatus.ONLINE, presence.current("ps-multi").visibleStatus);

        connections.deregister("c2", "ps-multi");
        assertEquals(VisibleStatus.OFFLINE, presence.recompute("ps-multi").getVisibleStatus());
    }

    @Test
    void statusChangeIsDetected() {
        connections.register("c-ver", "ps-ver", "node-test");
        presence.recompute("ps-ver");

        PresenceChange change = presence.changeSelectedStatus("ps-ver", SelectedStatus.AWAY);
        assertTrue(change.isChanged(), "selecting a new status must be reported as a change");
        assertEquals(VisibleStatus.AWAY, change.getVisibleStatus());
    }
}
