# ADR-0044: Transactional application services

## Status

Accepted

## Context

The application layer defines the transactional boundaries ([ADR-0014](../0014-hexagonal-architecture.md)): a use case loads, changes and stores an aggregate as one unit. Only the domain layer has to be free of frameworks. Keeping the application layer framework-free too would need a separate configuration class per use case to create its bean and apply its transaction, with no benefit for a codebase that already depends on Spring in every service.

## Decision

- Each application service is a Spring `@Service`.
- Its public method is `@Transactional` (`org.springframework.transaction.annotation.Transactional`), so that everything the use case reads and writes is one transaction.
- Exception: a use case that calls another microservice ([ADR-0121](../../infrastructure/api/rest/0121-requests-to-other-microservices.md)) is not `@Transactional`. It first obtains everything it needs, waiting for the answer with no transaction open, and then opens one only to store, with `TransactionOperations` (`transaction.execute(...)`), received in the constructor. The aggregate and its event are still stored in one transaction. The call never happens inside it: a slow service would keep connections to the database busy, and could exhaust them.
- A use case that only reads, and never stores anything (for example, `GetOrder`), declares `@Transactional(readOnly = true)`. It states that the use case writes nothing, lets the transaction be routed to a read replica, and spares Hibernate from checking the loaded entities for changes when the transaction ends.
- Dependencies are received through the constructor and kept in `final` fields: the ports it uses (for example, `OrderRepository`) and the `Clock` it passes to the domain ([ADR-0032](../0032-time-in-the-domain.md)). It never uses framework repositories directly ([ADR-0041](../../infrastructure/database/0041-spring-data-repositories.md)).

## Consequences

- A use case that calls another microservice has to say where its transaction starts, and what it read before may have changed when it stores.
- A use case is a single class: no extra configuration is needed to create it or to make it transactional.
- The application layer depends on Spring, which the architecture tests allow: they only keep the domain framework-free.
- A use case cannot be reused outside a Spring context without its annotations, which is not needed in this codebase.
- A use case that starts storing something must drop `readOnly`, or its writes may be lost or rejected.

## Examples

### Good: A transactional service with its dependencies in the constructor

```java
@Service
public class RequestOrderCancellation {

    private final OrderQueryRepository orderQueryRepository;
    private final OrderRepository orderRepository;
    private final Clock clock;

    public RequestOrderCancellation(OrderQueryRepository orderQueryRepository, OrderRepository orderRepository,
            Clock clock) { ... }

    @Transactional
    public Order request(...) { ... }
}
```

### Good: The transaction opened once another microservice has answered

```java
public Order place(...) {
    OrderLines orderLines = await(productCatalog.findAvailable(requested.productIds())).toOrderLines(requested);
    Result<Order, OrderEvent> result = Order.place(customer, orderLines, shippingAddress, clock);

    return transaction.execute(status -> store(result));   // the order and its event
}
```

### Bad: Another microservice called inside the transaction

```java
@Transactional
public Order place(...) {
    await(productCatalog.findAvailable(ids));   // a connection to the database waits for the catalog
    ...
}
```

### Good: A use case that only reads, in a read-only transaction

```java
@Service
public class GetOrder {

    private final OrderQueryRepository orderQueryRepository;

    public GetOrder(OrderQueryRepository orderQueryRepository) { ... }

    @Transactional(readOnly = true)
    public Order get(UUID orderId) { ... }
}
```

### Bad: Field injection, a framework repository and no transaction

```java
@Service
public class PlaceOrder {

    @Autowired
    private OrderJpaRepository orderJpaRepository;

    public Order place(...) { ... }
}
```

### Bad: A use case that only reads, in a read-write transaction

```java
@Transactional
public Order get(UUID orderId) {
    return orderQueryRepository.findById(OrderId.of(orderId)).orElseThrow(...);
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java): a use case that calls another microservice, and opens its transaction afterwards.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java): a use case that writes.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/get/GetOrder.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/get/GetOrder.java): a use case that only reads, in a read-only transaction.

## Related ADRs

- [ADR-0014: Hexagonal architecture](../0014-hexagonal-architecture.md)
- [ADR-0032: Time in the domain](../0032-time-in-the-domain.md)
- [ADR-0035: Repositories](../0035-repositories.md)
- [ADR-0042: Application services](0042-application-services.md)
- [ADR-0041: Spring Data repositories](../../infrastructure/database/0041-spring-data-repositories.md)
- [ADR-0121: Requests to other microservices](../../infrastructure/api/rest/0121-requests-to-other-microservices.md)
