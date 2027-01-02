# Portfolio

A collection of microservices built to showcase my backend engineering skills. Each microservice may use a different technology stack, and every technical decision is recorded as an Architecture Decision Record (ADR).

**Author:** Victor Romero - [LinkedIn](https://www.linkedin.com/in/vicrommen)

## Technologies and skills

Each entry links to a page explaining how it is used in this repository and how to verify it yourself.

| Category | Skills | Used in | Details |
|---|---|---|---|
| Software architecture | Hexagonal architecture, enforced with ArchUnit, application services per use case | order-service, inventory-service, catalog-service, shared-kernel | [Read more](docs/showcase/software-architecture.md) |
| Domain-Driven Design | Immutable aggregates, domain events, value objects, shared kernel, domain exceptions with error codes | order-service, inventory-service, catalog-service, shared-kernel | [Read more](docs/showcase/domain-driven-design.md) |
| Java and Spring | Java 25 and virtual threads, Spring Boot 4, shared auto-configuration | order-service, inventory-service, catalog-service | [Read more](docs/showcase/java-and-spring.md) |
| REST API | Versioned endpoints, one controller and one package per use case; standard error responses (RFC 9457) with error codes, error ids and the JSON path of the rejected value, translated from the names of the domain; resource versions as ETags with conditional requests (`If-Match`, `If-None-Match`); partial updates; operations that can be retried safely with an `Idempotency-Key`; searches with filters, sorts and pages in the query string (`status[in]=CONFIRMED&sort=createdAt,desc`); one JSON type per value, with decimals as strings and no silent conversions | shared-kernel, order-service, inventory-service, catalog-service | [Read more](docs/showcase/rest-api.md) |
| Security | OAuth 2.0 resource servers validating JWT access tokens (RFC 9068) issued by Keycloak: protected by default, only `at+jwt` signed with `RS256` for the audience of the service; the user taken from the token; `401` in the standard error format without telling why a token was rejected; Keycloak realm as code, with authorization code with PKCE, device flow and client credentials | shared-kernel, order-service, inventory-service, catalog-service, whole repository | [Read more](docs/showcase/security.md) |
| Persistence | PostgreSQL with Spring Data JPA, Flyway migrations (some shipped by the shared kernel), optimistic locking, pessimistic locking of contended rows, search criteria with a white list, trigram indexes for searching inside texts | order-service, inventory-service, catalog-service, shared-kernel | [Read more](docs/showcase/persistence.md) |
| Distributed systems | Transactional outbox against the dual write problem: every change and its event committed together; integration events with versioned types and their own schema, decoupled from the domain; Apache Kafka cluster in KRaft mode with replicated topics declared as code; change data capture with Debezium on Kafka Connect, publishing the outbox with its event router; events of other services consumed once with a transactional inbox, with retries for temporary failures and a dead letter queue per consumer; asynchronous commands, whose changes and reply are stored together, answered as succeeded or rejected in the topic of their issuer; requests between microservices behind a port of the application, with the access token of the user and its trace, made before the transaction is opened, with a time limit, a retry, a circuit breaker and a fallback chosen by each operation (Resilience4j) | order-service, inventory-service, catalog-service, shared-kernel, whole repository | [Read more](docs/showcase/distributed-systems.md) |
| Observability | OpenTelemetry with a Collector receiving traces, metrics and logs through OTLP; distributed traces continued from the W3C `traceparent` of the client, through every use case into the events published to Kafka and through the services that consume them; a timer of every use case and a counter of the events published, with no code in the use cases; business metrics decided by each use case behind a port of the application; use case logs without personal data, exported with their trace | order-service, inventory-service, catalog-service, shared-kernel, whole repository | [Read more](docs/showcase/observability.md) |
| Testing | Separate unit, contract, integration, end-to-end and architecture test suites, consumer-driven contracts of the events between microservices with Pact, versioned and checked in every build, exhaustive end-to-end tests of every use case as a refactoring safety net, whether its input is a request or an event, including the events it publishes or must not publish, other microservices mocked with WireMock, with their failures, self-signed access tokens and the authentication of every endpoint tested automatically, object mothers and custom assertions, Testcontainers | order-service, inventory-service, catalog-service, shared-kernel | [Read more](docs/showcase/testing.md) |
| Build and containers | Gradle version catalog, Docker multi-stage images, Docker Compose | order-service, inventory-service, catalog-service, whole repository | [Read more](docs/showcase/build-and-containers.md) |
| Engineering practices | Architecture Decision Records, continuous integration with GitHub Actions running every test suite on each pull request | Whole repository | [Read more](docs/showcase/engineering-practices.md) |

## Modules

| Module | Description |
|---|---|
| [order-service](order-service) | Order management service: Spring Boot 4, Java 25 with virtual threads, Testcontainers and a multi-stage Docker image. Its domain model contains the order aggregate, with its lifecycle, its domain events and its value objects (lines, prices, shipping address), and its application layer the use cases of placing an order, getting it, searching orders, changing their shipping address and requesting their cancellation. An order is placed with the names and prices that catalog-service has, asked for through its REST API. Placing, getting, searching, changing the shipping address and requesting the cancellation are exposed through a versioned REST API, with ETags, authenticated with access tokens issued by Keycloak. Orders are stored in PostgreSQL, with Flyway migrations, optimistic locking and searches by customer, status and creation date, and every change stores its event in a transactional outbox, in the same transaction, which Debezium publishes to Kafka. Its traces, metrics and logs are exported to an OpenTelemetry Collector. |
| [inventory-service](inventory-service) | Inventory service, which manages the stock of the products, on the same stack as order-service: Spring Boot 4, Java 25 with virtual threads, its own PostgreSQL database, authentication with access tokens issued by Keycloak, telemetry exported to the OpenTelemetry Collector, and its unit, integration, end-to-end and architecture test suites. Its domain model contains the stock aggregate and the adjustment aggregate, the only one that changes the units of the stocks, of several products at once, all of them or none, and its application layer the use cases of registering the stock of a product, renaming it, getting it, searching stocks, adjusting them and reserving their units. Units are reserved by a command read from Kafka, which is answered with its result. Getting, searching and adjusting them are exposed through a versioned REST API. Stocks are registered, and renamed, by the events of the products of catalog-service, read from Kafka: an inbox discards the repeated ones, and those that cannot be processed go to a dead letter queue. Stocks are searched by product, name, quantity and dates, an adjustment can be retried with the same `Idempotency-Key` without being applied twice, and simultaneous adjustments of a product wait for each other, so units are never oversold. Every change stores its event in the transactional outbox, which Debezium publishes to Kafka, in one topic per aggregate. |
| [catalog-service](catalog-service) | Catalog service, on the same stack as order-service: Spring Boot 4, Java 25 with virtual threads, its own PostgreSQL database with Flyway migrations, authentication with access tokens issued by Keycloak, telemetry exported to the OpenTelemetry Collector, and the transactional outbox with its Kafka topic and its Debezium connector. Its domain model contains the product aggregate, with its name, description, price and status, which can be updated, discontinued and made available again. Products can be stored in PostgreSQL, with optimistic locking and searches, and its application layer contains the use cases of creating a product, updating it, discontinuing it, making it available again, getting it, searching products, by name, description, price, status and date, and searching only the available ones, for buyers. Every change of a product stores its event in the outbox, in the same transaction. Creating, getting, searching, updating, discontinuing and enabling products are exposed through a versioned REST API, with ETags. |
| [shared-kernel](shared-kernel) | Thin layer of building blocks shared by the Java microservices: base classes for aggregates, value objects, identifiers and money, operation results and domain events, shared validations, domain exceptions, search criteria and their translation to HQL, the Spring Boot auto-configuration shared by every microservice (such as the clock, the standard error responses of the REST APIs, their ETags, their JSON types and their authentication with access tokens), the transactional outbox with its table and the trace context of its events, the transactional inbox that processes each message once, the handling of the Kafka messages that fail, the observability of every microservice (the observation of its use cases, the port and adapter of its business metrics and the export of its logs to OpenTelemetry), and the test and architecture fixtures reused by every microservice. |

## Prerequisites

- JDK 25
- Docker (used by Testcontainers and by Docker Compose during local runs)

## Git hooks

Enable the hooks of the repository once per clone. Before each commit that changes contract tests, they update the contracts between the microservices, in [contracts](contracts), and add them to the commit:

```bash
git config core.hooksPath .githooks
```

## Running locally

Run the whole system with Docker Compose from the repository root:

```bash
cp .env.example .env   # set your own credentials in .env
docker compose up -d --build
curl http://localhost:8080/actuator/health   # order-service
curl http://localhost:8081/actuator/health   # inventory-service
curl http://localhost:8082/actuator/health   # catalog-service
```

Keycloak, which issues the access tokens of the APIs, answers at `http://localhost:8180`, the REST API of Kafka Connect, which publishes the events to Kafka, at `http://localhost:8083`, and the OpenTelemetry Collector receives the telemetry of the microservices, read with `docker compose logs otel-collector`. To call an API, get a token as shown in [Security](docs/showcase/security.md#how-to-verify).

Run a single microservice for development, with its infrastructure provided by Testcontainers:

```bash
cd order-service
./gradlew bootTestRun
```

It also starts Keycloak with the same realm, and logs its URL and the password of its users. The other microservices are not started: `order-service` uses a mocked catalog, and logs the ids of its products.
