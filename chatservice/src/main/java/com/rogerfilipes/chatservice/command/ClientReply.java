package com.rogerfilipes.chatservice.command;

import com.rogerfilipes.chatservice.event.Event;

/**
 * proxies the connection to the connected client
 */
@FunctionalInterface
public interface ClientReply {

    void send(Event event);
}
