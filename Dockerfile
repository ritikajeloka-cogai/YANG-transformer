# syntax=docker/dockerfile:1

FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml ./
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S torrera \
    && adduser -S torrera -G torrera \
    && mkdir -p /app/logs \
    && chown -R torrera:torrera /app

COPY --from=builder --chown=torrera:torrera /build/target/jtransformer-1.0.jar /app/app.jar

USER torrera:torrera

EXPOSE 8082

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider "http://localhost:${SERVER_PORT:-8082}/actuator/health" || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
