package com.rogerfilipes.chatservice.conversation.rest;

import java.util.List;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import com.rogerfilipes.chatservice.conversation.ConversationService;
import com.rogerfilipes.chatservice.conversation.model.ConversationView;
import com.rogerfilipes.chatservice.conversation.model.CreateConversationRequest;
import com.rogerfilipes.chatservice.messaging.model.MessageView;

@Path("/conversations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ConversationResource {

    @Inject
    ConversationService conversations;

    @POST
    public ConversationView create(CreateConversationRequest request) {
        return conversations.create(request);
    }

    @GET
    @Path("/{id}/messages")
    public List<MessageView> messages(@PathParam("id") Long conversationId) {
        return conversations.history(conversationId);
    }
}
