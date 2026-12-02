# Java 25 and virtual threads

## Overview

The microservices target Java 25, the latest LTS release, and run request handling on virtual threads (Project Loom). Virtual threads are lightweight threads managed by the JVM, so a blocking call (database query, HTTP call) no longer ties up an operating system thread. This gives the throughput of asynchronous code while keeping a simple, blocking, thread-per-request programming model.

Java 25 was chosen over the previous LTS, Java 21, because of virtual thread pinning. In Java 21, a virtual thread that blocks inside a `synchronized` block is pinned to its carrier thread, which can exhaust the carrier pool when libraries use `synchronized` internally. JEP 491 (JDK 24) removed this limitation, making Java 25 the first LTS where virtual threads work with `synchronized` code without pinning.

## Where it is used

- [order-service/build.gradle](../../order-service/build.gradle): Java toolchain set to version 25.
- [order-service/src/main/resources/application.yaml](../../order-service/src/main/resources/application.yaml): `spring.threads.virtual.enabled: true`.

## How it is used

- The Gradle Java toolchain pins the language version, so the build uses JDK 25 regardless of the JDK that launches Gradle.
- Enabling `spring.threads.virtual.enabled` makes Spring Boot run the embedded Tomcat request handlers, `@Async` tasks and scheduled tasks on virtual threads, with no changes to application code.
- Code avoids the cases that still pin virtual threads in Java 25: blocking inside native code and blocking inside class initializers.

## How to verify

1. Check the toolchain and the property:

   ```bash
   grep -n "languageVersion" order-service/build.gradle
   grep -n -A2 "threads" order-service/src/main/resources/application.yaml
   ```

2. Build and run the tests with JDK 25:

   ```bash
   cd order-service
   ./gradlew integrationTest
   ```

   The build succeeds and the application context loads with virtual threads enabled.

## Related ADRs

- [ADR-0005: Use LTS runtime versions](../adrs/platform/0005-use-lts-runtime-versions.md)
- [ADR-0006: Java 25 for Java microservices](../adrs/platform/0006-java-25.md)
