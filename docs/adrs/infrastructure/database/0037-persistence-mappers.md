# ADR-0037: Persistence mappers

## Status

Accepted

## Context

Aggregates are immutable records built from value objects and free of frameworks ([ADR-0014](../../architecture/0014-hexagonal-architecture.md), [ADR-0028](../../architecture/0028-immutable-aggregates.md)), while JPA needs mutable classes with annotations. Using the aggregate as a JPA entity would bring the framework into the domain, so each adapter needs its own entity and a translation in both directions. That translation is where data can be lost or corrupted, and it should be testable without a database.

## Decision

- Each aggregate has a persistence entity, `<Aggregate>Entity`, in the package of its adapter (`infrastructure/persistence/<technology>/`). JPA annotations appear only there. The entity is mutable, as JPA requires, has no logic and never leaves the adapter: it is package-private, so only the classes of that package (the mapper, the adapters, the Spring Data repository of [ADR-0041](0041-spring-data-repositories.md) and their tests) can use it.
- Exception: the entity of the outbox (`OutboxEventEntity`, shared kernel) is not the persistence form of an aggregate, but a row that the mappers of the events of each microservice build ([ADR-0081](../messaging/0081-outbox-event-mappers.md)), so it is public. It still has no logic, and its repository is package-private ([ADR-0080](0080-outbox-table.md)).
- Each aggregate has a mapper, `<Aggregate>Mapper`, in the same package: a `final` class without state, with two static methods, `toEntity(Aggregate)` and `toDomain(Entity)`. It is written by hand, without mapping libraries.
- `toDomain` rebuilds the aggregate with its canonical constructor and the factory methods of its value objects, so every invariant is validated when it is loaded and corrupt data fails instead of entering the domain.
- The version of the aggregate ([ADR-0036](../../architecture/0036-optimistic-locking.md)) is a `@Version Long` in the entity. The version is mapped as is, in both directions: an aggregate that has never been stored has no version, and its entity has `null`, which Spring Data treats as a new entity (`persist` instead of `merge`). A primitive version is not used: Spring Data would then decide by the id, which the domain always generates, and `merge` would silently insert an aggregate that is not stored instead of failing with a conflict.
- Each mapper has a unit test, `<Aggregate>MapperTest` in `src/test` ([ADR-0022](../../testing/0022-separate-test-suites.md)), built with object mothers and custom assertions ([ADR-0020](../../testing/0020-object-mothers.md), [ADR-0021](../../testing/0021-custom-assertions.md)). It covers at least:
  - The round trip (aggregate to entity and back), compared part by part, since aggregates are equal by id.
  - Optional parts that are absent.
  - A missing version mapped to `null`, and a stored version kept.
  - Invalid stored data that is rejected when loaded.

## Consequences

- The domain stays free of persistence annotations.
- The mapping is explicit and is tested without Docker.
- Loading an aggregate also validates it, which is negligible for aggregates of this size.
- There is more code than with a mapping library.

## Examples

### Good: Static mapper that rebuilds the aggregate through its constructor

```java
final class OrderMapper {

    private OrderMapper() {
    }

    static OrderEntity toEntity(Order order) {
        return new OrderEntity(order.id().value(), /* ... */, valueOrNull(order.version()));
    }

    static Order toDomain(OrderEntity entity) {
        return new Order(OrderId.of(entity.getId()), /* ... */,
                CreatedAt.restore(entity.getCreatedAt()), /* ... */, mapOrNull(entity.getVersion(), Version::of));
    }
}
```

### Bad: The aggregate is the JPA entity

```java
// order/domain
@Entity
public record Order(@Id OrderId id, /* ... */) {
}
```

### Bad: Primitive version

```java
@Version
private long version; // a new aggregate is merged by id, and a missing one is inserted instead of failing
```

### Bad: Mapper as a bean with logic

```java
@Component
class OrderMapper {
    private final ProductCatalog catalog;

    Order toDomain(OrderEntity entity) {
        // recalculates prices from the catalog: business logic in the mapper
    }
}
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapper.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapper.java): static mapper that rebuilds the order through its constructor and maps the missing version of a new order to `null`.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEntity.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEntity.java): entity with a `Long` version and a JSON column.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapperTest.java](../../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapperTest.java): round trip, missing optional parts, versions and invalid stored data.

## Related ADRs

- [ADR-0014: Hexagonal architecture](../../architecture/0014-hexagonal-architecture.md)
- [ADR-0028: Immutable aggregates](../../architecture/0028-immutable-aggregates.md)
- [ADR-0032: Time in the domain](../../architecture/0032-time-in-the-domain.md)
- [ADR-0035: Repositories](../../architecture/0035-repositories.md)
- [ADR-0036: Optimistic locking](../../architecture/0036-optimistic-locking.md)
- [ADR-0041: Spring Data repositories](0041-spring-data-repositories.md)
- [ADR-0022: Separate test suites](../../testing/0022-separate-test-suites.md)
- [ADR-0080: Outbox table](0080-outbox-table.md)
- [ADR-0081: Outbox event mappers](../messaging/0081-outbox-event-mappers.md)
