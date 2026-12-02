# ADR-0008: Multi-stage Docker images

## Status

Accepted

## Context

Each microservice is deployed as a Docker image. Building the application requires a full JDK and the build tool, but running it only requires a JRE. Shipping build tools in the deployed image makes it larger and increases its attack surface.

## Decision

Each Java microservice has a `Dockerfile` in its own folder with two stages:

- Build stage based on `eclipse-temurin:<java-version>-jdk`:
  - Copies the Gradle build files first and downloads dependencies, so this layer is cached while the build files do not change.
  - Copies the sources and builds the executable jar with `bootJar`.
  - Does not run tests; they require Docker (Testcontainers) and run in the build pipeline.
- Runtime stage based on `eclipse-temurin:<java-version>-jre`:
  - Contains only the executable jar, named after the microservice (for example, `order-service.jar`).
  - Runs as a non-root system user.

The build context is the repository root, so the image can include the shared kernel ([ADR-0017](../../architecture/0017-shared-kernel.md)). Images are built with `docker build -f <microservice>/Dockerfile .` from the root.

Each microservice has a `Dockerfile.dockerignore` next to its `Dockerfile` that sends only the folders the image needs (the microservice and the shared kernel) and excludes build output and IDE files.

## Consequences

- Deployed images contain no compiler or build tool, which makes them smaller and reduces the attack surface.
- Builds are reproducible on any machine with Docker, without a local JDK.
- Dependency downloads are cached between builds.
- Tests must run in a separate step before building the image.

## Examples

### Good: Separate build and runtime stages

```dockerfile
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY shared-kernel shared-kernel
COPY order-service/gradlew order-service/settings.gradle order-service/build.gradle order-service/
COPY order-service/gradle order-service/gradle
WORKDIR /workspace/order-service
RUN ./gradlew dependencies --no-daemon > /dev/null
COPY order-service/src src
RUN ./gradlew bootJar --no-daemon -x test \
    && cp build/libs/*-SNAPSHOT.jar order-service.jar

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build --chown=app:app /workspace/order-service/order-service.jar order-service.jar
USER app
ENTRYPOINT ["java", "-jar", "order-service.jar"]
```

### Bad: Single stage with the JDK, running as root

```dockerfile
FROM eclipse-temurin:25-jdk
COPY . .
RUN ./gradlew bootJar
ENTRYPOINT ["java", "-jar", "build/libs/app.jar"]
```

## Real world examples

- [order-service/Dockerfile](../../../../order-service/Dockerfile)
- [order-service/Dockerfile.dockerignore](../../../../order-service/Dockerfile.dockerignore)

## Related ADRs

- [ADR-0006: Java 25 for Java microservices](../../platform/0006-java-25.md)
- [ADR-0009: Root Compose development environment](0009-root-compose-development-environment.md)
- [ADR-0017: Shared kernel](../../architecture/0017-shared-kernel.md)
