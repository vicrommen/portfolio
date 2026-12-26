# Build and containers

How the microservices are built, packaged and run together.

## Gradle version catalog

### Overview

Dependencies and plugins are declared in a Gradle version catalog instead of being hardcoded in the build script. The catalog is the single place where coordinates and versions live, which keeps builds consistent and makes upgrades a one-line change.

### Where it is used

- [order-service/gradle/libs.versions.toml](../../order-service/gradle/libs.versions.toml): versions, libraries and plugins.
- [order-service/build.gradle](../../order-service/build.gradle): consumes the catalog through type-safe accessors such as `libs.spring.boot.starter.webmvc`.

### How it is used

- Plugin versions are declared once in `[versions]` and referenced with `version.ref`.
- Library versions are intentionally omitted when they are managed by the Spring Boot BOM, so the catalog never contradicts the versions Spring Boot has tested together.
- The build script references dependencies with `libs.*` accessors, which are checked at build time; a typo fails the build instead of silently resolving the wrong artifact.

### How to verify

1. Inspect the catalog and the build script:

   ```bash
   cat order-service/gradle/libs.versions.toml
   grep -n "libs\." order-service/build.gradle
   ```

2. Print the resolved dependency versions:

   ```bash
   cd order-service
   ./gradlew dependencies --configuration runtimeClasspath
   ```

   The output shows the versions resolved from the catalog and the Spring Boot BOM.

## Docker multi-stage images

### Overview

Each microservice is packaged as a Docker image built with a multi-stage `Dockerfile`. The first stage uses the full JDK to compile and package the application; the second stage contains only the JRE and the executable jar. The deployed image therefore carries no compiler or build tool, which keeps it smaller and reduces its attack surface.

### Where it is used

- [order-service/Dockerfile](../../order-service/Dockerfile), [inventory-service/Dockerfile](../../inventory-service/Dockerfile) and [catalog-service/Dockerfile](../../catalog-service/Dockerfile): build and runtime stages.
- [order-service/Dockerfile.dockerignore](../../order-service/Dockerfile.dockerignore): sends only `order-service` and `shared-kernel` to the build, without build output or IDE files.

### How it is used

- Build context: the repository root, because the service depends on the `shared-kernel` module through a Gradle composite build.
- Build stage (`eclipse-temurin:25-jdk`): copies the shared kernel and the Gradle build files first and downloads the dependencies, so that layer is cached while the build files do not change. Then it copies the sources and builds the jar with `bootJar`.
- Runtime stage (`eclipse-temurin:25-jre`): copies only `order-service.jar` from the build stage and runs it as a non-root user.
- Tests are not run during the image build: they use Testcontainers, which needs Docker, so they run as a separate step.

### How to verify

1. From the repository root, build the image. The build context is the root so the image can include the shared kernel:

   ```bash
   docker build -f order-service/Dockerfile -t order-service:local .
   ```

2. Check that the runtime image has only a JRE, runs as a non-root user and contains only the jar:

   ```bash
   docker run --rm --entrypoint sh order-service:local -c 'whoami; java -version 2>&1 | head -1; which javac || echo "no javac"; ls /app'
   ```

   Expected output: `app`, an OpenJDK 25 version line, `no javac` and `order-service.jar`.

## Docker Compose development environment

### Overview

A single `compose.yaml` in the repository root runs the whole system locally: every microservice, built from its own `Dockerfile`, together with its infrastructure. Each microservice owns its database, so a database failure only affects one service. Credentials are kept out of the repository.

### Where it is used

- [compose.yaml](../../compose.yaml): microservices, their databases, Keycloak, Kafka and Kafka Connect.
- [kafka/create-topics.sh](../../kafka/create-topics.sh) and [kafka/register-connectors.sh](../../kafka/register-connectors.sh): the scripts of the one-shot services.
- [.env.example](../../.env.example): variables needed by the environment, with placeholder values.
- [.gitignore](../../.gitignore): keeps the real `.env` file out of Git.

### How it is used

- Database per microservice: `order-service` connects to its own `order-service-db` service (PostgreSQL 18), with its own database and user named `order_service`, `inventory-service` to `inventory-service-db`, named `inventory_service`, and `catalog-service` to `catalog-service-db`, named `catalog_service`.
- Ports: every microservice listens on 8080 inside its container, and is published on the host at 8080+n in the order they were added: `order-service` on 8080, `inventory-service` on 8081, `catalog-service` on 8082.
- Startup order: every infrastructure service and every microservice declares a healthcheck (`pg_isready` for the database, the health endpoint of Actuator for the microservices, requested with bash because their images have no HTTP client), and services only start once what they need is healthy.
- One-shot services: configuration kept as code (the Kafka topics, the Kafka Connect connectors) is applied by `kafka-topics-init` and `kafka-connect-init`, which run an idempotent script on every `docker compose up` and exit. Services that need it wait with `service_completed_successfully`, so a wrong configuration stops the environment at its init service, with its error.
- Configuration through environment variables: the datasource URL uses the Compose service name as host.
- Pinned versions: images use an explicit version (`postgres:18`), the same one used by the tests.
- Credentials: `compose.yaml` only references required variables (`${ORDER_SERVICE_DB_PASSWORD:?...}`). The values live in an ignored `.env` file, and Compose refuses to start with a clear message if a variable is missing.

### How to verify

1. From the repository root, try to start the environment without credentials:

   ```bash
   docker compose --env-file /dev/null config
   ```

   Expected: an error saying `ORDER_SERVICE_DB_PASSWORD is not set, copy .env.example to .env`.

2. Create your `.env` file and start the environment:

   ```bash
   cp .env.example .env
   docker compose up -d --build
   ```

3. Check that the databases are healthy and the services are up:

   ```bash
   docker compose ps
   curl http://localhost:8080/actuator/health
   curl http://localhost:8081/actuator/health
   curl http://localhost:8082/actuator/health
   ```

   Expected: `order-service-db`, `order-service`, `inventory-service-db`, `inventory-service`, `catalog-service-db` and `catalog-service` show `(healthy)`, and the three health endpoints return `"status":"UP"`. `docker compose ps -a` also lists `kafka-topics-init` and, once it has registered the connectors, `kafka-connect-init` as `Exited (0)`.

4. Check that each service is connected to its own database:

   ```bash
   docker compose logs order-service inventory-service catalog-service | grep "Database:"
   ```

   Expected: `jdbc:postgresql://order-service-db:5432/order_service (PostgreSQL 18.x)` for `order-service`, `jdbc:postgresql://inventory-service-db:5432/inventory_service (PostgreSQL 18.x)` for `inventory-service`, and `jdbc:postgresql://catalog-service-db:5432/catalog_service (PostgreSQL 18.x)` for `catalog-service`.

5. Stop the environment:

   ```bash
   docker compose down
   ```

## Related ADRs

- [ADR-0008: Multi-stage Docker images](../adrs/infrastructure/docker/0008-multi-stage-docker-images.md)
- [ADR-0006: Java 25 for Java microservices](../adrs/platform/0006-java-25.md)
- [ADR-0007: Database per microservice](../adrs/architecture/0007-database-per-microservice.md)
- [ADR-0009: Root Compose development environment](../adrs/infrastructure/docker/0009-root-compose-development-environment.md)
- [ADR-0010: Pinned container image versions](../adrs/infrastructure/docker/0010-pinned-container-image-versions.md)
- [ADR-0011: Credentials in environment files](../adrs/infrastructure/docker/0011-credentials-in-environment-files.md)
- [ADR-0066: Database naming](../adrs/infrastructure/database/0066-database-naming.md)
