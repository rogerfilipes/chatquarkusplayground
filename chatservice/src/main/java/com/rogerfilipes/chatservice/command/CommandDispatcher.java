package com.rogerfilipes.chatservice.command;

import java.util.HashMap;
import java.util.Map;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;

@ApplicationScoped
public class CommandDispatcher {

    private final Map<Class<? extends Command>, CommandHandler<? extends Command>> handlers = new HashMap<>();

    public CommandDispatcher(Instance<CommandHandler<?>> handlers, CommandObservability observability) {
        for (CommandHandler<?> handler : handlers) {
            this.handlers.put(handler.commandType(), observability.wrap(handler));
        }
    }

    @SuppressWarnings("unchecked")
    public <C extends Command> void dispatch(C command, ClientReply reply) {
        CommandHandler<C> handler = (CommandHandler<C>) handlers.get(command.getClass());
        if (handler == null) {
            Log.warnf("No handler registered for command %s", command.getClass().getSimpleName());
            return;
        }
        handler.handle(command, reply);
    }
}
