package com.rogerfilipes.chatservice.command;

import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class CommandObservability {

    private final Tracer tracer;
    private final MeterRegistry meters;

    public CommandObservability(OpenTelemetry otel, MeterRegistry meters) {
        this.tracer = otel.getTracer("chatservice");
        this.meters = meters;
    }

    public <C extends Command> CommandHandler<C> wrap(CommandHandler<C> handler) {
        return new ObservedCommandHandler<>(handler, tracer, meters);
    }
}
