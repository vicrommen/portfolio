# Testing

How the code is tested: separate test suites, reusable test helpers and real infrastructure in containers.

## Test suites, object mothers and custom assertions

### Overview

Each kind of test has its own Gradle test suite, with its own source folder, dependencies and task: unit tests need nothing, contract tests use Pact, integration tests use Spring and Testcontainers, and architecture tests use ArchUnit. Tests are written as readable scenarios using two reusable kinds of helper per tested object: an object mother, which creates instances for each scenario, and an assertions class, which checks expectations in domain terms. Both are shared by unit, integration and end-to-end tests, so test data and checks are defined once.

### Where it is used

- [order-service/build.gradle](../../order-service/build.gradle): test suite declarations.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java): unit tests of the `OrderId` value object.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java](../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java): object mother.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java](../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java): custom assertions.
- [order-service/src/architectureTest/java/com/vromero/portfolio/order_service/TestNamingArchTest.java](../../order-service/src/architectureTest/java/com/vromero/portfolio/order_service/TestNamingArchTest.java): enforces the test class suffix of each suite.
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/](../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils): generic mothers and assertions for identifiers, shared by every microservice.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/id/IdTest.java](../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/id/IdTest.java): unit tests of the `Id` base class.

### How it is used

- Test suites:

  | Suite        | Source folder          | Task               | Class suffix      |
  |--------------|------------------------|--------------------|-------------------|
  | Unit         | `src/test`             | `test`             | `Test`            |
  | Contract     | `src/contractTest`     | `contractTest`     | `ContractTest`    |
  | Integration  | `src/integrationTest`  | `integrationTest`  | `IntegrationTest` |
  | End-to-end   | `src/endToEndTest`     | `endToEndTest`     | `EndToEndTest`    |
  | Architecture | `src/architectureTest` | `architectureTest` | `ArchTest`        |

  `./gradlew check` runs all of them, unit tests first. Only the services that exchange events with others have contract tests. Testcontainers is only on the integration and end-to-end classpaths and ArchUnit only on the architecture classpath.
- Naming and structure: test methods are named after the expected behaviour (`rejectsMalformedString`), and test bodies are split into `// Given`, `// When` and `// Then` blocks whose comments describe each step in plain language. The suffixes above are enforced by `TestNamingArchTest`, so a test in the wrong suite fails the build.
- Object mothers (`<Object>Mother`): static methods named after scenarios, such as `random()`, `withValue(...)` or `nonVersion4Value()`. Tests state which kind of object they use, not how it is built.
- Custom assertions (`<Object>Assertions`): static methods named after expectations, such as `assertEquals`, `assertCreatedFrom` or `assertRejected`, built on AssertJ. Each one checks everything that defines the expectation; for example, `assertEquals` checks both `equals` and `hashCode`.
- Shared location: mothers and assertions live under `utils/mothers/` and `utils/assertions/` in the `src/testFixtures` folder (Gradle `java-test-fixtures`), organized by domain, so the unit, integration and future end-to-end suites can all reuse them.
- Shared test fixtures: the shared kernel publishes generic fixtures for its building blocks (`IdMother`, `IdAssertions`), which define the invalid inputs and expected error messages once. Microservice fixtures such as `OrderIdAssertions` are thin typed wrappers around them.
- The shared kernel has its own unit, integration and architecture suites. Its integration suite tests its adapters, such as the outbox publisher, against PostgreSQL, with a test application of its own that starts without a web server.
- Unit tests have their own suite (`src/test`, `./gradlew test`) with no Spring context and no Testcontainers on the classpath, so they run in milliseconds and do not need Docker.

### How to verify

1. Run the unit tests:

   ```bash
   cd order-service
   ./gradlew test
   ```

   Expected: `BUILD SUCCESSFUL`, even with Docker stopped. The report in `build/reports/tests/test/index.html` lists the scenarios of each value object; for example, for `OrderIdTest`: generation, creation from UUID, equality, and rejection of null and non-version-4 values.

2. Run the shared kernel tests, which use the same generic fixtures:

   ```bash
   cd ../shared-kernel
   ./gradlew test
   cd ../order-service
   ```

   Expected: `BUILD SUCCESSFUL`, with tests for generation, creation, equality (including that two identifier types with the same value are not equal) and rejections.

3. Check that each suite only has its own dependencies:

   ```bash
   ./gradlew -q dependencies --configuration testRuntimeClasspath | grep -c org.testcontainers
   ./gradlew -q dependencies --configuration integrationTestRuntimeClasspath | grep -c org.testcontainers
   ```

   Expected: `0` for the unit suite and a non-zero count for the integration suite.

4. Run every suite, with Docker running:

   ```bash
   ./gradlew check
   ```

   Expected: the `test` task runs first, then `integrationTest`, `endToEndTest` and `architectureTest`, and the build succeeds. Each suite has its own report in `build/reports/tests/<suite>/index.html`.

5. Put a test in the wrong suite and watch the build fail:

   ```bash
   cat > src/test/java/com/vromero/portfolio/order_service/MisplacedIntegrationTest.java <<'EOF'
   package com.vromero.portfolio.order_service;
   import org.junit.jupiter.api.Test;
   class MisplacedIntegrationTest {
       @Test
       void runs() {
       }
   }
   EOF

   ./gradlew architectureTest
   rm src/test/java/com/vromero/portfolio/order_service/MisplacedIntegrationTest.java
   ```

   Expected: `TestNamingArchTest > unitTestsEndWithTest FAILED`, naming `MisplacedIntegrationTest`.

6. Read `OrderIdTest`: each test is a short scenario, described by its `// Given`, `// When` and `// Then` comments, that uses `OrderIdMother` for its data and `OrderIdAssertions` for its checks.

## End-to-end tests

### Overview

Every use case has an exhaustive end-to-end test that calls the running service as its callers do, through its HTTP API or with the events it processes, with a real PostgreSQL in a container. Unit tests depend on the internal structure of the code, so a refactoring changes them too and they cannot prove that clients see no difference. End-to-end tests only know the inputs of the service and their results, so they are the safety net that makes refactoring safe: if their expectations pass unchanged, the service behaves as before.

### Where it is used

- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): every observable behaviour of placing an order.
- [inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/adjustment/AdjustStocksEndToEndTest.java](../../inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/adjustment/AdjustStocksEndToEndTest.java): simultaneous requests, which wait in the database until all of them have arrived, so the test does not depend on luck.
- [inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/stock/RenameStockOnProductNameUpdatedEndToEndTest.java](../../inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/stock/RenameStockOnProductNameUpdatedEndToEndTest.java): a use case whose input is an event of another service.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/catalog/CatalogServer.java](../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/catalog/CatalogServer.java): what `catalog-service` answers, with WireMock.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/api/rest/place/PlaceOrderRequestMother.java](../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/api/rest/place/PlaceOrderRequestMother.java): valid requests, and copies with one value changed.
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/assertions/api/rest/ProblemDetailAssertions.java](../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/assertions/api/rest/ProblemDetailAssertions.java): checks a complete RFC 9457 error response.

### How it is used

- Exhaustive: the success case (status, `Location`, `ETag`, the complete body and the stored order), every part of the request rejected at least once by the domain, and the idempotency of the operation.
- They test behaviour, not the contract, which is left to contract testing: requests are built with the request DTOs and their object mothers, each rejected request changes one value of a valid one (`withLine(valid, 0, line -> withQuantity(line, 0))`), the response is checked against the stored order with its custom assertions, and codes, fields and details are literals. They send no raw JSON: how Jackson reads a value of the wrong type is not tested per endpoint.
- Other microservices are mocked over HTTP with WireMock, so the real client of the service is used. A test sets what `catalog-service` answers (products, a `503`, a connection cut halfway) and checks the only request it received: the ids, the access token and the trace.
- Every error response is checked completely: status, media type, `title`, `detail`, `instance`, `code`, `field` and `errorId`.
- The events a use case publishes are part of the state it leaves: the success case checks the complete row added to the outbox (type, aggregate, moment and payload), and a request that leaves the order unchanged checks that no event was added. Tests read the outbox with `OutboxEventReader`, a bean that only the tests have, since the application never reads it.
- An event is an input like a request: the test sends the message, with the headers and members that its producer publishes, to an embedded Kafka broker (`@EmbeddedKafka`), and waits until the service commits it, never a fixed time. Then it checks the state, the event published, or the message in the dead letter queue with its reason.
- Rejections are parameterized tests, one named case per scenario, so the report reads as the list of rules of the endpoint.
- The data a test needs before its request may be stored directly with the repositories and the domain mothers, since the API does not reach every state (a confirmed order, a given customer or creation moment). The request under test always goes through the API.
- A refactoring never changes what an end-to-end test expects: if an expectation must change, the behaviour changed.

### How to verify

1. Make sure Docker is running, and run the end-to-end tests:

   ```bash
   cd order-service
   ./gradlew endToEndTest
   ```

   Expected: `BUILD SUCCESSFUL`. The report in `build/reports/tests/endToEndTest/index.html` lists the scenarios of `PlaceOrderEndToEndTest` by name, such as `zero units`, `a postal code of another country` or `an unsupported country`.

2. Make a mistake that only the orchestration of the use case can make: swap the city and the region when the application service builds the address.

   ```bash
   sed -i 's/Address.of(line1, line2, city, region, postalCode, country)/Address.of(line1, line2, region, city, postalCode, country)/' src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java
   ./gradlew test endToEndTest --tests '*PlaceOrderEndToEndTest*' --continue
   sed -i 's/Address.of(line1, line2, region, city, postalCode, country)/Address.of(line1, line2, city, region, postalCode, country)/' src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java
   ```

   Expected: the unit tests pass, because the orchestration has no unit tests (ADR-0045), but `PlaceOrderEndToEndTest` fails the scenarios `no city`, `a blank city` and `a blank region`: each value is now rejected under the name of the other.

3. Forget to publish the event of a use case:

   ```bash
   sed -i 's/result.event().ifPresent(eventPublisher::publish);/\/\/ &/' src/main/java/com/vromero/portfolio/order_service/order/application/changeshippingaddress/ChangeShippingAddress.java
   ./gradlew endToEndTest --tests '*ChangeShippingAddressEndToEndTest'
   git checkout -- src/main/java/com/vromero/portfolio/order_service/order/application/changeshippingaddress/ChangeShippingAddress.java
   ```

   Expected: `changesTheAddressAndAnswersTheOrderWithItsNewETag FAILED`: the address was changed and answered as before, but no event was added to the outbox.

4. Run the end-to-end tests of the use cases that process events:

   ```bash
   cd ../inventory-service
   ./gradlew endToEndTest --tests '*StockOnProduct*EndToEndTest'
   ```

   Expected: `BUILD SUCCESSFUL`. The report lists `discardsAnEventAlreadyProcessedWithoutUndoingALaterChange` and `rejectsAProductWithoutAStock`, and scenarios such as `a blank name`, `no event id` or `an unreadable payload`. What happens when a use case forgets the inbox is verified in [Distributed systems](distributed-systems.md#consuming-events-with-an-inbox).

## Contract tests with Pact

### Overview

inventory-service reads the events that catalog-service publishes, and each service tests its own side alone. If catalog-service renamed a member of an event, its own tests would change with it and those of inventory-service would keep using the old message: everything would pass, and the consumer would break in production.

Contract tests close that gap without running both services together. The consumer writes what it needs from a message as a contract, with Pact, and the producer verifies that what it publishes complies with it.

### Where it is used

- [inventory-service/src/contractTest/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productcreated/v1/ProductCreatedPayloadContractTest.java](../../inventory-service/src/contractTest/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productcreated/v1/ProductCreatedPayloadContractTest.java): the consumer, which generates the contract.
- [contracts/inventory-service-catalog-service.json](../../contracts/inventory-service-catalog-service.json): the contract.
- [catalog-service/src/contractTest/java/com/vromero/portfolio/catalog_service/product/infrastructure/persistence/postgresql/ProductEventsContractTest.java](../../catalog-service/src/contractTest/java/com/vromero/portfolio/catalog_service/product/infrastructure/persistence/postgresql/ProductEventsContractTest.java): the producer, which verifies it.
- [order-service/src/contractTest/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponseContractTest.java](../../order-service/src/contractTest/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponseContractTest.java): the consumer of an answer of a REST API.
- [inventory-service/build.gradle](../../inventory-service/build.gradle): the tasks that update and check the contracts.
- [.githooks/pre-commit](../../.githooks/pre-commit): the hook that updates them in each commit.

### How it is used

- The contract covers the `product.created.v1` and `product.updated.v1` events. It only has the headers and members that inventory-service reads, so catalog-service can change the others, such as the price, freely.
- Another contract covers the page of available products that order-service reads from the API of catalog-service, with only the id, the name and the price.
- A command has a contract too, written by the microservice that receives it: [contracts/inventory-service-orchestration-service.json](../../contracts/inventory-service-orchestration-service.json) has what `inventory-service` reads from `reserve-stock.v1`, `confirm-stock-reservation.v1` and `cancel-stock-reservation.v1`, and [contracts/order-service-orchestration-service.json](../../contracts/order-service-orchestration-service.json) what `order-service` reads from `confirm-order.v1`, `reject-order.v1` and `cancel-order.v1`. Their issuer, `orchestration-service`, does not exist yet, so nobody verifies them.
- Values are checked by their type or format, except the type of the event, which is exact.
- The producer builds the message with a real event of the domain and its real outbox mapper, never by hand.
- Contracts are committed, so the producer has them whatever the order of the builds, and a changed contract is seen in the pull request. `contractTest` fails in the consumer if the committed contract is not the one its tests generate.
- A Git hook updates the contracts and adds them to the commit that changes them.

### How to verify

Docker is not needed.

1. From the root of the repository, generate the contract in the consumer and check that the committed one is up to date:

   ```bash
   cd inventory-service
   ./gradlew contractTest
   ```

   Expected: `BUILD SUCCESSFUL`.

2. Verify it in the producer:

   ```bash
   cd ../catalog-service
   ./gradlew contractTest
   ```

   Expected: `BUILD SUCCESSFUL`. The report in `build/reports/tests/contractTest/index.html` lists `inventory-service - a product.created.v1 event` and `inventory-service - a product.updated.v1 event`.

3. Rename a member that the consumer reads:

   ```bash
   MAPPER=src/main/java/com/vromero/portfolio/catalog_service/product/infrastructure/persistence/postgresql/ProductCreatedOutboxEventMapper.java
   sed -i 's/put("name"/put("title"/' $MAPPER
   ./gradlew contractTest
   sed -i 's/put("title"/put("name"/' $MAPPER
   ```

   Expected: `ProductEventsContractTest` fails for `inventory-service - a product.created.v1 event`, with `Actual map is missing the following keys: name`.

4. Change what the consumer expects, without updating the contract:

   ```bash
   cd ../inventory-service
   TEST=src/contractTest/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productcreated/v1/ProductCreatedPayloadContractTest.java
   sed -i 's/Running shoes/Backpack/' $TEST
   ./gradlew contractTest
   sed -i 's/Backpack/Running shoes/' $TEST
   ```

   Expected: the test passes, but `checkContracts` fails with `The contracts are out of date: run ./gradlew updateContracts and commit them`.

## Testcontainers

### Overview

Integration and end-to-end tests run against real infrastructure (currently PostgreSQL) started in Docker containers by Testcontainers, instead of in-memory substitutes or mocks. This catches problems that only appear with the real infrastructure, and the tests need no infrastructure installed beyond Docker.

Containers are shared singletons: they start once per test run and are reused by every test class, even when tests use different Spring configurations. This keeps the suite fast as it grows.

### Where it is used

- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/AbstractIntegrationTest.java): base class for integration and end-to-end tests, with the shared containers.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/containers/ContainerImages.java](../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/containers/ContainerImages.java): container image versions, defined once.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/OrderServiceApplicationIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/OrderServiceApplicationIntegrationTest.java): test that loads the full application against the containers.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestOrderServiceApplication.java) and [TestcontainersConfiguration.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/TestcontainersConfiguration.java): run the application locally with its containers.

### How it is used

- Shared singleton containers: `AbstractIntegrationTest` declares the containers as `static final` fields and starts them once in a static initializer. They are not Spring beans and do not use the JUnit `@Container` extension, so they are not restarted per test class or duplicated per Spring context. Testcontainers removes them when the test JVM exits.
- `@ServiceConnection` on the container fields makes Spring Boot configure the datasource connection from the running containers. No URLs, ports or credentials are written in test properties.
- The base class starts the application on a random port (`@SpringBootTest(webEnvironment = RANDOM_PORT)`), so subclasses test it through its real HTTP interface.
- Image versions live in `ContainerImages` and are used both by the tests and by `bootTestRun`. The PostgreSQL image is pinned (`postgres:18`), the same version used by the Docker Compose environment.
- `./gradlew bootTestRun` runs the application locally with its containers. This is the day-to-day development workflow: one command starts the service with its infrastructure, with no database or identity provider to install and no credentials to configure. Keycloak is started before the application, because its URLs decide which auto-configurations of Spring Boot apply, and its URL is logged, since its port changes on every start.

### How to verify

1. Make sure Docker is running.
2. Run the integration tests and check that each container is created only once:

   ```bash
   cd order-service
   ./gradlew integrationTest --info | grep "Creating container for image"
   ```

   Expected: one line per image (`postgres:18`, `quay.io/keycloak/keycloak:26.8` and the `testcontainers/ryuk` cleanup container), regardless of how many test classes run. Keycloak is started only by the test of its tokens, a slice of the application with its own container.

3. Run the application locally with its Testcontainers infrastructure:

   ```bash
   ./gradlew bootTestRun
   ```

   In another terminal, `curl http://localhost:8080/actuator/health` returns `"status":"UP"`. Stop it with `Ctrl+C`.

## Access tokens in tests

### Overview

Every request needs an access token. The end-to-end tests do not ask Keycloak for them: they sign their own, with a key generated for the run, and a small HTTP server publishes its public key, so the service validates every token with its real configuration (signature, type, issuer, audience and expiration). This way they also get the tokens that Keycloak never issues and that must be rejected: expired, for another service, from another issuer, an ID token, signed with another key, unsigned, signed with HMAC using the public key, or not a JWT.

The rejections are not repeated in the test of each use case: one test discovers every endpoint of the running application, Actuator included, and checks each one without a token and with every invalid token. A new endpoint is tested without writing anything, and one made public by mistake fails until it is declared public in the test, by method and path.

One integration test checks the other side: the tokens that a real Keycloak issues with the realm of the environment are accepted, and their subject is the user.

### Where it is used

- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/security/AccessTokenMother.java](../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/security/AccessTokenMother.java): valid tokens, and invalid ones, each a valid token with one value changed.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java](../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java) and [JwksServer.java](../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/security/JwksServer.java): the server of the public key, a client with the token of a new user and a client without a token.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/infrastructure/security/AuthenticationEndToEndTest.java](../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/infrastructure/security/AuthenticationEndToEndTest.java) and [EndpointMother.java](../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/api/rest/EndpointMother.java): every endpoint, discovered from the application, against every invalid token.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/infrastructure/security/KeycloakAccessTokenIntegrationTest.java](../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/infrastructure/security/KeycloakAccessTokenIntegrationTest.java): the tokens of a real Keycloak, against the controller with its use case mocked.

### How it is used

- The two clients of the end-to-end tests: `client` sends the token of a new user, created before each test, and `anonymousClient` sends none, for the tests that send their own token. A test whose behaviour depends on the user creates the token of that user, such as the customer of the order it places.
- The dynamic tests are named after the endpoint and the token (`POST /api/v1/orders with a token expired`), and the test fails if it finds no protected endpoint.
- The Keycloak test starts only the controller, the security and the error responses of the shared kernel, with its own container, instead of the whole application.

### How to verify

1. Make sure Docker is running.
2. Run the end-to-end tests of authentication:

   ```bash
   cd order-service
   ./gradlew endToEndTest --tests '*AuthenticationEndToEndTest'
   ```

   Expected: `BUILD SUCCESSFUL`, with a case for every protected endpoint (`GET /actuator` and those of the API) without a token and with each invalid token, and the health of the service answering without one. The report in `build/reports/tests/endToEndTest/index.html` names each case, such as `PATCH /api/v1/orders/{id}/shipping-address with a token issued for another audience`.
3. Run the test against a real Keycloak:

   ```bash
   ./gradlew integrationTest --tests '*KeycloakAccessTokenIntegrationTest'
   ```

   Expected: `BUILD SUCCESSFUL`, with the tokens of `alice`, `admin` and `portfolio-service` accepted, each order placed for the subject of its token, and a request without a token rejected.

## Related ADRs

- [ADR-0022: Separate test suites](../adrs/testing/0022-separate-test-suites.md)
- [ADR-0024: Test naming and structure](../adrs/testing/0024-test-naming-and-structure.md)
- [ADR-0023: Shared test fixtures](../adrs/testing/0023-shared-test-fixtures.md)
- [ADR-0020: Object mothers](../adrs/testing/0020-object-mothers.md)
- [ADR-0021: Custom assertions](../adrs/testing/0021-custom-assertions.md)
- [ADR-0010: Pinned container image versions](../adrs/infrastructure/docker/0010-pinned-container-image-versions.md)
- [ADR-0012: Local development with Testcontainers](../adrs/infrastructure/0012-local-development-with-testcontainers.md)
- [ADR-0013: Shared containers for integration tests](../adrs/testing/0013-shared-containers-for-integration-tests.md)
- [ADR-0051: End-to-end tests](../adrs/testing/0051-end-to-end-tests.md)
- [ADR-0052: Test data isolation](../adrs/testing/0052-test-data-isolation.md)
- [ADR-0061: Adapter tests against real infrastructure](../adrs/testing/0061-adapter-tests-against-real-infrastructure.md)
- [ADR-0075: Access tokens in end-to-end tests](../adrs/testing/0075-access-tokens-in-end-to-end-tests.md)
- [ADR-0076: Authentication tested for every endpoint](../adrs/testing/0076-authentication-tested-for-every-endpoint.md)
- [ADR-0084: Published event tests](../adrs/testing/0084-published-event-tests.md)
- [ADR-0118: Consumed event tests](../adrs/testing/0118-consumed-event-tests.md)
- [ADR-0119: Contract tests](../adrs/testing/0119-contract-tests.md)
- [ADR-0120: Versioned contracts](../adrs/testing/0120-versioned-contracts.md)
- [ADR-0123: Tests of the requests to other microservices](../adrs/testing/0123-tests-of-the-requests-to-other-microservices.md)
