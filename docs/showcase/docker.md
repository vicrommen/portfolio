# Docker multi-stage images

## Overview

Each microservice is packaged as a Docker image built with a multi-stage `Dockerfile`. The first stage uses the full JDK to compile and package the application; the second stage contains only the JRE and the executable jar. The deployed image therefore carries no compiler or build tool, which keeps it smaller and reduces its attack surface.

## Where it is used

- [order-service/Dockerfile](../../order-service/Dockerfile): build and runtime stages.
- [order-service/Dockerfile.dockerignore](../../order-service/Dockerfile.dockerignore): sends only `order-service` and `shared-kernel` to the build, without build output or IDE files.

## How it is used

- Build context: the repository root, because the service depends on the `shared-kernel` module through a Gradle composite build.
- Build stage (`eclipse-temurin:25-jdk`): copies the shared kernel and the Gradle build files first and downloads the dependencies, so that layer is cached while the build files do not change. Then it copies the sources and builds the jar with `bootJar`.
- Runtime stage (`eclipse-temurin:25-jre`): copies only `order-service.jar` from the build stage and runs it as a non-root user.
- Tests are not run during the image build: they use Testcontainers, which needs Docker, so they run as a separate step.

## How to verify

1. From the repository root, build the image. The build context is the root so the image can include the shared kernel:

   ```bash
   docker build -f order-service/Dockerfile -t order-service:local .
   ```

2. Check that the runtime image has only a JRE, runs as a non-root user and contains only the jar:

   ```bash
   docker run --rm --entrypoint sh order-service:local -c 'whoami; java -version 2>&1 | head -1; which javac || echo "no javac"; ls /app'
   ```

   Expected output: `app`, an OpenJDK 25 version line, `no javac` and `order-service.jar`.

## Related ADRs

- [ADR-0008: Multi-stage Docker images](../adrs/infrastructure/docker/0008-multi-stage-docker-images.md)
- [ADR-0006: Java 25 for Java microservices](../adrs/platform/0006-java-25.md)
