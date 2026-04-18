package com.rogerfilipes.chatservice.contact.rest;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import com.rogerfilipes.chatservice.contact.ContactService;
import com.rogerfilipes.chatservice.contact.model.AddContactRequest;
import com.rogerfilipes.chatservice.contact.model.ContactView;
import com.rogerfilipes.chatservice.contact.persistence.FriendshipRepository;
import com.rogerfilipes.chatservice.event.ContactAdded;
import com.rogerfilipes.chatservice.event.ContactRemoved;
import com.rogerfilipes.chatservice.presence.persistence.PresenceSnapshotRow;
import com.rogerfilipes.chatservice.presence.persistence.UserPresenceRepository;
import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;
import com.rogerfilipes.chatservice.routing.RouterPublisher;
import com.rogerfilipes.chatservice.user.persistence.User;
import com.rogerfilipes.chatservice.user.persistence.UserRepository;

@Path("/users/{userId}/contacts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ContactResource {

    @Inject
    ContactService contactService;

    @Inject
    RouterPublisher router;

    @Inject
    FriendshipRepository friendships;

    @Inject
    UserRepository users;

    @Inject
    UserPresenceRepository presence;

    @POST
    public Response add(@PathParam("userId") String userId, AddContactRequest request) {
        contactService.add(userId, request.getContactId())
                .ifPresent(ownerName ->
            router.publish(new ContactAdded(userId, ownerName), List.of(request.getContactId())));
        return Response.status(Response.Status.CREATED).build();
    }

    @DELETE
    @Path("/{contactId}")
    public Response remove(@PathParam("userId") String userId, @PathParam("contactId") String contactId) {
        contactService.remove(userId, contactId)
                .ifPresent(actorName ->
            router.publish(new ContactRemoved(userId), List.of(contactId)));
        return Response.noContent().build();
    }

    @GET
    @Transactional
    public List<ContactView> list(@PathParam("userId") String userId, @QueryParam("search") String search) {
        List<String> friendIds = friendships.friendsOf(userId);

        Map<String, User> usersById = users.list("id in ?1", friendIds.isEmpty() ? List.of("") : friendIds)
            .stream().collect(Collectors.toMap(u -> u.id, u -> u));
        Map<String, PresenceSnapshotRow> presenceById = presence.snapshotFor(friendIds).stream()
            .collect(Collectors.toMap(PresenceSnapshotRow::getUserId, p -> p));

        String needle = search == null ? null : search.toLowerCase(Locale.ROOT);
        return friendIds.stream()
            .map(friendId -> {
                User u = usersById.get(friendId);
                String displayName = u != null ? u.displayName : null;
                PresenceSnapshotRow p = presenceById.get(friendId);
                VisibleStatus visible = p != null ? p.getVisibleStatus() : VisibleStatus.OFFLINE;
                return new ContactView(friendId, displayName, visible);
            })
            .filter(view -> matches(view, needle))
            .toList();
    }

    private static boolean matches(ContactView view, String needle) {
        if (needle == null || needle.isBlank()) {
            return true;
        }
        if (view.getContactId() != null && view.getContactId().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        return view.getDisplayName() != null && view.getDisplayName().toLowerCase(Locale.ROOT).contains(needle);
    }
}
