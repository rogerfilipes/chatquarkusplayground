# Multi-stage build for the chatservice Quarkus app (JVM / fast-jar).
# Self-contained: `docker compose --profile apps up --build` builds straight from
# source - no host Maven and no pre-built target/ required.

# ---- build ----
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /project
COPY pom.xml .
COPY src ./src
# Tests need a Docker daemon (Testcontainers) that isn't available inside the image
# build, so skip them here and run `mvn test` on the host instead.
# The cache mount keeps the ~/.m2 repo warm across rebuilds.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests clean package

# ---- runtime ----
FROM registry.access.redhat.com/ubi9/openjdk-25-runtime:1.24
ENV LANGUAGE='en_US:en'
# Fast-jar layout, libs first so the layer cache survives app-only code changes.
COPY --chown=185 --from=build /project/target/quarkus-app/lib/ /deployments/lib/
COPY --chown=185 --from=build /project/target/quarkus-app/*.jar /deployments/
COPY --chown=185 --from=build /project/target/quarkus-app/app/ /deployments/app/
COPY --chown=185 --from=build /project/target/quarkus-app/quarkus/ /deployments/quarkus/
EXPOSE 8080
USER 185
# ZGC (generational by default on JDK 25): pauses that don't scale with heap size, so a node
# holding tens of thousands of WebSocket connections (large live set) doesn't stall on GC.
# Set it through GC_CONTAINER_OPTIONS (the run-java.sh GC hook) so it replaces the image's
# default -XX:+UseParallelGC; appending -XX:+UseZGC instead selects two GCs and the JVM won't start.
ENV GC_CONTAINER_OPTIONS="-XX:+UseZGC"
ENV JAVA_OPTS_APPEND="-Dquarkus.http.host=0.0.0.0 -Djava.util.logging.manager=org.jboss.logmanager.LogManager"
ENV JAVA_APP_JAR="/deployments/quarkus-run.jar"
ENTRYPOINT [ "/opt/jboss/container/java/run/run-java.sh" ]
