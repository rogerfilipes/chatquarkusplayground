package com.rogerfilipes.chatservice.presence.rest;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import com.rogerfilipes.chatservice.presence.PresenceService;
import com.rogerfilipes.chatservice.presence.model.PresenceView;
import com.rogerfilipes.chatservice.presence.persistence.UserPresence;
import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;

@Path("/presence")
@Produces(MediaType.APPLICATION_JSON)
public class PresenceResource {

    @Inject
    PresenceService presence;

    @GET
    @Path("/{userId}")
    public PresenceView get(@PathParam("userId") String userId) {
        UserPresence row = presence.current(userId);
        if (row == null) {
            return new PresenceView(VisibleStatus.OFFLINE);
        }
        return new PresenceView(row.visibleStatus);
    }
}
