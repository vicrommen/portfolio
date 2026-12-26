# Java and Spring

The language, runtime and framework of the Java microservices.

## Java 25 and virtual threads

### Overview

The microservices target Java 25, the latest LTS release, and run request handling on virtual threads (Project Loom). Virtual threads are lightweight threads managed by the JVM, so a blocking call (database query, HTTP call) no longer ties up an operating system thread. This gives the throughput of asynchronous code while keeping a simple, blocking, thread-per-request programming model.

Java 25 was chosen over the previous LTS, Java 21, because of virtual thread pinning. In Java 21, a virtual thread that blocks inside a `synchronized` block is pinned to its carrier thread, which can exhaust the carrier pool when libraries use `synchronized` internally. JEP 491 (JDK 24) removed this limitation, making Java 25 the first LTS where virtual threads work with `synchronized` code without pinning.

### Where it is used

- [order-service/build.gradle](../../order-service/build.gradle), [inventory-service/build.gradle](../../inventory-service/build.gradle) and [catalog-service/build.gradle](../../catalog-service/build.gradle): Java toolchain set to version 25.
- [order-service/src/main/resources/application.yaml](../../order-service/src/main/resources/application.yaml), [inventory-service/src/main/resources/application.yaml](../../inventory-service/src/main/resources/application.yaml) and [catalog-service/src/main/resources/application.yaml](../../catalog-service/src/main/resources/application.yaml): `spring.threads.virtual.enabled: true`.

### How it is used

- The Gradle Java toolchain pins the language version, so the build uses JDK 25 regardless of the JDK that launches Gradle.
- Enabling `spring.threads.virtual.enabled` makes Spring Boot run the embedded Tomcat request handlers, `@Async` tasks and scheduled tasks on virtual threads, with no changes to application code.
- Code avoids the cases that still pin virtual threads in Java 25: blocking inside native code and blocking inside class initializers.

### How to verify

1. Check the toolchain and the property:

   ```bash
   grep -n "languageVersion" order-service/build.gradle inventory-service/build.gradle catalog-service/build.gradle
   grep -n -A2 "threads" order-service/src/main/resources/application.yaml inventory-service/src/main/resources/application.yaml catalog-service/src/main/resources/application.yaml
   ```

2. Build and run the tests with JDK 25:

   ```bash
   cd order-service
   ./gradlew integrationTest
   ```

   The build succeeds and the application context loads with virtual threads enabled.

## Spring Boot 4

### Overview

The Java microservices are built on Spring Boot 4.2. Spring Boot provides the embedded web server, auto-configuration of the datasource, database migrations with Flyway and production-ready endpoints with Actuator.

### Where it is used

- [order-service/build.gradle](../../order-service/build.gradle): Spring Boot plugin and starters.
- [order-service/src/main/resources/application.yaml](../../order-service/src/main/resources/application.yaml): application configuration.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java): runs the application locally with its infrastructure provided by Testcontainers.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/time/ClockAutoConfiguration.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/time/ClockAutoConfiguration.java): auto-configuration shared by every microservice, published by the shared kernel as a separate Gradle feature.

### How it is used

- Configuration from the environment: the datasource is configured through standard variables such as `SPRING_DATASOURCE_URL`, so the same image runs in any environment without changes.
- Spring Boot Actuator exposes the health endpoint used to check that the service is up.
- Flyway is wired to run the database migrations on startup.
- Shared auto-configuration: configuration common to every microservice, such as the system clock passed to the domain, is a Spring Boot auto-configuration in the shared kernel's `spring` feature. A microservice gets it by requiring the feature in Gradle, and can still override each bean with its own.
- For local development, `./gradlew bootTestRun` starts the application with the Testcontainers configuration used by the tests, so no database needs to be installed or configured.

### How to verify

1. Make sure Docker is running.
2. Start the service with its infrastructure:

   ```bash
   cd order-service
   ./gradlew bootTestRun
   ```

   The log shows Flyway connecting to a PostgreSQL 18 container and `Started OrderServiceApplication`.

3. In another terminal, check the health endpoint:

   ```bash
   curl http://localhost:8080/actuator/health
   ```

   Expected: `"status":"UP"`.

4. Stop the application with `Ctrl+C`. Testcontainers removes the containers.

5. Check that the shared auto-configuration is applied, in the conditions report that Spring Boot prints in debug mode:

   ```bash
   ./gradlew bootTestRun --args='--debug' | grep -A1 'ClockAutoConfiguration#clock'
   ```

   Expected: `ClockAutoConfiguration#clock matched`, because the microservice declares no clock of its own. Stop the application with `Ctrl+C`.

## Related ADRs

- [ADR-0005: Use LTS runtime versions](../adrs/platform/0005-use-lts-runtime-versions.md)
- [ADR-0006: Java 25 for Java microservices](../adrs/platform/0006-java-25.md)
- [ADR-0012: Local development with Testcontainers](../adrs/infrastructure/0012-local-development-with-testcontainers.md)
- [ADR-0017: Shared kernel](../adrs/architecture/0017-shared-kernel.md)
- [ADR-0032: Time in the domain](../adrs/architecture/0032-time-in-the-domain.md)
- [ADR-0057: Shared Spring Boot configuration](../adrs/architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0058: Shared kernel library versions](../adrs/architecture/0058-shared-kernel-library-versions.md)
