package com.rogerfilipes.chatservice.command;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;

/**
 * decorator for metrics
 * @param <C>
 */
final class ObservedCommandHandler<C extends Command> implements CommandHandler<C> {

    private final CommandHandler<C> delegate;
    private final Tracer tracer;
    private final MeterRegistry meters;

    ObservedCommandHandler(CommandHandler<C> delegate, Tracer tracer, MeterRegistry meters) {
        this.delegate = delegate;
        this.tracer = tracer;
        this.meters = meters;
    }

    @Override
    public Class<C> commandType() {
        return delegate.commandType();
    }

    @Override
    public void handle(C command, ClientReply reply) {
        String commandName = command.getClass().getSimpleName();
        Span span = tracer.spanBuilder("command.handle " + commandName)
            .setSpanKind(SpanKind.SERVER)
            .startSpan();
        Timer.Sample sample = Timer.start(meters);
        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("chat.command.type", commandName);
            delegate.handle(command, reply);
        } catch (RuntimeException e) {
            span.recordException(e);
            throw e;
        } finally {
            sample.stop(meters.timer("chat.commands", "command", commandName));
            span.end();
        }
    }
}
