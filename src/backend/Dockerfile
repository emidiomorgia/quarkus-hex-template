# syntax=docker/dockerfile:1
# Immagine JVM del backend Quarkus, build multi-stage: non servono JDK e Maven sull'host.
#   docker build -t catalog-backend src/backend
#   docker run -p 8080:8080 -e DB_URL=... -e MONGO_URL=... -e KAFKA_BOOTSTRAP_SERVERS=... catalog-backend
# Variabili di configurazione (profilo prod): DB_URL, DB_REACTIVE_URL, DB_USERNAME, DB_PASSWORD, MONGO_URL,
# KAFKA_BOOTSTRAP_SERVERS.

# --- Build ------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
# Prima solo il pom: lo strato delle dipendenze resta in cache finche' il pom non cambia
COPY pom.xml lombok.config ./
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# --- Runtime (layout fast-jar di Quarkus) -----------------------------------
FROM registry.access.redhat.com/ubi9/openjdk-25-runtime
ENV LANGUAGE='en_US:en'

COPY --from=build --chown=185 /build/target/quarkus-app/lib/ /deployments/lib/
COPY --from=build --chown=185 /build/target/quarkus-app/*.jar /deployments/
COPY --from=build --chown=185 /build/target/quarkus-app/app/ /deployments/app/
COPY --from=build --chown=185 /build/target/quarkus-app/quarkus/ /deployments/quarkus/

EXPOSE 8080
USER 185
ENV JAVA_OPTS_APPEND="-Dquarkus.http.host=0.0.0.0 -Djava.util.logging.manager=org.jboss.logmanager.LogManager"
ENV JAVA_APP_JAR="/deployments/quarkus-run.jar"

ENTRYPOINT [ "/opt/jboss/container/java/run/run-java.sh" ]
