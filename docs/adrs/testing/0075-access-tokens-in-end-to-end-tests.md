# ADR-0075: Access tokens in end-to-end tests

## Status

Accepted

## Context

Every request of an end-to-end test needs an access token ([ADR-0072](../infrastructure/security/oauth2/0072-authentication-with-access-tokens.md)). Requesting them from a real Keycloak makes the suite start another container, depend on the flows of the realm, and only get the tokens that Keycloak issues: never an expired one, one for another audience or one with a wrong signature, which are the ones that must be rejected.

Turning off the validation of the signature in the tests, or mocking the decoder, would test a service that is not the one deployed.

## Decision

- End-to-end tests sign their own tokens. `AccessTokenMother` (test fixtures of the shared kernel, [ADR-0023](0023-shared-test-fixtures.md)) creates them as the identity provider does ([ADR-0073](../infrastructure/security/oauth2/0073-access-token-contract.md)), signed with an RSA key generated for the test run: valid ones for a given user or a new one, and invalid ones, each a valid token with one value changed (expired, another audience, another issuer, another type, another key, no signature, HMAC with the public key, not a JWT). Its methods receive the audience, the name of the microservice under test, which `AbstractEndToEndTest` declares once (`AUDIENCE`).
- `JwksServer`, in the same fixtures, publishes the public key of that run on a local port. `AbstractEndToEndTest` points the service at it (`jwk-set-uri`) and at the issuer of the mother (`issuer-uri`). The service validates the tokens with its real configuration: signature, type, issuer, audience and expiration.
- `AbstractEndToEndTest` gives two clients:
  - `client`: sends a valid token of a new user, created before each test. Tests use it unless the user matters.
  - `anonymousClient`: sends no token. Tests use it to send their own token, or none.
- A test whose behaviour depends on the user creates the token of that user, such as the customer of the order it places.
- One integration test checks that the tokens that a real Keycloak issues with the realm of the environment ([ADR-0074](../infrastructure/security/keycloak/0074-keycloak-realm-as-code.md)) are accepted, and that their subject is the user: a slice with its own container ([ADR-0013](0013-shared-containers-for-integration-tests.md)).

## Consequences

- The suite needs no Keycloak, and every invalid token can be tested.
- The service is tested with the same validation it runs in production.
- If Keycloak changes its tokens, the end-to-end tests do not notice: the integration test against Keycloak does.
- The mother must follow the contract: a claim that Keycloak adds and the mother does not is not tested in the end-to-end tests.

## Examples

### Good: The token of the user that the test needs

```java
CustomerId customerId = CustomerIdMother.random();
String accessToken = AccessTokenMother.ofUser(AUDIENCE, customerId.value());

OrderResponse response = place(request, accessToken);

assertStoredAsPlaced(customerId, lines, shippingAddress, stored);
```

### Good: Invalid tokens, each a valid one with one value changed

```java
named("expired", AccessTokenMother.expired(AUDIENCE)),
named("issued for another audience", AccessTokenMother.random("another-service")),
```

### Bad: The signature not validated in the tests

```java
@MockitoBean
JwtDecoder jwtDecoder;   // the service under test is not the one deployed
```

## Real world examples

- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/security/AccessTokenMother.java](../../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/security/AccessTokenMother.java): valid and invalid tokens.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/AbstractEndToEndTest.java): the key server and the two clients.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): a test that needs the token of a given user.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/infrastructure/security/KeycloakAccessTokenIntegrationTest.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/infrastructure/security/KeycloakAccessTokenIntegrationTest.java): the tokens of a real Keycloak.

## Related ADRs

- [ADR-0051: End-to-end tests](0051-end-to-end-tests.md)
- [ADR-0076: Authentication tested for every endpoint](0076-authentication-tested-for-every-endpoint.md)
- [ADR-0072: Authentication with access tokens](../infrastructure/security/oauth2/0072-authentication-with-access-tokens.md)
- [ADR-0073: Access token contract](../infrastructure/security/oauth2/0073-access-token-contract.md)
- [ADR-0013: Shared containers for integration tests](0013-shared-containers-for-integration-tests.md)
- [ADR-0020: Object mothers](0020-object-mothers.md)
- [ADR-0023: Shared test fixtures](0023-shared-test-fixtures.md)
