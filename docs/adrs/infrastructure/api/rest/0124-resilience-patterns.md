# ADR-0124: Resilience patterns

## Status

Accepted

## Context

Another microservice may be slow or fail, and a request to it ([ADR-0121](0121-requests-to-other-microservices.md)) without limits makes this service slow too: with the catalog stopped, an order took more than a minute to be rejected.

What to do depends on what the answer is used for, not on the microservice that is called: a use case can wait longer than another, an old answer kept in a cache is valid for some and not for others, and how many failures are too many depends on the expected use. A configuration shared by every request to a microservice cannot fit all of them.

## Decision

- Resilience patterns are applied with the annotations of [Resilience4j](https://resilience4j.readme.io) on the method of the adapter that implements the port (for example, `RestProductCatalog.findAvailable`), never in the client shared by the requests (`CatalogServiceClient`).
- Each operation chooses the patterns that its use case needs. Every one has at least a time limit (`@TimeLimiter`) and a circuit breaker (`@CircuitBreaker`).
- An operation is made again (`@Retry`) only if its use case gains from it and repeating it has no effects, such as a query. It is made twice in total, with a short wait between both tries, and only after a temporary failure: never while the circuit breaker is open, nor after a bug.
- Each operation has its own instance of each pattern, named after it in kebab-case (for example, `find-available-products`) and configured in `application.yaml` under that name. Two operations never share an instance, even if they call the same microservice.
- The patterns keep the default order of Resilience4j: the retry is the outer one, then the circuit breaker, then the time limit. So each try has its own time limit and counts in the circuit breaker.
- The threads of Resilience4j, which make the second try, keep the security context and the trace of the caller through `CallerContextPropagator` (shared kernel, `resilience` feature, [ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)), set in `resilience4j.scheduled.executor.context-propagators`. Without it, the second try has no access token ([ADR-0122](../../security/oauth2/0122-access-token-forwarding.md)).
- The time that a use case waits is set with `@TimeLimiter`, not in the HTTP client.
- The HTTP client has a `read-timeout` of 10 seconds (`spring.http.clients.read-timeout`), common to every request, only as a safety net: `@TimeLimiter` stops the wait but not the request, which would stay open for as long as the other microservice does not answer. It is always longer than the time limit of any operation.
- The annotations are used as Resilience4j defines them, without changing what they do: `@TimeLimiter` needs an asynchronous method, so the method returns a `CompletableFuture`.
- The circuit breaker counts only the temporary failures (`record-exceptions`): the exception of the port that says that the data is unavailable, and the `TimeoutException` of the time limit. A bug between both services does not open it, since stopping the requests does not solve it.
- The fallback is a private method of the adapter for each exception it handles (`TimeoutException`, `CallNotPermittedException`), declared in the outer pattern that the operation has. In an inner one, it would replace the failure before the outer ones see it. When there is nothing to use instead of the answer, it fails with the exception of the port that says that the data is unavailable. The exceptions of Resilience4j never leave the adapter.

## Consequences

- A microservice that does not answer costs each request a bounded time, and almost none once the circuit breaker is open, which also leaves it to recover.
- A failure that is gone at once is not seen by the client, but an operation with a retry takes up to twice its time limit to fail, and sends twice the requests to a microservice in trouble until the circuit breaker opens.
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
@Retry(name = "find-available-products", fallbackMethod = "unavailable")
@CircuitBreaker(name = "find-available-products")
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

### Bad: A fallback inside the retry

```java
@Retry(name = "find-available-products")
@CircuitBreaker(name = "find-available-products", fallbackMethod = "unavailable")   // an open circuit breaker
@TimeLimiter(name = "find-available-products")                                      // looks like a failure to retry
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
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): a second try, a slow answer, and the circuit breaker open and closed again.
- [shared-kernel/src/resilience/java/com/vromero/portfolio/shared_kernel/infrastructure/resilience/CallerContextPropagator.java](../../../../../shared-kernel/src/resilience/java/com/vromero/portfolio/shared_kernel/infrastructure/resilience/CallerContextPropagator.java): the context of the caller, kept in the threads of Resilience4j.

## Related ADRs

- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0121: Requests to other microservices](0121-requests-to-other-microservices.md)
- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0122: Access token forwarding](../../security/oauth2/0122-access-token-forwarding.md)
- [ADR-0123: Tests of the requests to other microservices](../../../testing/0123-tests-of-the-requests-to-other-microservices.md)
