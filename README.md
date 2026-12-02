# Portfolio

A collection of microservices built to showcase my backend engineering skills. Each microservice may use a different technology stack, and every technical decision is recorded as an Architecture Decision Record (ADR).

**Author:** Victor Romero - [LinkedIn](https://www.linkedin.com/in/vicrommen)

## Technologies and skills

Each entry links to a page explaining how it is used in this repository and how to verify it yourself.

| Technology / skill | Area | Used in | Details |
|---|---|---|---|
| Hexagonal architecture, enforced with ArchUnit | Software architecture | order-service, shared-kernel | [Read more](docs/showcase/hexagonal-architecture.md) |
| Java 25 and virtual threads | Language, concurrency | order-service | [Read more](docs/showcase/java-virtual-threads.md) |
| Spring Boot 4 | Framework | order-service | [Read more](docs/showcase/spring-boot.md) |
| Gradle version catalog | Build tooling | order-service | [Read more](docs/showcase/gradle-version-catalog.md) |
| Separate unit, integration and architecture test suites, with object mothers and custom assertions | Testing | order-service | [Read more](docs/showcase/testing.md) |
| Testcontainers | Integration testing, local development | order-service | [Read more](docs/showcase/testcontainers.md) |
| Docker multi-stage images | Containerization | order-service | [Read more](docs/showcase/docker.md) |
| Docker Compose | Development environment, database per service | Whole repository | [Read more](docs/showcase/docker-compose.md) |
| Architecture Decision Records | Documentation, engineering practices | Whole repository | [Read more](docs/showcase/architecture-decision-records.md) |

## Modules

| Module | Description |
|---|---|
| [order-service](order-service) | Order management service. Currently provides the project base: Spring Boot 4, Java 25 with virtual threads, Testcontainers and a multi-stage Docker image. |
| [shared-kernel](shared-kernel) | Thin layer of building blocks shared by the Java microservices, such as the base class that normalizes identifiers across the platform. |

## Prerequisites

- JDK 25
- Docker (used by Testcontainers and by Docker Compose during local runs)

## Running locally

Run the whole system with Docker Compose from the repository root:

```bash
cp .env.example .env   # set your own credentials in .env
docker compose up -d --build
curl http://localhost:8080/actuator/health
```

Run a single microservice for development, with its infrastructure provided by Testcontainers:

```bash
cd order-service
./gradlew bootTestRun
```
