package com.rogerfilipes.messagerouter.routing;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import io.quarkus.logging.Log;
import io.quarkus.redis.datasource.stream.ClaimedMessages;
import io.quarkus.redis.datasource.stream.StreamCommands;
import io.quarkus.redis.datasource.stream.StreamMessage;
import io.quarkus.redis.datasource.stream.XGroupCreateArgs;
import io.quarkus.redis.datasource.stream.XReadGroupArgs;

class StreamConsumer {

    private static final String CURSOR_START = "0-0";

    private final StreamCommands<String, String, String> stream;
    private final String streamKey;
    private final String group;
    private final String consumer;
    private final Duration claimMinIdle;
    private final Duration claimInterval;
    private final Consumer<Map<String, String>> handler;

    private volatile boolean running = true;
    private ExecutorService thread;

    StreamConsumer(StreamCommands<String, String, String> stream, String streamKey, String group, String consumer,
                   Duration claimMinIdle, Duration claimInterval, Consumer<Map<String, String>> handler) {
        this.stream = stream;
        this.streamKey = streamKey;
        this.group = group;
        this.consumer = consumer;
        this.claimMinIdle = claimMinIdle;
        this.claimInterval = claimInterval;
        this.handler = handler;
    }

    void start() {
        ensureGroup();
        thread = Executors.newSingleThreadExecutor(r -> new Thread(r, streamKey + "-consumer"));
        thread.submit(this::loop);
        Log.infof("Consuming %s as group=%s consumer=%s", streamKey, group, consumer);
    }

    void stop() {
        running = false;
        if (thread != null) {
            thread.shutdownNow();
        }
    }

    // create consumer group
    private void ensureGroup() {
        try {
            // XGROUP CREATE <streamKey> <group> $ MKSTREAM
            stream.xgroupCreate(streamKey, group, "$", new XGroupCreateArgs().mkstream());
        } catch (Exception e) {
            Log.debugf("Consumer group %s already present on %s", group, streamKey);
        }
    }

    private void loop() {
        XReadGroupArgs args = new XReadGroupArgs().count(16).block(Duration.ofSeconds(2));
        long lastClaim = 0;
        while (running) {
            try {
                // XREADGROUP GROUP <group> <consumer> COUNT 16 BLOCK 2000 STREAMS <streamKey> >
                for (StreamMessage<String, String, String> message : stream.xreadgroup(group, consumer, streamKey, ">", args)) {
                    deliver(message);
                }
                long now = System.currentTimeMillis();
                if (now - lastClaim >= claimInterval.toMillis()) {
                    reclaimStale();
                    lastClaim = now;
                }
            } catch (Exception e) {
                if (!running) {
                    break;
                }
                if (isMissingGroup(e)) {
                    ensureGroup();
                }
                if (!backoff(e)) {
                    break;
                }
            }
        }
    }

    /**
     * messages reclaimed by other service but never ack (the evalable time to process the message expired)
     */
    private void reclaimStale() {
        String cursor = CURSOR_START;
        do {
            // XAUTOCLAIM <streamKey> <group> <consumer> <claimMinIdle-ms> <cursor> COUNT 16
            ClaimedMessages<String, String, String> claimed =
                stream.xautoclaim(streamKey, group, consumer, claimMinIdle, cursor, 16);
            for (StreamMessage<String, String, String> message : claimed.getMessages()) {
                Log.warnf("Reclaiming stale entry %s on %s (idle > %s)", message.id(), streamKey, claimMinIdle);
                deliver(message);
            }
            cursor = claimed.getId();
        } while (running && !CURSOR_START.equals(cursor));
    }

    private void deliver(StreamMessage<String, String, String> message) {
        handler.accept(message.payload());
        // XACK <streamKey> <group> <message-id>
        stream.xack(streamKey, group, message.id());
    }

    private boolean backoff(Exception e) {
        Log.errorf(e, "Error consuming %s", streamKey);
        try {
            Thread.sleep(200);
            return true;
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static boolean isMissingGroup(Exception e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            String message = t.getMessage();
            if (message != null && message.contains("NOGROUP")) {
                return true;
            }
        }
        return false;
    }
}
