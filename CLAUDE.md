# Project overview

This repository is a technical portfolio made of several independent microservices. Each microservice may use a different technology stack to showcase different skills. Each microservice lives in its own top-level folder (for example, `order-service/`). The `shared-kernel/` module contains a thin layer of building blocks shared by the Java microservices (for example, the `Id` base class), consumed through a Gradle composite build.

All code, documentation, commit messages and comments are written in English.

# Running the project

- Whole system: from the repository root, `cp .env.example .env` (first time only) and `docker compose up -d --build`.
- Single microservice during development: `./gradlew bootTestRun` from the microservice folder. Its infrastructure is provided by Testcontainers. Do not use `bootRun`; it has no infrastructure configured.
- Tests, from the microservice folder (see ADR-0022):
  - `./gradlew test`: unit tests (`src/test`, `*Test`), no Docker needed.
  - `./gradlew contractTest`: contract tests with Pact of the messages exchanged with other services (`src/contractTest`, `*ContractTest`), no Docker needed. Only in the services that have them. A consumer generates its contracts and fails if those in `contracts/` are out of date: `./gradlew updateContracts` updates them, and so does the `pre-commit` hook, enabled with `git config core.hooksPath .githooks` (ADR-0119, ADR-0120).
  - `./gradlew integrationTest`: integration tests of the adapters (`src/integrationTest`, `*IntegrationTest`), requires Docker.
  - `./gradlew endToEndTest`: end-to-end tests of every use case through its API or the event that runs it (`src/endToEndTest`, `*EndToEndTest`), requires Docker. They are the safety net for refactoring: exhaustive, testing behaviour (not the contract) with the request and response DTOs and their mothers, and with expectations never changed by a refactoring (ADR-0051).
  - `./gradlew architectureTest`: ArchUnit tests (`src/architectureTest`, `*ArchTest`). Also enforces the test suffixes (ADR-0024).
  - `./gradlew check`: all of them.
  - Object mothers and custom assertions live in `src/testFixtures`. Generic ones for shared kernel building blocks live in `shared-kernel/src/testFixtures` (ADR-0023).
- Shared kernel tests: `./gradlew check` from `shared-kernel/` (unit, integration and architecture suites; the integration suite requires Docker). Its `src/architectureFixtures` holds the ArchUnit rules applied by every Java project (ADR-0019), `src/spring` the Spring Boot auto-configurations shared by the microservices, such as the clock (ADR-0057), `src/outboxEvents` the transactional outbox that a microservice requires to publish its events, with its migration (ADR-0080), `src/inbox` the inbox that it requires to process each message only once, with its migration (ADR-0112), `src/commands` what it requires to receive the commands of other services and reply to them, with its migration (ADR-0125, ADR-0126), and `src/resilience` what a microservice that uses Resilience4j requires to keep the access token and the trace of the caller in its threads (ADR-0124).

# README and showcase pages

`README.md` is the entry point for human readers (recruiters and evaluators). Its skills table is grouped in a few broad categories; each category links to one page in `docs/showcase/`, with a section and verification steps per technology or skill. When a change adds, modifies or removes a technology or skill, update the README table and its category page in the same change, and run the verification steps before documenting them. See [ADR-0004](docs/adrs/documentation/0004-readme-and-showcase-pages.md).

# Architecture Decision Records

Technical decisions are recorded as ADRs.

- Root ADRs in `docs/adrs/` apply to every microservice.
- Microservice ADRs in `<microservice>/docs/adrs/` extend the root ADRs for that microservice.
- If a microservice ADR contradicts a root ADR, the microservice ADR takes precedence for that point only. Everything else in the root ADR still applies.
- ADRs take precedence over existing code when deciding how to implement something: existing code is not a reference for conventions where it contradicts an ADR. Report to the user every discrepancy found between an ADR and existing code, naming the file and the ADR. See [ADR-0067](docs/adrs/documentation/0067-adrs-take-precedence-over-existing-code.md).
- ADRs are grouped in category folders (`architecture/`, `infrastructure/`, `testing/`, `documentation/`, ...), which may contain subcategory folders, nested as deep as needed to classify a specific technology or library (for example, `infrastructure/api/rest/`). Numbers are unique per ADR root, not per folder.
- See [ADR-0001](docs/adrs/documentation/0001-adr-format.md) for the ADR format, [ADR-0002](docs/adrs/documentation/0002-adr-scope-and-precedence.md) for scope and precedence, and [ADR-0003](docs/adrs/documentation/0003-adr-categories-and-folder-structure.md) for categories and numbering.
- Use the `create-doc` skill to record new decisions.

**Do not read all ADRs upfront.** When working on a task, use the index below to read only the ADRs relevant to it: the root ADRs plus those of the microservice you are working on, in the categories that match the task.

Judge whether an ADR is relevant by its path (category and subcategory folders) as well as by its title: the folder tells which kind of work the ADR governs, even when the title does not mention the task. For example, when writing or changing a test, every ADR in `testing/` is especially relevant; when changing a REST endpoint, every ADR in `infrastructure/api/rest/`.

Choose the ADRs for every part of the task, not only for its main goal. A task is made of smaller ones, and each of them has its own ADRs: for example, creating an endpoint also means writing its tests, its request and response DTOs and their mothers and assertions, so the ADRs in `testing/` apply as well as those in `infrastructure/api/rest/`. Before writing each part, read the ADRs that govern it.

Read every relevant ADR completely: Context, Decision, Consequences, Examples, Real world examples and Related ADRs. A rule can be anywhere in it, and the examples show how it is applied. Never act on its title, its index entry or a part of it.

## ADR index

### Root (all microservices)

#### documentation

- [0001 - ADR format and documentation standard](docs/adrs/documentation/0001-adr-format.md)
- [0002 - ADR scope and precedence](docs/adrs/documentation/0002-adr-scope-and-precedence.md)
- [0003 - ADR categories and folder structure](docs/adrs/documentation/0003-adr-categories-and-folder-structure.md)
- [0004 - README and showcase pages](docs/adrs/documentation/0004-readme-and-showcase-pages.md)
- [0067 - ADRs take precedence over existing code](docs/adrs/documentation/0067-adrs-take-precedence-over-existing-code.md)

#### platform

- [0005 - Use LTS runtime versions](docs/adrs/platform/0005-use-lts-runtime-versions.md)
- [0006 - Java 25 for Java microservices](docs/adrs/platform/0006-java-25.md)

#### architecture

- [0007 - Database per microservice](docs/adrs/architecture/0007-database-per-microservice.md)
- [0014 - Hexagonal architecture](docs/adrs/architecture/0014-hexagonal-architecture.md)
- [0015 - Package by domain, then by layer](docs/adrs/architecture/0015-package-by-domain-then-layer.md)
- [0016 - Value objects](docs/adrs/architecture/0016-value-objects.md)
- [0017 - Shared kernel](docs/adrs/architecture/0017-shared-kernel.md)
- [0018 - Identifiers](docs/adrs/architecture/0018-identifiers.md)
- [0025 - Text sizes](docs/adrs/architecture/0025-text-sizes.md)
- [0026 - Domain exceptions](docs/adrs/architecture/0026-domain-exceptions.md)
- [0027 - Public names in error messages](docs/adrs/architecture/0027-public-names-in-error-messages.md)
- [0028 - Immutable aggregates](docs/adrs/architecture/0028-immutable-aggregates.md)
- [0029 - Operation results](docs/adrs/architecture/0029-operation-results.md)
- [0030 - Domain events](docs/adrs/architecture/0030-domain-events.md)
- [0031 - Idempotent operations](docs/adrs/architecture/0031-idempotent-operations.md)
- [0032 - Time in the domain](docs/adrs/architecture/0032-time-in-the-domain.md)
- [0035 - Repositories](docs/adrs/architecture/0035-repositories.md)
- [0036 - Optimistic locking](docs/adrs/architecture/0036-optimistic-locking.md)
- [0039 - Search criteria](docs/adrs/architecture/0039-search-criteria.md)
- [0040 - Instant precision](docs/adrs/architecture/0040-instant-precision.md)
- [0054 - Missing values](docs/adrs/architecture/0054-missing-values.md)
- [0055 - Restoring persisted values](docs/adrs/architecture/0055-restoring-persisted-values.md)
- [0056 - Closed sets of values](docs/adrs/architecture/0056-closed-sets-of-values.md)
- [0057 - Shared Spring Boot configuration](docs/adrs/architecture/0057-shared-spring-boot-configuration.md)
- [0058 - Shared kernel library versions](docs/adrs/architecture/0058-shared-kernel-library-versions.md)
- [0059 - Generated aggregate copies](docs/adrs/architecture/0059-generated-aggregate-copies.md)
- [0060 - Integration events](docs/adrs/architecture/0060-integration-events.md)
- [0078 - Transactional outbox](docs/adrs/architecture/0078-transactional-outbox.md)
- [0109 - Partial updates](docs/adrs/architecture/0109-partial-updates.md)
- [0111 - Transactional inbox](docs/adrs/architecture/0111-transactional-inbox.md)

##### architecture/application

- [0042 - Application services](docs/adrs/architecture/application/0042-application-services.md)
- [0043 - Application service input and output](docs/adrs/architecture/application/0043-application-service-input-and-output.md)
- [0044 - Transactional application services](docs/adrs/architecture/application/0044-transactional-application-services.md)
- [0062 - Search field white lists](docs/adrs/architecture/application/0062-search-field-white-lists.md)
- [0065 - Domain enums as application input](docs/adrs/architecture/application/0065-domain-enums-as-application-input.md)
- [0101 - Use case logs](docs/adrs/architecture/application/0101-use-case-logs.md)
- [0125 - Command processing](docs/adrs/architecture/application/0125-command-processing.md)

#### infrastructure

- [0012 - Local development with Testcontainers](docs/adrs/infrastructure/0012-local-development-with-testcontainers.md)

##### infrastructure/docker

- [0008 - Multi-stage Docker images](docs/adrs/infrastructure/docker/0008-multi-stage-docker-images.md)
- [0009 - Root Compose development environment](docs/adrs/infrastructure/docker/0009-root-compose-development-environment.md)
- [0010 - Pinned container image versions](docs/adrs/infrastructure/docker/0010-pinned-container-image-versions.md)
- [0011 - Credentials in environment files](docs/adrs/infrastructure/docker/0011-credentials-in-environment-files.md)

##### infrastructure/api/rest

- [0046 - API error responses](docs/adrs/infrastructure/api/rest/0046-api-error-responses.md)
- [0047 - REST API conventions](docs/adrs/infrastructure/api/rest/0047-rest-api-conventions.md)
- [0048 - ETags and conditional requests](docs/adrs/infrastructure/api/rest/0048-etags-and-conditional-requests.md)
- [0049 - Response assemblers](docs/adrs/infrastructure/api/rest/0049-response-assemblers.md)
- [0050 - Request DTOs](docs/adrs/infrastructure/api/rest/0050-request-dtos.md)
- [0053 - JSON types](docs/adrs/infrastructure/api/rest/0053-json-types.md)
- [0064 - Error ids and logging](docs/adrs/infrastructure/api/rest/0064-error-ids-and-logging.md)
- [0068 - REST adapter packages](docs/adrs/infrastructure/api/rest/0068-rest-adapter-packages.md)
- [0069 - One controller per use case](docs/adrs/infrastructure/api/rest/0069-one-controller-per-use-case.md)
- [0070 - Domain names in request paths](docs/adrs/infrastructure/api/rest/0070-domain-names-in-request-paths.md)
- [0071 - Search query string syntax](docs/adrs/infrastructure/api/rest/0071-search-query-string-syntax.md)
- [0107 - Idempotency keys](docs/adrs/infrastructure/api/rest/0107-idempotency-keys.md)
- [0121 - Requests to other microservices](docs/adrs/infrastructure/api/rest/0121-requests-to-other-microservices.md)
- [0124 - Resilience patterns](docs/adrs/infrastructure/api/rest/0124-resilience-patterns.md)

##### infrastructure/security/oauth2

- [0072 - Authentication with access tokens](docs/adrs/infrastructure/security/oauth2/0072-authentication-with-access-tokens.md)
- [0073 - Access token contract](docs/adrs/infrastructure/security/oauth2/0073-access-token-contract.md)
- [0122 - Access token forwarding](docs/adrs/infrastructure/security/oauth2/0122-access-token-forwarding.md)

##### infrastructure/security/keycloak

- [0074 - Keycloak realm as code](docs/adrs/infrastructure/security/keycloak/0074-keycloak-realm-as-code.md)

##### infrastructure/database

- [0033 - Schema migrations with Flyway](docs/adrs/infrastructure/database/0033-schema-migrations-with-flyway.md)
- [0034 - Migration naming](docs/adrs/infrastructure/database/0034-migration-naming.md)
- [0037 - Persistence mappers](docs/adrs/infrastructure/database/0037-persistence-mappers.md)
- [0038 - Native queries](docs/adrs/infrastructure/database/0038-native-queries.md)
- [0041 - Spring Data repositories](docs/adrs/infrastructure/database/0041-spring-data-repositories.md)
- [0063 - Stable search order](docs/adrs/infrastructure/database/0063-stable-search-order.md)
- [0066 - Database naming](docs/adrs/infrastructure/database/0066-database-naming.md)
- [0077 - HQL criteria translators](docs/adrs/infrastructure/database/0077-hql-criteria-translators.md)
- [0079 - Shared kernel migrations](docs/adrs/infrastructure/database/0079-shared-kernel-migrations.md)
- [0080 - Outbox table](docs/adrs/infrastructure/database/0080-outbox-table.md)
- [0110 - Search indexes](docs/adrs/infrastructure/database/0110-search-indexes.md)
- [0112 - Inbox table](docs/adrs/infrastructure/database/0112-inbox-table.md)

##### infrastructure/messaging

- [0081 - Outbox event mappers](docs/adrs/infrastructure/messaging/0081-outbox-event-mappers.md)
- [0082 - Integration event types](docs/adrs/infrastructure/messaging/0082-integration-event-types.md)
- [0083 - Integration event payloads](docs/adrs/infrastructure/messaging/0083-integration-event-payloads.md)
- [0113 - Event processors](docs/adrs/infrastructure/messaging/0113-event-processors.md)
- [0114 - Consumed event payloads](docs/adrs/infrastructure/messaging/0114-consumed-event-payloads.md)
- [0126 - Command bindings](docs/adrs/infrastructure/messaging/0126-command-bindings.md)

##### infrastructure/messaging/kafka

- [0085 - Kafka cluster for development](docs/adrs/infrastructure/messaging/kafka/0085-kafka-cluster-for-development.md)
- [0086 - Topic naming](docs/adrs/infrastructure/messaging/kafka/0086-topic-naming.md)
- [0087 - Topic declarations](docs/adrs/infrastructure/messaging/kafka/0087-topic-declarations.md)
- [0088 - Kafka Connect cluster](docs/adrs/infrastructure/messaging/kafka/0088-kafka-connect-cluster.md)
- [0089 - Connector declarations](docs/adrs/infrastructure/messaging/kafka/0089-connector-declarations.md)
- [0090 - Credentials in connector configurations](docs/adrs/infrastructure/messaging/kafka/0090-credentials-in-connector-configurations.md)
- [0115 - Consumer configuration](docs/adrs/infrastructure/messaging/kafka/0115-consumer-configuration.md)
- [0116 - Failed events](docs/adrs/infrastructure/messaging/kafka/0116-failed-events.md)
- [0117 - Dead letter queues](docs/adrs/infrastructure/messaging/kafka/0117-dead-letter-queues.md)

##### infrastructure/messaging/debezium

- [0091 - Outbox capture](docs/adrs/infrastructure/messaging/debezium/0091-outbox-capture.md)
- [0092 - Outbox message format](docs/adrs/infrastructure/messaging/debezium/0092-outbox-message-format.md)
- [0093 - Debezium database user](docs/adrs/infrastructure/messaging/debezium/0093-debezium-database-user.md)

##### infrastructure/ci/github-actions

- [0094 - Pipeline triggers](docs/adrs/infrastructure/ci/github-actions/0094-pipeline-triggers.md)
- [0095 - One job per test suite](docs/adrs/infrastructure/ci/github-actions/0095-one-job-per-test-suite.md)
- [0096 - Job toolchain setup](docs/adrs/infrastructure/ci/github-actions/0096-job-toolchain-setup.md)
- [0104 - Test report artifacts](docs/adrs/infrastructure/ci/github-actions/0104-test-report-artifacts.md)
- [0105 - Test result summaries](docs/adrs/infrastructure/ci/github-actions/0105-test-result-summaries.md)
- [0106 - Reusable test workflow](docs/adrs/infrastructure/ci/github-actions/0106-reusable-test-workflow.md)

##### infrastructure/observability/opentelemetry

- [0097 - OpenTelemetry Collector for development](docs/adrs/infrastructure/observability/opentelemetry/0097-opentelemetry-collector-for-development.md)
- [0098 - Telemetry export](docs/adrs/infrastructure/observability/opentelemetry/0098-telemetry-export.md)
- [0099 - Use case observations](docs/adrs/infrastructure/observability/opentelemetry/0099-use-case-observations.md)
- [0100 - Business metrics of the use cases](docs/adrs/infrastructure/observability/opentelemetry/0100-business-metrics-of-the-use-cases.md)
- [0102 - OpenTelemetry Logback appender](docs/adrs/infrastructure/observability/opentelemetry/0102-opentelemetry-logback-appender.md)

#### testing

- [0013 - Shared containers for integration tests](docs/adrs/testing/0013-shared-containers-for-integration-tests.md)
- [0019 - Architecture tests](docs/adrs/testing/0019-architecture-tests.md)
- [0020 - Object mothers](docs/adrs/testing/0020-object-mothers.md)
- [0021 - Custom assertions](docs/adrs/testing/0021-custom-assertions.md)
- [0022 - Separate test suites](docs/adrs/testing/0022-separate-test-suites.md)
- [0023 - Shared test fixtures](docs/adrs/testing/0023-shared-test-fixtures.md)
- [0024 - Test naming and structure](docs/adrs/testing/0024-test-naming-and-structure.md)
- [0045 - Application service tests](docs/adrs/testing/0045-application-service-tests.md)
- [0051 - End-to-end tests](docs/adrs/testing/0051-end-to-end-tests.md)
- [0052 - Test data isolation](docs/adrs/testing/0052-test-data-isolation.md)
- [0061 - Adapter tests against real infrastructure](docs/adrs/testing/0061-adapter-tests-against-real-infrastructure.md)
- [0075 - Access tokens in end-to-end tests](docs/adrs/testing/0075-access-tokens-in-end-to-end-tests.md)
- [0076 - Authentication tested for every endpoint](docs/adrs/testing/0076-authentication-tested-for-every-endpoint.md)
- [0084 - Published event tests](docs/adrs/testing/0084-published-event-tests.md)
- [0103 - Test doubles](docs/adrs/testing/0103-test-doubles.md)
- [0108 - Observability tests](docs/adrs/testing/0108-observability-tests.md)
- [0118 - Consumed event tests](docs/adrs/testing/0118-consumed-event-tests.md)
- [0119 - Contract tests](docs/adrs/testing/0119-contract-tests.md)
- [0120 - Versioned contracts](docs/adrs/testing/0120-versioned-contracts.md)
- [0123 - Tests of the requests to other microservices](docs/adrs/testing/0123-tests-of-the-requests-to-other-microservices.md)

### order-service

- None yet.

### inventory-service

#### architecture

- [0001 - Stock identified by its product](inventory-service/docs/adrs/architecture/0001-stock-identified-by-its-product.md)
- [0002 - Stock registration](inventory-service/docs/adrs/architecture/0002-stock-registration.md)
- [0003 - Stock units changed by adjustments](inventory-service/docs/adrs/architecture/0003-stock-units-changed-by-adjustments.md)
- [0004 - Adjustment ids chosen by the caller](inventory-service/docs/adrs/architecture/0004-adjustment-ids-chosen-by-the-caller.md)
- [0005 - Adjustments stored with the units of their stocks](inventory-service/docs/adrs/architecture/0005-adjustments-stored-with-the-units-of-their-stocks.md)
- [0006 - Pessimistic locking of stock adjustments](inventory-service/docs/adrs/architecture/0006-pessimistic-locking-of-stock-adjustments.md)

### catalog-service

#### architecture

- [0001 - Separate product search for buyers](catalog-service/docs/adrs/architecture/0001-separate-product-search-for-buyers.md)
