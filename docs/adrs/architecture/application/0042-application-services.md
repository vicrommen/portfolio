# ADR-0042: Application services

## Status

Accepted

## Context

The application layer holds the use cases ([ADR-0014](../0014-hexagonal-architecture.md)). Without a convention, use cases tend to be grouped in generic classes (`OrderService`) that grow with every new operation, mix unrelated dependencies, and are named after technical roles (`Service`, `UseCase`, `Handler`) rather than after what they do. The classes a use case needs (for example, the records it receives) end up scattered in shared folders.

## Decision

- Each use case is one application service: a class named after the use case, as a verb phrase in the imperative, without technical prefixes or suffixes (for example, `PlaceOrder`, not `PlaceOrderService`, `PlaceOrderUseCase` or `PlaceOrderHandler`).
- A use case that runs because of an event of another service adds the event to its name, `<UseCase>On<Event>` (for example, `RegisterStockOnProductCreated`). Its method and its folder are named as those of any other (`register(...)`, `application/register/`), and the method receives the id of the event first, to register it in the inbox ([ADR-0111](../0111-transactional-inbox.md)).
- A use case that runs because of a command of another service is named like any other, since the command already names the use case that it asks for (for example, `ReserveStock`). It does not receive the id of the command: the inbox is not its concern ([ADR-0125](0125-command-processing.md)).
- It has a single public method, named after the verb of the use case (for example, `PlaceOrder.place(...)`), so that the call reads as the business action.
- Each use case lives in its own folder inside the application layer, named after its verb: `application/<use-case>/` (for example, `application/place/`). When the verb alone is not clear, the folder takes the verb and its object without the aggregate, in lowercase and without separators, like any Java package (for example, `RequestOrderCancellation` lives in `application/requestcancellation/`). Every class that belongs only to that use case (for example, the records it receives, [ADR-0043](0043-application-service-input-and-output.md)) lives in the same folder.
- Application services only orchestrate: they build the value objects from their input, call the aggregate, and store it through the domain ports. Business rules stay in the domain.
- A use case that changes an aggregate loads it with the query repository ([ADR-0035](../0035-repositories.md)), runs the operation and, only if the result is `changed` ([ADR-0029](../0029-operation-results.md)), saves it with the write repository, going on with the aggregate that `save` returns, and then publishes the event of the result through the outbox ([ADR-0078](../0078-transactional-outbox.md)). An unchanged result is neither saved nor published.

## Consequences

- The application folder lists the use cases of the domain at a glance.
- Each use case declares only the dependencies it needs, and a new use case never changes an existing one.
- Classes that belong to a use case can be package-private, visible only to it.
- There are more, smaller classes than with one service per aggregate.
- The name of a use case tells whether someone asks for it or it reacts to an event.

## Examples

### Good: One class and one folder per use case

```text
order/application/
    place/
        PlaceOrder.java     public UUID place(...)
        Line.java
```

```java
UUID orderId = placeOrder.place(customerId, lines, line1, line2, city, region, postalCode, country);
```

### Good: A use case that reacts to an event

```java
registerStockOnProductCreated.register(eventId, productId, productName);
```

### Bad: A generic service, named after its technical role

```java
@Service
public class OrderService {        // grows with every use case

    public UUID placeOrder(...) { ... }
    public void confirmOrder(...) { ... }
    public void cancelOrder(...) { ... }
}
```

### Bad: Folders by kind of class

```text
order/application/
    services/
        PlaceOrderService.java
    commands/
        PlaceOrderLine.java
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java): the use case, with a single public method named after its verb.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place): the folder of the use case, with the record it receives.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java): a use case whose verb has an object, in a folder named after the whole phrase, that saves and publishes only when the order changed.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/application/register/RegisterStockOnProductCreated.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/application/register/RegisterStockOnProductCreated.java): a use case that reacts to an event.

## Related ADRs

- [ADR-0014: Hexagonal architecture](../0014-hexagonal-architecture.md)
- [ADR-0015: Package by domain, then by layer](../0015-package-by-domain-then-layer.md)
- [ADR-0043: Application service input and output](0043-application-service-input-and-output.md)
- [ADR-0044: Transactional application services](0044-transactional-application-services.md)
- [ADR-0045: Application service tests](../../testing/0045-application-service-tests.md)
- [ADR-0035: Repositories](../0035-repositories.md)
- [ADR-0029: Operation results](../0029-operation-results.md)
- [ADR-0078: Transactional outbox](../0078-transactional-outbox.md)
- [ADR-0111: Transactional inbox](../0111-transactional-inbox.md)
- [ADR-0113: Event processors](../../infrastructure/messaging/0113-event-processors.md)
- [ADR-0068: REST adapter packages](../../infrastructure/api/rest/0068-rest-adapter-packages.md)
- [ADR-0069: One controller per use case](../../infrastructure/api/rest/0069-one-controller-per-use-case.md)
