# ADR-0014: Hexagonal architecture

## Status

Accepted

## Context

Business logic that depends directly on frameworks, databases or transport protocols is hard to test and hard to change. The microservices need a structure that keeps the business rules isolated from technical details, so that infrastructure can be replaced or tested independently.

## Decision

Each domain of a microservice is organized in three layers:

- `domain`: the business model and rules (aggregates, entities, value objects, domain events) and the ports the domain needs from the outside, such as repository interfaces. It does not depend on any other layer or on any framework.
- `application`: the use cases. It orchestrates the domain model to fulfil a request and defines transactional boundaries. It depends only on `domain`.
- `infrastructure`: the adapters that connect the application to the outside world, such as REST controllers, persistence implementations of the domain ports, messaging and framework configuration. It depends on `application` and `domain`.

Dependencies always point inwards: `infrastructure` -> `application` -> `domain`. An inner layer never depends on an outer one.

## Consequences

- Business rules can be unit tested without frameworks, databases or containers.
- Infrastructure (database, web framework, broker) can change without modifying the domain.
- The responsibility of each class is clear from its layer.
- Mapping between domain objects and infrastructure representations (for example, persistence entities or DTOs) adds some code.

## Examples

### Good: Domain defines the port, infrastructure implements it

```java
// order/domain
public interface OrderRepository {
    void save(Order order);
}

// order/infrastructure
class PostgresOrderRepository implements OrderRepository {
    // ...
}
```

### Bad: Domain depends on infrastructure

```java
// order/domain
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order)
- [order-service/src/architectureTest/java/com/vromero/portfolio/order_service/HexagonalArchTest.java](../../../order-service/src/architectureTest/java/com/vromero/portfolio/order_service/HexagonalArchTest.java): enforces these rules.

## Related ADRs

- [ADR-0015: Package by domain, then by layer](0015-package-by-domain-then-layer.md)
- [ADR-0019: Architecture tests](../testing/0019-architecture-tests.md)
