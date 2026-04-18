package com.rogerfilipes.chatservice.presence;

import java.util.HashMap;
import java.util.Map;

import io.quarkus.logging.Log;
import io.quarkus.scheduler.Scheduled;
import io.quarkus.websockets.next.OpenConnections;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class PresenceMaintenance {

    @Inject
    OpenConnections connections;

    @Inject
    ConnectionRegistry registry;

    @Inject
    PresenceService presenceService;

    @Inject
    PresencePublisher publisher;

    // Renew at ~1/3 of the connection TTL so a couple of missed beats (GC pause, brief redeploy)
    // don't let a still-live connection's presence key lapse and flip the user offline by mistake.
    @Scheduled(every = "{chat.presence.renew.interval}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void renewConnections() {
        Map<String, String> byConnId = new HashMap<>();
        connections.stream().forEach(c -> byConnId.put(c.id(), c.pathParam("userId")));
        registry.renew(byConnId);
    }

    @Scheduled(every = "{chat.presence.purge.interval}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void purgeExpired() {
        for (String userId : registry.purgeExpired()) {
            publisher.publish(presenceService.recompute(userId));
            Log.debugf("Purged stale connection(s) for user=%s", userId);
        }
    }
}
