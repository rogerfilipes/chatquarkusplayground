package com.rogerfilipes.chatservice.command;

public interface CommandHandler<C extends Command> {

    Class<C> commandType();

    void handle(C command, ClientReply reply);
}
