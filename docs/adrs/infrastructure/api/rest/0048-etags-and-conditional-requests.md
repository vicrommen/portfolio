# ADR-0048: ETags and conditional requests

## Status

Accepted

## Context

Aggregates have a version that persistence checks before storing a change ([ADR-0036](../../../architecture/0036-optimistic-locking.md)), and operations requested by a client receive the version the client read. Clients need to receive that version with every resource and to send it back when they change it. HTTP already defines how: the `ETag` header identifies the state of a resource, `If-Match` makes a change conditional on that state, and `If-None-Match` lets a client that already has a state skip downloading it again (RFC 9110). Using the standard headers keeps versions out of the request and response bodies, and lets clients, proxies and caches use them without knowing the API.

## Decision

- The ETag of a resource is the version of the aggregate it was assembled from, as a strong entity tag: version `3` is `"3"`, quotes included. `ETags.of(version)` (shared kernel, `spring` feature) builds it; it is never written by hand.
- Every response that carries a resource carries its ETag. Controllers build them with `ETaggedResponses.ok(version, body)` and `ETaggedResponses.created(location, version, body)`, from the version of the aggregate returned by the application service ([ADR-0043](../../../architecture/application/0043-application-service-input-and-output.md)), never from the request.
- Every request that changes an existing resource must send `If-Match` with the ETag the client read. The controller reads it with `ETags.versionFromIfMatch(header)` and passes the version to the application service, which bases the change on it ([ADR-0036](../../../architecture/0036-optimistic-locking.md)):
  - Without `If-Match`, the request is rejected with `428 Precondition Required` (`if-match.required`): a client never changes a resource without saying which state it read.
  - An `If-Match` that is not a single strong ETag of a version (a weak ETag, `*`, a list, or any other text) is rejected with `400` (`if-match.invalid`).
  - An `If-Match` with an outdated version is rejected by persistence with `412 Precondition Failed` (`resource.version-conflict`, [ADR-0046](0046-api-error-responses.md)).
- Requests that create a resource send no `If-Match`: there is no state to have read.
- Reads accept `If-None-Match`: when it matches the ETag of the response, Spring MVC answers `304 Not Modified` without a body. No controller code is needed for it.
- The results of a search carry no ETag, neither for the page nor for each item: a page is not a resource with a version, and the items carry no version in their body. A client that changes an item of a page gets it first (`GET`), to read its ETag ([ADR-0071](0071-search-query-string-syntax.md)).
- The header errors are `ApiException`s ([ADR-0046](0046-api-error-responses.md)), and name the header in their `field`.

## Consequences

- A client never overwrites a change it has not seen: every change is conditional on the state it read.
- The version travels in standard headers, so request and response bodies hold only the resource, and generic HTTP clients and caches understand it.
- A client that reads a resource again without changes gets a `304` without its body.
- Every change of an existing resource needs one header more; clients that ignore it get a `428` that says what to send.
- Version numbers are visible to clients. They reveal how many times a resource changed, nothing else.

## Examples

### Good: A read and a change that use the ETag

```java
@GetMapping("/orders/{id}")
public ResponseEntity<OrderResponse> get(@PathVariable UUID id) {
    Order order = getOrder.get(id);
    return ETaggedResponses.ok(order.version(), OrderResponseAssembler.toResponse(order));
}

@PostMapping("/orders/{id}/cancel")
public ResponseEntity<OrderResponse> request(@PathVariable UUID id,
        @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch,
        @RequestBody RequestOrderCancellationRequest request) {
    Order order = requestOrderCancellation.request(id, ETags.versionFromIfMatch(ifMatch),
            request.cancellationReason());
    return ETaggedResponses.ok(order.version(), OrderResponseAssembler.toResponse(order));
}
```

`required = false` lets `ETags` reject a missing header with `428` and its code, instead of the generic `400` of Spring MVC.

### Bad: The version in the body

```java
public record RequestCancellationRequest(Long version, String reason) { }   // If-Match exists for this
```

### Bad: A change without the version the client read

```java
Order current = getOrder.get(id);
requestOrderCancellation.request(id, current.version().value(), request.reason());   // overwrites changes the client never saw
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ETags.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ETags.java): the ETag of a version, and the version of an `If-Match` header.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ETaggedResponses.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ETaggedResponses.java): responses that carry a resource and its ETag.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/requestcancellation/RequestOrderCancellationController.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/requestcancellation/RequestOrderCancellationController.java): a change based on the version of `If-Match`.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/RequestOrderCancellationEndToEndTest.java](../../../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/RequestOrderCancellationEndToEndTest.java): the new ETag, `412`, `428` and a malformed `If-Match`.

## Related ADRs

- [ADR-0036: Optimistic locking](../../../architecture/0036-optimistic-locking.md)
- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0047: REST API conventions](0047-rest-api-conventions.md)
- [ADR-0043: Application service input and output](../../../architecture/application/0043-application-service-input-and-output.md)
- [ADR-0071: Search query string syntax](0071-search-query-string-syntax.md)
