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
- In the end-to-end tests, the other service is mocked with an HTTP server on a local port, in the test fixtures (for example, `CatalogServer`), as `JwksServer` does with Keycloak ([ADR-0075](0075-access-tokens-in-end-to-end-tests.md)). `AbstractEndToEndTest` points the service at it, so the real client is used: no class of the service is mocked.
- The server keeps the requests it receives, so that a test can check them, and can be told to fail. A test that uses it resets it first.
- The other suites that start the application set an address that does not exist, so a call made by mistake fails.

## Consequences

- No test passes only because the imitation agrees with the adapter: the compatibility is proven by the contract.
- The failures of the other service are tested by what the client of the API sees.
- An adapter is not completely tested until the use case that calls it has its end-to-end tests and its contract exists.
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

### Bad: An integration test of the adapter against an imitation

```java
class RestProductCatalogIntegrationTest extends AbstractIntegrationTest {

    @Test
    void findsTheAvailableProducts() {
        CATALOG.add(product);   // our own server, which answers what the adapter expects

        assertThat(productCatalog.findAvailable(Set.of(product.id()))).containsExactly(product);
    }
}
```

### Bad: The port mocked in an end-to-end test

```java
@MockitoBean
ProductCatalog productCatalog;   // the client, the token and the failures are not tested
```

## Real world examples

- [order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponseTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponseTest.java): the conversion of an answer.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/catalog/CatalogServer.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/catalog/CatalogServer.java): the server that takes the place of another microservice.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java): points the service at it.

## Related ADRs

- [ADR-0051: End-to-end tests](0051-end-to-end-tests.md)
- [ADR-0061: Adapter tests against real infrastructure](0061-adapter-tests-against-real-infrastructure.md)
- [ADR-0075: Access tokens in end-to-end tests](0075-access-tokens-in-end-to-end-tests.md)
- [ADR-0119: Contract tests](0119-contract-tests.md)
- [ADR-0121: Requests to other microservices](../infrastructure/api/rest/0121-requests-to-other-microservices.md)
