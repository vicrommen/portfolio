# syntax=docker/dockerfile:1
# Build context: repository root (the service depends on ../shared-kernel through a Gradle composite build)
#   docker build -f inventory-service/Dockerfile -t inventory-service:local .

# Stage 1: build the executable jar with the full JDK
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Shared kernel included in the composite build
COPY shared-kernel shared-kernel

# Copy the build definition first so dependency downloads are cached
# as long as the build files do not change
COPY inventory-service/gradlew inventory-service/settings.gradle inventory-service/build.gradle inventory-service/
COPY inventory-service/gradle inventory-service/gradle
WORKDIR /workspace/inventory-service
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew dependencies --no-daemon > /dev/null

COPY inventory-service/src src
# Tests are not run here: they need Docker (Testcontainers) and run in the build pipeline instead
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew bootJar --no-daemon -x test \
    && cp build/libs/*-SNAPSHOT.jar inventory-service.jar

# Stage 2: runtime image with only the JRE
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build --chown=app:app /workspace/inventory-service/inventory-service.jar inventory-service.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "inventory-service.jar"]
