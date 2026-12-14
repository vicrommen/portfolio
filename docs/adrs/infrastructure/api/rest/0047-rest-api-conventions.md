# ADR-0047: REST API conventions

## Status

Accepted

## Context

Every microservice exposes a REST API. If each one chooses its own paths and versioning, clients have to learn the rules of every service, and an incompatible change to an endpoint breaks its existing clients.

## Decision

- Every path of a REST API starts with its major version: `/api/v1`.
- Controllers of version 1 extend `ApiV1Controller` (shared kernel, `spring` feature), which sets the `/api/v1` root path with a class-level `@RequestMapping`.
- Controllers never declare a class-level `@RequestMapping`, which would replace the one of their parent: they declare the path of their resource on each handler method (`@PostMapping("/orders")`).
- Resources are named in plural lowercase kebab-case (`/orders`), and a single resource is identified by its id in the path (`/orders/{id}`).
- An incompatible change is published under the next version (`/api/v2`), with its own parent controller; the previous version stays available until its clients have moved.
- Errors follow [ADR-0046](0046-api-error-responses.md), and the JSON types of the values follow [ADR-0053](0053-json-types.md).

## Consequences

- Every API is versioned and laid out in the same way, so a client of one service already knows the others.
- The version of an endpoint is set in a single place.
- The compiler does not prevent a class-level `@RequestMapping` in a controller: it is a review rule.

## Examples

### Good: The controller extends the version and maps its resource on the method

```java
@RestController
public class PlaceOrderController extends ApiV1Controller {

    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> place(@RequestBody PlaceOrderRequest request) { ... }
}
```

### Bad: A class-level mapping that replaces the version

```java
@RestController
@RequestMapping("/orders")
public class PlaceOrderController extends ApiV1Controller { ... }   // served at /orders, not /api/v1/orders
```

### Bad: The version written in every controller

```java
@PostMapping("/api/v1/orders")
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiV1Controller.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiV1Controller.java): sets the version of every controller of version 1.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/requestcancellation/RequestOrderCancellationController.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/requestcancellation/RequestOrderCancellationController.java): extends the version and maps a subresource of a single resource on its method (`/orders/{id}/cancel`).

## Related ADRs

- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0048: ETags and conditional requests](0048-etags-and-conditional-requests.md)
- [ADR-0053: JSON types](0053-json-types.md)
- [ADR-0014: Hexagonal architecture](../../../architecture/0014-hexagonal-architecture.md)
- [ADR-0017: Shared kernel](../../../architecture/0017-shared-kernel.md)
- [ADR-0068: REST adapter packages](0068-rest-adapter-packages.md)
- [ADR-0069: One controller per use case](0069-one-controller-per-use-case.md)
