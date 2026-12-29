# ADR-0123: Tests of the requests to other microservices

## Status

Accepted

## Context

An adapter that calls another microservice ([ADR-0121](../infrastructure/api/rest/0121-requests-to-other-microservices.md)) cannot be tested against the real one, as the adapters of the infrastructure of the service are ([ADR-0061](0061-adapter-tests-against-real-infrastructure.md)): it would need its image, its database and its data. An integration test against a server that imitates it only proves that the adapter is compatible with an imitation written by the same person, so it passes when the real service answers something else.

## Decision

Each part is tested where the test proves something:

| What                                                                                      | Where                                                                                    |
|-------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------|
| The conversion of the answer, and the rejection of an invalid one                         | Unit test of the response record                                                         |
| That both services understand each other                                                  | Contract test with Pact ([ADR-0119](0119-contract-tests.md)), verified by the real provider |
| What the use case does with the answer and with each failure, and what the request carries (the access token, the trace) | End-to-end test of the use case ([ADR-0051](0051-end-to-end-tests.md)), with the other service mocked |

- There is no integration test of the adapter or of the client.
- In the end-to-end tests, the other service is mocked with [WireMock](https://wiremock.org), on a local port. `AbstractEndToEndTest` points the service at it, so the real client is used: no class of the service is mocked.
- WireMock is used through a class of the test fixtures named `<What it gives>Server` (for example, `CatalogServer`), which says what the other service answers in the words of the tests (`answerProducts(...)`, `failWith(503)`). It does not reproduce the logic of the other service, such as its filters: the test sets the answer, and checks the request that was received.
- The dependency is `wiremock-standalone`, which carries its own copies of its libraries, so they do not mix with those of Spring Boot.
- Keycloak is still mocked by `JwksServer` ([ADR-0075](0075-access-tokens-in-end-to-end-tests.md)): it only publishes one fixed document, which needs no tool.
- The server keeps the requests it receives, so that a test can check them, and can be told to fail. `AbstractEndToEndTest` resets it before each test.
- `AbstractEndToEndTest` also closes the circuit breakers ([ADR-0124](../infrastructure/api/rest/0124-resilience-patterns.md)) before each test, so the failures of a test do not reject the requests of the next one. A test that needs one open causes the failures itself, and does not wait for it to let calls through again: it changes its state (`transitionToHalfOpenState()`).
- The other suites that start the application set an address that does not exist, so a call made by mistake fails.

## Consequences

- No test passes only because the imitation agrees with the adapter: the compatibility is proven by the contract.
- The failures of the other service are tested by what the client of the API sees.
- An adapter is not completely tested until the use case that calls it has its end-to-end tests and its contract exists.
- Failures that are hard to cause in a real server (a connection cut, a slow answer) take one line.
- The mocked server must answer as the contract says: nothing checks it.

## Examples

### Good: The conversion, in a unit test

```java
@Test
void convertsEveryProductInItsOrder() {
    AvailableProductsResponse response = AvailableProductsResponseMother.from(inEuros, inYen);

    assertConvertedInto(List.of(inEuros, inYen), response.toCatalogProducts());
}
```

### Good: The answer of the other service set by the test, and the request checked

```java
CATALOG.answerProductsOf(lines);

client.post().uri("/api/v1/orders").body(request).exchange().expectStatus().isCreated();

assertThat(CATALOG.requests()).singleElement()
        .satisfies(sent -> assertThat(sent.getHeader("Authorization")).isEqualTo("Bearer " + accessToken));
```

### Good: A failure of the connection

```java
CATALOG.failWith(Fault.CONNECTION_RESET_BY_PEER);
```

### Bad: An integration test of the adapter against an imitation

```java
class RestProductCatalogIntegrationTest extends AbstractIntegrationTest {

    @Test
    void findsTheAvailableProducts() {
        CATALOG.answerProducts(product);   // our own server, which answers what the adapter expects

        assertThat(productCatalog.findAvailable(Set.of(product.id())).join().value()).containsExactly(product);
    }
}
```

### Bad: A server written by hand that reproduces the other service

```java
List<Product> found = parameters.get("id[in]").stream().map(products::get).toList();   // the filter of the catalog, again
exchange.getResponseBody().write(json(found).getBytes());
```

### Bad: The port mocked in an end-to-end test

```java
@MockitoBean
ProductCatalog productCatalog;   // the client, the token and the failures are not tested
```

## Real world examples

- [order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponseTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponseTest.java): the conversion of an answer.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/catalog/CatalogServer.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/catalog/CatalogServer.java): what another microservice answers, with WireMock.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java): points the service at it.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): the answers, the failures and the request, from the use case.

## Related ADRs

- [ADR-0051: End-to-end tests](0051-end-to-end-tests.md)
- [ADR-0061: Adapter tests against real infrastructure](0061-adapter-tests-against-real-infrastructure.md)
- [ADR-0075: Access tokens in end-to-end tests](0075-access-tokens-in-end-to-end-tests.md)
- [ADR-0119: Contract tests](0119-contract-tests.md)
- [ADR-0124: Resilience patterns](../infrastructure/api/rest/0124-resilience-patterns.md)
- [ADR-0121: Requests to other microservices](../infrastructure/api/rest/0121-requests-to-other-microservices.md)
