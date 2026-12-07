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

# Non-root runtime user and upload directory
RUN addgroup -S findit && adduser -S findit -G findit \
    && mkdir -p /app/uploads /var/data/uploads \
    && chown -R findit:findit /app /var/data/uploads

COPY --from=builder --chown=findit:findit /app/target/findit-0.0.1-SNAPSHOT.jar /app/app.jar

USER findit

ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE:-prod} -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
