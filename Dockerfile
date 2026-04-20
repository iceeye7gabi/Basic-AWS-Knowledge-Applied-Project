# Build stage: compile a single runnable JAR (mirrors a CI "build artifact" you would promote across environments).
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -q -e -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -q -e -DskipTests package

# Runtime stage: small JVM-only image (similar in spirit to shipping a container to ECS/Fargate).
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S demo && adduser -S demo -G demo
USER demo

COPY --from=build /app/target/cloud-foundations-demo-*.jar /app/app.jar

EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
