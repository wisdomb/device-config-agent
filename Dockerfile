# --- build stage: compile and run tests, produce the shaded jar ---
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B verify

# --- run stage: slim JRE with just the jar ---
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/device-config-agent-*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
