# ADR-0122: Access token forwarding

## Status

Accepted

## Context

Every endpoint requires an access token ([ADR-0072](0072-authentication-with-access-tokens.md)), also when another microservice calls it. A service that serves the request of a user can call with the token of that user, or with one of its own. With its own, the service that is called does not know which user it is working for, and cannot decide what that user may do.

## Decision

- A request to another microservice made while serving the request of a user carries the access token of that user, unchanged.
- An interceptor of the client of that microservice adds it ([ADR-0121](../../api/rest/0121-requests-to-other-microservices.md)): neither the use cases, nor the ports, nor the adapters receive the token.
- The interceptor reads the token from the security context, so the client is called in the thread that serves the request.
- Without a token, the request is not sent: it fails with an `IllegalStateException`, since it is a programming error.
- The token is only sent to microservices of the platform, whose names are in its audience ([ADR-0073](0073-access-token-contract.md)).

## Consequences

- The service that is called knows the user, and applies its own rules to them.
- No credentials of the service are needed to call another one.
- Work that is not started by the request of a user (for example, an event) has no token to forward, so it cannot use such a client.
- A call moved to another thread loses the token, and fails.
- A token of a user is accepted by every microservice in its audience, not only by the one that the user called.

## Examples

### Good: The interceptor of the client adds the token

```java
this.restClient = builder.baseUrl(url).requestInterceptor(new AccessTokenForwardingInterceptor()).build();
```

### Bad: The token passed through the use case

```java
placeOrder.place(customerId, accessToken.getTokenValue(), lines, ...);   // a detail of the transport
```

### Bad: The client called in another thread

```java
CompletableFuture.supplyAsync(() -> productCatalog.findAvailable(ids));   // no security context there
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AccessTokenForwardingInterceptor.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AccessTokenForwardingInterceptor.java): the interceptor.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/CatalogServiceClient.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/CatalogServiceClient.java): the client that uses it.

## Related ADRs

- [ADR-0072: Authentication with access tokens](0072-authentication-with-access-tokens.md)
- [ADR-0073: Access token contract](0073-access-token-contract.md)
- [ADR-0121: Requests to other microservices](../../api/rest/0121-requests-to-other-microservices.md)
