# ADR-0121: Requests to other microservices

## Status

Accepted

## Context

A use case may need data that belongs to another microservice (for example, placing an order needs the names and prices of the catalog), asked for through its REST API. If each adapter configures its own HTTP client, the address, the headers and the meaning of the failures are repeated in each call and drift apart. If the use case knows that the data comes from another microservice, or shares its classes, both have to change together.

## Decision

- The use case defines a port in terms of what it needs ([ADR-0014](../../../architecture/0014-hexagonal-architecture.md)), without any mention of HTTP or of the other microservice (for example, `ProductCatalog`). When several items are needed, the port asks for all of them at once, in a single request.
- The port is asynchronous: it returns a `CompletableFuture`, and the use case decides when to wait for it. The use case throws the failure of the future as it is, not wrapped in a `CompletionException`, so that the API answers it as any other one.
- Each microservice that is called has one client, a class named `<Microservice>Client` (for example, `CatalogServiceClient`), which holds everything common to every request to it:
  - Its address, the property `<microservice>.url` (for example, `catalog-service.url`). It has no default value, so a service without it does not start: each environment sets it.
  - What every request carries, such as the access token ([ADR-0122](../../security/oauth2/0122-access-token-forwarding.md)).
  - What its failures mean. A failure that may be gone later (no connection, a connection cut, a `5xx`) is thrown as an exception of the application that says that the data is unavailable, a subclass of `TemporarilyUnavailableException` (shared kernel) with its own code (for example, `ProductCatalogUnavailableException`), which the API answers with a `503` ([ADR-0046](0046-api-error-responses.md)). Any other one (a `4xx`, an answer that cannot be read) is a bug between both services, and is let through as an unexpected error.
- The use case validates what its caller sent before the request, and opens its transaction after it ([ADR-0044](../../../architecture/application/0044-transactional-application-services.md)).
- The port leaves out the items that the other microservice does not have. What it returns checks that none is missing (for example, `CatalogProducts.toOrderLines(requested)`), and rejects all of them at once with an exception of the domain.
- The client is built from the `RestClient.Builder` of Spring Boot, never from `RestClient.create()`, so that its requests are observed and continue the trace.
- The adapter of the port is named `Rest<Port>` (for example, `RestProductCatalog`) and only knows its own request: the path, the parameters and the answer. It runs it through the client, in a task of the executor of Spring Boot (`AsyncTaskExecutor.submitCompletable`) that keeps the context of the caller (`spring.task.execution.propagate-context: true`): its security context and its trace. It gives the path apart from the query, so that the metrics are tagged with the path and not with the values.
- How long to wait, when to stop calling and what to do instead are decided by each operation of the adapter ([ADR-0124](0124-resilience-patterns.md)), not by the client.
- The answer is read into a `record` of this service, `<Answer>Response`, with only the members that it uses, as plain Java types. It is never shared with the other microservice. It converts itself into what the port returns.
- The domain validates the converted values. A value it rejects is thrown as an unexpected error, never as the exception of the domain, which the API would answer as an invalid value sent by the client ([ADR-0046](0046-api-error-responses.md)).
- The client, the adapter and the answers live together in `<domain>/infrastructure/<what the port gives>/rest/` (for example, `order/infrastructure/catalog/rest/`).

## Consequences

- A new request to a microservice that is already called only adds its own path, parameters and answer.
- The use case does not change if the data comes from another place.
- The other microservice can add members, or change those that this service does not read, without affecting it.
- A bug between both services is not hidden as a temporary failure.
- Members that are not read still travel in the answer.

## Examples

### Good: The adapter only knows its request

```java
@Component
class RestProductCatalog implements ProductCatalog {

    @Override
    public CompletableFuture<CatalogProducts> findAvailable(Set<ProductId> ids) {
        return executor.submitCompletable(() -> request(ids).toCatalogProducts());
    }

    private AvailableProductsResponse request(Set<ProductId> ids) {
        return catalogService.call(client -> client.get()
                .uri("/api/v1/available-products", uri -> uri.queryParam("id[in]", ...).build())
                .retrieve()
                .body(AvailableProductsResponse.class));
    }
}
```

### Bad: Each adapter configures the communication

```java
RestProductCatalog(RestClient.Builder builder, @Value("${catalog-service.url}") String url) {
    this.restClient = builder.baseUrl(url).requestInterceptor(...).build();   // repeated in the next adapter
}
```

### Bad: One request per item

```java
ids.forEach(id -> client.get().uri("/api/v1/available-products?id[eq]={id}", id)...);
```

### Bad: A rejection of the domain let through

```java
ProductName.of(item.name());   // a blank name of the other service, answered to the client as its own 400
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/ProductCatalog.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/ProductCatalog.java): the port, in the use case that needs it.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/CatalogServiceClient.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/CatalogServiceClient.java): the client of a microservice, with everything common to its requests.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/RestProductCatalog.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/RestProductCatalog.java): an adapter that only knows its request.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponse.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/catalog/rest/AvailableProductsResponse.java): an answer with only what is read, which converts itself.

## Related ADRs

- [ADR-0014: Hexagonal architecture](../../../architecture/0014-hexagonal-architecture.md)
- [ADR-0044: Transactional application services](../../../architecture/application/0044-transactional-application-services.md)
- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0098: Telemetry export](../../observability/opentelemetry/0098-telemetry-export.md)
- [ADR-0114: Consumed event payloads](../../messaging/0114-consumed-event-payloads.md)
- [ADR-0122: Access token forwarding](../../security/oauth2/0122-access-token-forwarding.md)
- [ADR-0124: Resilience patterns](0124-resilience-patterns.md)
- [ADR-0123: Tests of the requests to other microservices](../../../testing/0123-tests-of-the-requests-to-other-microservices.md)
