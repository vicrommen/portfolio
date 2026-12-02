# Java 27 and virtual threads

## Overview

The microservices target Java 27 and run request handling on virtual threads (Project Loom). Virtual threads are lightweight threads managed by the JVM, so a blocking call (database query, HTTP call) no longer ties up an operating system thread. This gives the throughput of asynchronous code while keeping a simple, blocking, thread-per-request programming model.

## Where it is used

- [order-service/build.gradle](../../order-service/build.gradle): Java toolchain set to version 27.
- [order-service/src/main/resources/application.yaml](../../order-service/src/main/resources/application.yaml): `spring.threads.virtual.enabled: true`.

## How it is used

- The Gradle Java toolchain pins the language version, so the build uses JDK 27 regardless of the JDK that launches Gradle.
- Enabling `spring.threads.virtual.enabled` makes Spring Boot run the embedded Tomcat request handlers, `@Async` tasks and scheduled tasks on virtual threads, with no changes to application code.

## How to verify

1. Check the toolchain and the property:

   ```bash
   grep -n "languageVersion" order-service/build.gradle
   grep -n -A2 "threads" order-service/src/main/resources/application.yaml
   ```

2. Build and run the tests with JDK 27:

   ```bash
   cd order-service
   ./gradlew test
   ```

   The build succeeds and the application context loads with virtual threads enabled.

## Related ADRs

- None yet.
