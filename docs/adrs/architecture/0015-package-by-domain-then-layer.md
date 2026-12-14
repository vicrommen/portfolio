# ADR-0015: Package by domain, then by layer

## Status

Accepted

## Context

A microservice's source tree can be organized by technical layer first (`domain/`, `application/`, `infrastructure/` at the top) or by business domain first. Organizing by layer first scatters the code of a single business concept across distinct top-level folders and hides what the microservice is about.

## Decision

- The first level of folders under a microservice's base package expresses the business domains, not the code structure (for example, `order/`).
- Inside each domain folder, the second level contains the hexagonal architecture layers defined in [ADR-0014](0014-hexagonal-architecture.md): `domain/`, `application/` and `infrastructure/`.
- The application entry point (for example, `OrderServiceApplication`) stays in the base package, so that component scanning covers every domain.
- Each layer package has a `package-info.java` describing its responsibility.
- When a `domain/` package grows hard to scan, it is split into subpackages by business concept (for example, `address/` or `line/`), never by kind of class (`values/`, `errors/`, `aggregates/`, `repositories/`). The same reasoning that puts domains before layers applies inside the layer: classes that change together stay together.
  - A concept subpackage holds the value objects of that concept and the exceptions they raise.
  - The `domain/` package itself keeps only the aggregate root, the identifiers it holds, its repositories and the exceptions of the rules that span several of its parts (for example, a total that must match the lines). Every other value object of the aggregate lives in a concept subpackage, even a small one, so the identifiers are the only value objects next to the root.
  - The domain events of the aggregate and their sealed interface live in an `event/` subpackage ([ADR-0030](0030-domain-events.md)). It is the one subpackage named after a kind of class, because the events are a concept of their own: the history of the aggregate, consumed as a whole through their sealed interface. A sealed interface and the classes it permits must share a package, so they move together.
  - Each concept subpackage has its own `package-info.java`.

## Consequences

- The top-level folders show what the microservice does at a glance.
- All the code of a domain lives together, which makes it easy to find, change or extract into another microservice.
- Each domain repeats the same three layer folders.
- Inside a large domain layer, the subpackages name the parts of the business model, and each value object sits next to the exceptions it raises.
- Classes in a subpackage that the aggregate uses must be `public`, so splitting a package has a cost in visibility. Split only when the concept is cohesive and used through its public API.
- The factories of the events are public, so the compiler no longer stops other classes from creating events; an architecture rule does instead ([ADR-0030](0030-domain-events.md)).

## Examples

### Good: Domain first, layers inside

```text
com/vromero/portfolio/order_service/
    OrderServiceApplication.java
    order/
        domain/
        application/
        infrastructure/
```

### Bad: Layers first, domains scattered

```text
com/vromero/portfolio/order_service/
    domain/
        order/
    application/
        order/
    infrastructure/
        order/
```

### Good: Domain layer split by business concept

```text
order/domain/
    Order.java                  aggregate root
    OrderId.java, CustomerId.java
    OrderRepository.java, OrderQueryRepository.java
    OrderTotalMismatchException.java      rule across lines and total
    address/
        Address.java, PostalCode.java, ShippingCountry.java, ...
        InvalidPostalCodeException.java, UnsupportedCountryException.java
    line/
        OrderLine.java, OrderLines.java, Price.java, Quantity.java, Total.java, ...
        ConflictingOrderLinesException.java
    status/
        OrderStatus.java, CancellationReason.java, RejectionReason.java
        OrderStatusNotAllowedException.java
    timestamp/
        CreatedAt.java, UpdatedAt.java, UpdatedBeforeCreatedException.java
    event/
        OrderEvent.java, OrderPlaced.java, OrderCancelled.java, ...    created only by Order
```

### Bad: Domain layer split by kind of class

```text
order/domain/
    aggregates/
        Order.java
    values/
        address/
            PostalCode.java
    errors/
        InvalidPostalCodeException.java    far from the value it guards
    repositories/
        OrderRepository.java
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain): aggregate root and ports, with the `address/`, `line/`, `status/`, `timestamp/` and `event/` subpackages.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain): the same split applied to the shared kernel, one subpackage per building block ([ADR-0017](0017-shared-kernel.md)).

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0030: Domain events](0030-domain-events.md)
- [ADR-0068: REST adapter packages](../infrastructure/api/rest/0068-rest-adapter-packages.md)
