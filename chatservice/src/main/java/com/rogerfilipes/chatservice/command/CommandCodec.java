package com.rogerfilipes.chatservice.command;

import java.util.Locale;
import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;

import com.rogerfilipes.chatservice.command.model.ChangeStatus;
import com.rogerfilipes.chatservice.command.model.MarkRead;
import com.rogerfilipes.chatservice.command.model.SendMessage;
import com.rogerfilipes.chatservice.command.model.SetTyping;
import com.rogerfilipes.chatservice.command.model.Sync;
import com.rogerfilipes.chatservice.presence.persistence.SelectedStatus;

/**
 * parses string to the respective command, (jackson poly serialization not working correclty in native)
 */
@ApplicationScoped
public class CommandCodec {

    private final ObjectMapper mapper;

    public CommandCodec(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public Optional<Command> decode(String userId, String raw) {
        JsonNode f = parse(raw);
        if (f == null || !f.hasNonNull("type")) {
            return Optional.empty();
        }
        Optional<CommandType> type = CommandType.fromValue(f.get("type").asText());
        if (type.isEmpty()) {
            return Optional.empty();
        }
        return switch (type.get()) {
            case MESSAGE_SEND -> Optional.of(new SendMessage(
                userId, asLong(f, "conversationId"), textContent(f), text(f, "clientMsgId")));
            case MESSAGE_READ -> Optional.of(new MarkRead(
                userId, asLong(f, "conversationId"), asLong(f, "messageId")));
            case TYPING -> Optional.of(new SetTyping(
                userId, asLong(f, "conversationId"), text(f, "state")));
            case SYNC -> Optional.of(new Sync(userId, asLong(f, "after")));
            case STATUS_CHANGE -> selectedStatus(text(f, "status"))
                .map(s -> new ChangeStatus(userId, s));
        };
    }

    private static Optional<SelectedStatus> selectedStatus(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(SelectedStatus.valueOf(raw.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private JsonNode parse(String raw) {
        try {
            JsonNode node = mapper.readTree(raw);
            return node != null && node.isObject() ? node : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String textContent(JsonNode node) {
        JsonNode value = node.get("content");
        return value != null && value.isTextual() ? value.asText() : null;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static Long asLong(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asLong();
    }
}
