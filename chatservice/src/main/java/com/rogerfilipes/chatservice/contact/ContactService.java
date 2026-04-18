package com.rogerfilipes.chatservice.contact;

import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import com.rogerfilipes.chatservice.contact.persistence.FriendshipRepository;
import com.rogerfilipes.chatservice.user.persistence.User;
import com.rogerfilipes.chatservice.user.persistence.UserRepository;

@ApplicationScoped
public class ContactService {

    private final FriendshipRepository friendships;
    private final UserRepository users;

    public ContactService(FriendshipRepository friendships, UserRepository users) {
        this.friendships = friendships;
        this.users = users;
    }

    @Transactional
    public Optional<String> add(String userId, String otherId) {
        return friendships.link(userId, otherId) ? Optional.of(displayName(userId)) : Optional.empty();
    }

    @Transactional
    public Optional<String> remove(String userId, String otherId) {
        return friendships.unlink(userId, otherId) ? Optional.of(displayName(userId)) : Optional.empty();
    }

    private String displayName(String userId) {
        User user = users.findById(userId);
        return user != null ? user.displayName : userId;
    }
}
