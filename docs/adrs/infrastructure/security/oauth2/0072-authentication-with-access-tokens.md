# ADR-0072: Authentication with access tokens

## Status

Accepted

## Context

The APIs of the microservices are called by users, through web and command line clients, and by other services. They must know who calls them, without each microservice keeping users, passwords or sessions of its own, and without each one configuring its security differently.

An endpoint that is forgotten in a list of protected paths is open to anyone. The opposite default, where every endpoint is protected unless it is declared public, fails safely: a forgotten endpoint answers `401`.

## Decision

- Every microservice with an API is an OAuth 2.0 resource server: it authenticates each request with the access token (JWT) sent as `Authorization: Bearer <token>`, issued by the identity provider ([ADR-0074](../keycloak/0074-keycloak-realm-as-code.md)). Which tokens it accepts is defined in [ADR-0073](0073-access-token-contract.md).
- Every endpoint requires an access token by default. An endpoint that answers without one is an explicit exception, declared by method and path, because the same path can be public for one method and protected for another. Today the only public endpoint is the health of the service (`GET /actuator/health` and `GET /actuator/health/**`), which the probes of the platform call without a token.
- The APIs are stateless: no sessions, no cookies, and so no CSRF protection.
- The configuration lives in the `spring` feature of the shared kernel ([ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)): `ApiSecurityAutoConfiguration` declares the `SecurityFilterChain` and runs before the security auto-configurations of Spring Boot, which back off. Spring Security is a compile-only dependency of the feature, so only the microservices that have it are resource servers. A microservice with other public endpoints declares its own `SecurityFilterChain`, which replaces the shared one.
- The authenticated user is the subject (`sub`) of the token. Controllers read it with `@AuthenticationPrincipal Jwt` and pass it to the use case as a scalar ([ADR-0043](../../../architecture/application/0043-application-service-input-and-output.md)); the request body never says who the user is.
- Authentication fails in the filters of Spring Security, before Spring MVC. `ApiAuthenticationEntryPoint` hands the failure to the exception handlers of Spring MVC, so it is answered with the standard error response ([ADR-0046](../../api/rest/0046-api-error-responses.md)).

## Consequences

- Microservices store no credentials and keep no sessions; they only need the public keys of the identity provider.
- A new endpoint is protected without doing anything; making it public is a visible decision.
- A client cannot act on behalf of another user by changing the body of a request.
- Every microservice answers missing and invalid tokens in the same way.
- Declaring another public endpoint means replacing the whole shared `SecurityFilterChain`.
- Authorization (who may do what) is not covered here: an authenticated user can call every protected endpoint.

## Examples

### Good: The customer is the subject of the token

```java
@PostMapping("/orders")
public ResponseEntity<OrderResponse> place(@RequestBody PlaceOrderRequest request,
        @AuthenticationPrincipal Jwt accessToken) {
    UUID customerId = UUID.fromString(accessToken.getSubject());
    ...
}
```

### Bad: The client says who the user is

```java
public record PlaceOrderRequest(UUID customerId, List<PlaceOrderLineRequest> lines, ...) {
}
```

### Good: Protected by default, public endpoints declared by method and path

```java
.authorizeHttpRequests(requests -> requests
        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
        .anyRequest().authenticated())
```

### Bad: Only the listed paths are protected

```java
.authorizeHttpRequests(requests -> requests
        .requestMatchers("/api/v1/orders/**").authenticated()
        .anyRequest().permitAll())   // a new endpoint outside that path is open
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiSecurityAutoConfiguration.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiSecurityAutoConfiguration.java): the shared filter chain.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiAuthenticationEntryPoint.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiAuthenticationEntryPoint.java): failures handed to the exception handlers.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderController.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderController.java): the customer taken from the subject of the token.

## Related ADRs

- [ADR-0073: Access token contract](0073-access-token-contract.md)
- [ADR-0074: Keycloak realm as code](../keycloak/0074-keycloak-realm-as-code.md)
- [ADR-0046: API error responses](../../api/rest/0046-api-error-responses.md)
- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0043: Application service input and output](../../../architecture/application/0043-application-service-input-and-output.md)
- [ADR-0076: Authentication tested for every endpoint](../../../testing/0076-authentication-tested-for-every-endpoint.md)
