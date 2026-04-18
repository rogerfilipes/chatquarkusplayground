package com.rogerfilipes.chatservice.command.handler;

import com.rogerfilipes.chatservice.command.ClientReply;
import com.rogerfilipes.chatservice.command.CommandHandler;
import com.rogerfilipes.chatservice.command.model.SetTyping;
import com.rogerfilipes.chatservice.messaging.TypingService;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class SetTypingHandler implements CommandHandler<SetTyping> {

    private final TypingService typing;

    public SetTypingHandler(TypingService typing) {
        this.typing = typing;
    }

    @Override
    public Class<SetTyping> commandType() {
        return SetTyping.class;
    }

    @Override
    public void handle(SetTyping cmd, ClientReply reply) {
        typing.relay(cmd.getUserId(), cmd.getConversationId(), cmd.getState());
    }
}
