package com.rogerfilipes.chatservice.metrics;

import java.util.List;

import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.config.MeterFilter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class MetricsConfig {

    @Produces
    @Singleton
    public MeterFilter nodeTag(@ConfigProperty(name = "chat.node.id") String nodeId) {
        return MeterFilter.commonTags(List.of(Tag.of("node", nodeId)));
    }
}
