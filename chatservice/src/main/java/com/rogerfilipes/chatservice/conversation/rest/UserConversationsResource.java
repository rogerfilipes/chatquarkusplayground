package com.rogerfilipes.chatservice.conversation.rest;

import java.util.List;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import com.rogerfilipes.chatservice.conversation.ConversationService;
import com.rogerfilipes.chatservice.conversation.model.ConversationView;

@Path("/users/{userId}/conversations")
@Produces(MediaType.APPLICATION_JSON)
public class UserConversationsResource {

    @Inject
    ConversationService conversations;

    @GET
    public List<ConversationView> list(@PathParam("userId") String userId) {
        return conversations.listFor(userId);
    }
}
