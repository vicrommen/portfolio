# ADR-0051: End-to-end tests

## Status

Accepted

## Context

Unit tests depend on the internal structure of the code: its classes, methods and value objects. A refactoring changes or removes them together with the code, so passing unit tests do not prove that the service still behaves as before. Integration tests check one adapter against its infrastructure (for example, a repository against the database), not the behaviour of a use case.

Only tests that run each use case as its callers do, through its API or with the events it processes, can prove that a refactoring kept its behaviour. They are the safety net that makes refactoring safe, so they must cover every behaviour a client can observe, not only the happy path.

The shape of the API (paths, member names, types) is the contract, and it will be checked by contract testing in the pipeline. End-to-end tests do not duplicate that check: they test behaviour. Neither do they test third-party libraries: how Jackson reads a value of the wrong type is not a behaviour of the service, and the translation of those errors into error responses is tested by the unit tests of `ApiExceptionHandler`.

## Decision

- Every use case exposed by an API, or run by an event of another service, has an end-to-end test class, `<UseCase>EndToEndTest`, in its own suite: `src/endToEndTest`, task `endToEndTest` ([ADR-0022](0022-separate-test-suites.md)). The integration suite keeps the tests of the adapters against their infrastructure.
- They test the microservice alone, as a black box: the whole application on a random port, called through its real HTTP API, with its own infrastructure in Testcontainers (shared singleton containers, [ADR-0013](0013-shared-containers-for-integration-tests.md), in `AbstractEndToEndTest`) and the communications with other services mocked. No class of the service is mocked.
- An event is an input like a request: the test sends the message to its topic, in an embedded broker, and checks what it leaves behind. The rules below about requests and responses apply to the use cases of an API; those of the events are defined in [ADR-0118](0118-consumed-event-tests.md).
- Requests are authenticated with access tokens that the tests sign themselves ([ADR-0075](0075-access-tokens-in-end-to-end-tests.md)): `client` sends the token of a new user, `anonymousClient` sends none, and a test whose behaviour depends on the user sends the token of that user. Missing and invalid tokens are not tested per use case, but once for every endpoint ([ADR-0076](0076-authentication-tested-for-every-endpoint.md)).
- The data that a test needs before its request may be stored directly with the repositories of the service (its write ports) and the object mothers of the domain, as the test finds convenient. The API does not reach every state (a confirmed order, the orders of a given customer, a given moment of creation), and storing the data is a precondition of the test, not the behaviour under test: the request under test always goes through the API.
- They test behaviour, not the contract. Requests are built with the request DTOs and their object mothers, and responses are read as the response DTOs and checked with their custom assertions ([ADR-0020](0020-object-mothers.md), [ADR-0021](0021-custom-assertions.md)). Each rejected request is a valid one with one value changed by a `with...` method of its mother.
- They are exhaustive. Each class covers every behaviour a client can observe:
  - Success: status, headers (`Location`, `ETag`) and the complete body.
  - The state left by the use case: through the API when an endpoint reads it, otherwise through the read port.
  - The events published by the use case, read from the outbox: the event added on success, and none when the aggregate is left unchanged ([ADR-0084](0084-published-event-tests.md)).
  - Every rejection by the domain: every part of the request, missing or invalid, at least once, so that each one is proven to reach its value object and to be named in the error. The limits of each rule stay in the unit tests of the domain.
  - The HTTP errors of the use case (`404`, `409`, `412`, `428`, a malformed `If-Match`, `304`, ...), and its idempotency, or the lack of it.
- What they check of the observability of a use case is defined in [ADR-0108](0108-observability-tests.md).
- They do not send raw JSON: values of the wrong type, unreadable bodies and unsupported media types are not tested per endpoint.
- Error responses are checked completely ([ADR-0046](../infrastructure/api/rest/0046-api-error-responses.md)): status, media type, `type`, `title`, `detail`, `instance`, `code`, `field` and `errorId` (`ProblemDetailAssertions`). Codes, fields and details are literals, never constants of the service: they are behaviour that clients rely on.
- The expected response is built from the state left by the use case (the stored aggregate), never with the response assembler of the service, which would compare the assembler with itself.
- Rejections are parameterized tests, one case per scenario, named after it.
- A refactoring never changes what an end-to-end test expects. If an expectation has to change, the behaviour changed, and it is reviewed as such; if it breaks clients, it goes to a new version of the API ([ADR-0047](../infrastructure/api/rest/0047-rest-api-conventions.md)).

## Consequences

- The internal code can be refactored freely: if the expectations of the end-to-end tests pass unchanged, clients see no difference in behaviour.
- The tests are short: requests and expected responses come from the mothers and assertions already used by the unit tests, and each rejection is one line.
- A renamed member of a request or response DTO changes the test too, so these tests do not detect a change of the contract. That is the job of contract testing in the pipeline, and until it exists it is not checked automatically.
- A configuration of the service that changes how values are read (for example, rejecting decimals where an integer is expected) is not checked here and needs its own test.
- Data stored with a repository skips the use cases that would create it, so a test can start from states that the API does not reach yet, and must only store states that the domain allows (the mothers build valid aggregates).
- The orchestration of the application services is tested here ([ADR-0045](0045-application-service-tests.md)).
- They are slower than unit tests and need Docker. The context and the containers start once per suite, so each extra case costs little.

## Examples

### Good: A valid request with one value changed, and the complete error checked

```java
invalid("zero units", withLine(valid, 0, line -> withQuantity(line, 0)),
        "value.too-small", "lines[0].quantity", "lines[0].quantity must be at least 1, but was 0"),

assertFieldProblem(HttpStatus.BAD_REQUEST, expectedCode, expectedField, expectedDetail, "/api/v1/orders", problem);
```

### Good: The response checked against the stored aggregate

```java
OrderResponse response = result.getResponseBody();
Order stored = orderQueryRepository.findById(OrderId.of(response.id())).orElseThrow();
assertRepresents(stored, response);
```

### Good: The data of a search stored with the repository, and the search through the API

```java
Order confirmed = orderRepository.save(OrderMother.withVersion(
        OrderMother.withStatus(OrderMother.random(), OrderStatus.CONFIRMED), null));

PageResponse<OrderResponse> page = client.get().uri("/api/v1/orders?status[eq]=CONFIRMED")...;

assertRepresents(Page.of(List.of(confirmed), 0, 20, 1), page);
```

### Bad: Only the happy path

```java
@Test
void placesAnOrder() {
    client.post().uri("/api/v1/orders").body(request).exchange().expectStatus().isCreated();
}
```

### Bad: The expectation taken from the code of the service

```java
assertThat(response).isEqualTo(OrderResponseAssembler.toResponse(stored));   // the assembler compared with itself
assertThat(problem.getProperties()).containsEntry("code", ApiExceptionHandler.INVALID_FORMAT);
```

### Bad: Testing a third-party library in every endpoint

```java
wrongType("a malformed product id", "{\"lines\": [{\"productId\": \"not-a-uuid\"}]}", "lines[0].productId"),
```

### Bad: A refactoring that adapts the expectations

```text
refactor: split the validation of the address
    M  src/endToEndTest/.../PlaceOrderEndToEndTest.java   # "postalCode is not valid for ES" became another detail: not a refactoring
```

## Real world examples

- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): every behaviour of a use case, with parameterized rejections.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/api/rest/place/PlaceOrderRequestMother.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/api/rest/place/PlaceOrderRequestMother.java): valid requests, and copies with one value changed.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/api/rest/OrderResponseAssertions.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/api/rest/OrderResponseAssertions.java): checks that a response represents an order.
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/assertions/api/rest/PageResponseAssertions.java](../../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/assertions/api/rest/PageResponseAssertions.java): checks that the response of a search represents the expected page.
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/assertions/api/rest/ProblemDetailAssertions.java](../../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/assertions/api/rest/ProblemDetailAssertions.java): checks a complete error response.

## Related ADRs

- [ADR-0022: Separate test suites](0022-separate-test-suites.md)
- [ADR-0013: Shared containers for integration tests](0013-shared-containers-for-integration-tests.md)
- [ADR-0024: Test naming and structure](0024-test-naming-and-structure.md)
- [ADR-0045: Application service tests](0045-application-service-tests.md)
- [ADR-0046: API error responses](../infrastructure/api/rest/0046-api-error-responses.md)
- [ADR-0047: REST API conventions](../infrastructure/api/rest/0047-rest-api-conventions.md)
- [ADR-0020: Object mothers](0020-object-mothers.md)
- [ADR-0021: Custom assertions](0021-custom-assertions.md)
- [ADR-0050: Request DTOs](../infrastructure/api/rest/0050-request-dtos.md)
- [ADR-0052: Test data isolation](0052-test-data-isolation.md)
- [ADR-0035: Repositories](../architecture/0035-repositories.md)
- [ADR-0075: Access tokens in end-to-end tests](0075-access-tokens-in-end-to-end-tests.md)
- [ADR-0076: Authentication tested for every endpoint](0076-authentication-tested-for-every-endpoint.md)
- [ADR-0084: Published event tests](0084-published-event-tests.md)
- [ADR-0118: Consumed event tests](0118-consumed-event-tests.md)
