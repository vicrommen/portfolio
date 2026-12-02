# syntax=docker/dockerfile:1
# Build context: repository root (the service depends on ../shared-kernel through a Gradle composite build)
#   docker build -f order-service/Dockerfile -t order-service:local .

# Stage 1: build the executable jar with the full JDK
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Shared kernel included in the composite build
COPY shared-kernel shared-kernel

# Copy the build definition first so dependency downloads are cached
# as long as the build files do not change
COPY order-service/gradlew order-service/settings.gradle order-service/build.gradle order-service/
COPY order-service/gradle order-service/gradle
WORKDIR /workspace/order-service
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew dependencies --no-daemon > /dev/null

COPY order-service/src src
# Tests are not run here: they need Docker (Testcontainers) and run in the build pipeline instead
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew bootJar --no-daemon -x test \
    && cp build/libs/*-SNAPSHOT.jar order-service.jar

# Stage 2: runtime image with only the JRE
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build --chown=app:app /workspace/order-service/order-service.jar order-service.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "order-service.jar"]
