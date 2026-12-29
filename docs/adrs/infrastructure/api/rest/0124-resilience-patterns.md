# ADR-0124: Resilience patterns

## Status

Accepted

## Context

Another microservice may be slow or fail, and a request to it ([ADR-0121](0121-requests-to-other-microservices.md)) without limits makes this service slow too: with the catalog stopped, an order took more than a minute to be rejected.

What to do depends on what the answer is used for, not on the microservice that is called: a use case can wait longer than another, an old answer kept in a cache is valid for some and not for others, and how many failures are too many depends on the expected use. A configuration shared by every request to a microservice cannot fit all of them.

## Decision

- Resilience patterns are applied with the annotations of [Resilience4j](https://resilience4j.readme.io) on the method of the adapter that implements the port (for example, `RestProductCatalog.findAvailable`), never in the client shared by the requests (`CatalogServiceClient`).
- Each operation chooses the patterns that its use case needs. Every one has at least a time limit (`@TimeLimiter`) and a circuit breaker (`@CircuitBreaker`).
- Each operation has its own instance of each pattern, named after it in kebab-case (for example, `find-available-products`) and configured in `application.yaml` under that name. Two operations never share an instance, even if they call the same microservice.
- The time that a use case waits is set with `@TimeLimiter`, not in the HTTP client.
- The HTTP client has a `read-timeout` of 10 seconds (`spring.http.clients.read-timeout`), common to every request, only as a safety net: `@TimeLimiter` stops the wait but not the request, which would stay open for as long as the other microservice does not answer. It is always longer than the time limit of any operation.
- The annotations are used as Resilience4j defines them, without extensions of our own: `@TimeLimiter` needs an asynchronous method, so the method returns a `CompletableFuture`.
- The circuit breaker counts only the temporary failures (`record-exceptions`): the exception of the port that says that the data is unavailable, and the `TimeoutException` of the time limit. A bug between both services does not open it, since stopping the requests does not solve it.
- The fallback is a private method of the adapter for each exception it handles (`TimeoutException`, `CallNotPermittedException`), declared in the outer pattern, the circuit breaker. When there is nothing to use instead of the answer, it fails with the exception of the port that says that the data is unavailable. The exceptions of Resilience4j never leave the adapter.

## Consequences

- A microservice that does not answer costs each request a bounded time, and almost none once the circuit breaker is open, which also leaves it to recover.
- The patterns of an operation can change without affecting any other one.
- A microservice that is down is discovered by each operation on its own.
- While a circuit breaker is open, requests are rejected even if the microservice has already recovered.
- A request that is not waited for any more still keeps a connection open, for 10 seconds at most.
- An operation that needs to wait longer than 10 seconds has to raise the safety net too.
- Resilience4j publishes the state of each instance as metrics, tagged with its name.
- The annotations work through the Spring proxy, so a call from the same class skips them.

## Examples

### Good: The patterns chosen by the operation

```java
@Override
@CircuitBreaker(name = "find-available-products", fallbackMethod = "unavailable")
@TimeLimiter(name = "find-available-products")
public CompletableFuture<CatalogProducts> findAvailable(Set<ProductId> ids) { ... }

private CompletableFuture<CatalogProducts> unavailable(Set<ProductId> ids, TimeoutException timeout) {
    return CompletableFuture.failedFuture(new ProductCatalogUnavailableException(timeout));
}
```

### Good: The values of the operation in the configuration

```yaml
resilience4j:
  timelimiter:
    instances:
      find-available-products:
        timeout-duration: 1s
```

### Good: The safety net of the HTTP client

```yaml
spring:
  http:
    clients:
      read-timeout: 10s   # ends the requests that nobody waits for
```

### Bad: One circuit breaker for every request to a microservice

```java
class CatalogServiceClient {

    <T> T call(Function<RestClient, T> request) {
        return circuitBreaker.executeSupplier(() -> request.apply(restClient));   // the same for every use case
    }
}
```

### Bad: The time of a use case set in the HTTP client

```yaml
spring:
  http:
    clients:
      read-timeout: 1s   # what one use case needs, for every request to every microservice
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/RestProductCatalog.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/RestProductCatalog.java): the patterns and the fallback of an operation.
- [order-service/src/main/resources/application.yaml](../../../../../order-service/src/main/resources/application.yaml): their configuration.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): a slow answer, and the circuit breaker open and closed again.

## Related ADRs

- [ADR-0121: Requests to other microservices](0121-requests-to-other-microservices.md)
- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0123: Tests of the requests to other microservices](../../../testing/0123-tests-of-the-requests-to-other-microservices.md)
