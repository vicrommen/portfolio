# syntax=docker/dockerfile:1

# Stage 1: build the executable jar with the full JDK
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Copy the build definition first so dependency downloads are cached
# as long as the build files do not change
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew dependencies --no-daemon > /dev/null

COPY src src
# Tests are not run here: they need Docker (Testcontainers) and run in the build pipeline instead
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew bootJar --no-daemon -x test \
    && cp build/libs/*-SNAPSHOT.jar order-service.jar

# Stage 2: runtime image with only the JRE
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app
COPY --from=build --chown=app:app /workspace/order-service.jar order-service.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "order-service.jar"]
