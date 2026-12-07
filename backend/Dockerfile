# Multi-stage production Dockerfile for FindIt Spring Boot backend (Java 21)

FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Cache Maven dependencies first
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Build executable Spring Boot JAR
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Non-root runtime user, upload directories, and TiDB truststore directory
RUN addgroup -S findit && adduser -S findit -G findit \
    && mkdir -p /app/uploads /var/data/uploads /etc/secrets \
    && chown -R findit:findit /app /var/data/uploads /etc/secrets

COPY --from=builder --chown=findit:findit /app/target/findit-0.0.1-SNAPSHOT.jar /app/app.jar
COPY --chown=findit:findit docker-entrypoint.sh /app/docker-entrypoint.sh
RUN sed -i 's/\r$//' /app/docker-entrypoint.sh && chmod +x /app/docker-entrypoint.sh

USER findit

ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080

ENTRYPOINT ["/app/docker-entrypoint.sh"]
