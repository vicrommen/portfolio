# ADR-0076: Authentication tested for every endpoint

## Status

Accepted

## Context

Every endpoint requires an access token unless it is declared public ([ADR-0072](../infrastructure/security/oauth2/0072-authentication-with-access-tokens.md)). Repeating the rejections of missing and invalid tokens in the end-to-end test of each use case ([ADR-0051](0051-end-to-end-tests.md)) multiplies the same cases, and a new endpoint is only tested if its author remembers to add them. A list of endpoints written by hand has the same problem.

## Decision

- One end-to-end test, `AuthenticationEndToEndTest`, checks the authentication of every endpoint of the service. The endpoints are discovered from the running application (`EndpointMother.allOf`, shared test fixtures), Actuator included, never listed by hand.
- For each protected endpoint, it checks that a request without a token, and a request with each invalid token of `AccessTokenMother` ([ADR-0075](0075-access-tokens-in-end-to-end-tests.md)), is rejected with the complete error response and its `WWW-Authenticate` header ([ADR-0046](../infrastructure/api/rest/0046-api-error-responses.md)). They are dynamic tests, named after the endpoint and the token.
- The public endpoints are declared in the test by method and path, as the service publishes them (`/actuator/health/**`), and each one is checked to answer without a token. The test fails if no protected endpoint is found.
- The end-to-end tests of each use case do not test missing or invalid tokens: they test the behaviour of the use case with a valid one.

## Consequences

- A new endpoint is tested without writing anything. If it was made public by mistake, the test fails until it is declared public in the test.
- Making an endpoint public needs two changes, in the security configuration and in the test, so it is a visible decision.
- The number of tests grows with endpoints times tokens; they are cheap, because they are rejected before any use case runs.
- Path variables are filled with a random UUID: an endpoint whose variable is not a UUID would need its own value.

## Examples

### Good: Every discovered endpoint with every invalid token

```java
@TestFactory
Stream<DynamicTest> everyEndpointRejectsAnInvalidAccessToken() {
    return protectedEndpoints().stream()
            .flatMap(endpoint -> invalidAccessTokens().map(accessToken -> dynamicTest(
                    endpoint + " with a token " + accessToken.getName(),
                    () -> rejectsAnInvalidAccessToken(endpoint, accessToken.getPayload()))));
}
```

### Good: Public endpoints declared by method and path

```java
private static final Set<Endpoint> PUBLIC = Set.of(new Endpoint(GET, HEALTH), new Endpoint(GET, HEALTH + "/**"));
```

### Bad: The rejections repeated in each use case

```java
class GetOrderEndToEndTest extends AbstractEndToEndTest {
    @Test
    void rejectsARequestWithoutAnAccessToken() { ... }
}
```

### Bad: A list of endpoints written by hand

```java
static Stream<Endpoint> endpoints() {
    return Stream.of(new Endpoint(POST, "/api/v1/orders"), new Endpoint(GET, "/api/v1/orders/{id}"));   // a new endpoint is never tested
}
```

## Real world examples

- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/infrastructure/security/AuthenticationEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/infrastructure/security/AuthenticationEndToEndTest.java): the checks of every endpoint.
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/api/rest/EndpointMother.java](../../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/api/rest/EndpointMother.java): the discovery of the endpoints.

## Related ADRs

- [ADR-0051: End-to-end tests](0051-end-to-end-tests.md)
- [ADR-0075: Access tokens in end-to-end tests](0075-access-tokens-in-end-to-end-tests.md)
- [ADR-0072: Authentication with access tokens](../infrastructure/security/oauth2/0072-authentication-with-access-tokens.md)
- [ADR-0046: API error responses](../infrastructure/api/rest/0046-api-error-responses.md)
- [ADR-0023: Shared test fixtures](0023-shared-test-fixtures.md)
