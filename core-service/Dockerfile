FROM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /app

COPY pom.xml .
COPY common-events ./common-events
COPY core-service ./core-service
COPY ingestion-service ./ingestion-service
COPY ai-matcher-service ./ai-matcher-service

RUN mvn -pl core-service -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=builder /app/core-service/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
