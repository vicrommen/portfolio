# ADR-0037: Persistence mappers

## Status

Accepted

## Context

Aggregates are immutable records built from value objects and free of frameworks ([ADR-0014](../../architecture/0014-hexagonal-architecture.md), [ADR-0028](../../architecture/0028-immutable-aggregates.md)), while JPA needs mutable classes with annotations. Using the aggregate as a JPA entity would bring the framework into the domain, so each adapter needs its own entity and a translation in both directions. That translation is where data can be lost or corrupted, and it should be testable without a database.

## Decision

- Each aggregate has a persistence entity, `<Aggregate>Entity`, in the package of its adapter (`infrastructure/persistence/<technology>/`). JPA annotations appear only there. The entity is mutable, as JPA requires, has no logic and never leaves the adapter.
- Each aggregate has a mapper, `<Aggregate>Mapper`, in the same package: a `final` class without state, with two static methods, `toEntity(Aggregate)` and `toDomain(Entity)`. It is written by hand, without mapping libraries.
- `toDomain` rebuilds the aggregate with its canonical constructor and the factory methods of its value objects, so every invariant is validated when it is loaded and corrupt data fails instead of entering the domain. When a value object needs the current moment to be rebuilt (for example, `CreatedAt.of(value, clock)`), `toDomain` receives the `Clock` as its last parameter ([ADR-0032](../../architecture/0032-time-in-the-domain.md)), and the adapter gets it from the `Clock` bean.
- The version of the aggregate ([ADR-0036](../../architecture/0036-optimistic-locking.md)) is a `@Version Long` in the entity. `Version.initial()` is mapped to `null`, which Spring Data treats as a new entity (`persist` instead of `merge`); any other version is mapped as is, in both directions. A primitive version is not used: Spring Data would then decide by the id, which the domain always generates, and `merge` would silently insert an aggregate that is not stored instead of failing with a conflict.
- Each mapper has a unit test, `<Aggregate>MapperTest` in `src/test` ([ADR-0022](../../testing/0022-separate-test-suites.md)), built with object mothers and custom assertions ([ADR-0020](../../testing/0020-object-mothers.md), [ADR-0021](../../testing/0021-custom-assertions.md)). It covers at least:
  - The round trip (aggregate to entity and back), compared part by part, since aggregates are equal by id.
  - Optional parts that are absent.
  - The initial version mapped to `null`, and a stored version kept.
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
        Long version = order.version().equals(Version.initial()) ? null : order.version().value();
        return new OrderEntity(order.id().value(), /* ... */, version);
    }

    static Order toDomain(OrderEntity entity, Clock clock) {
        return new Order(OrderId.of(entity.getId()), /* ... */,
                CreatedAt.of(entity.getCreatedAt(), clock), /* ... */, Version.of(entity.getVersion()));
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

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapper.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapper.java): static mapper that rebuilds the order through its constructor and maps the initial version to `null`.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEntity.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderEntity.java): entity with a `Long` version and a JSON column.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapperTest.java](../../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderMapperTest.java): round trip, missing optional parts, versions and invalid stored data.

## Related ADRs

- [ADR-0014: Hexagonal architecture](../../architecture/0014-hexagonal-architecture.md)
- [ADR-0028: Immutable aggregates](../../architecture/0028-immutable-aggregates.md)
- [ADR-0032: Time in the domain](../../architecture/0032-time-in-the-domain.md)
- [ADR-0035: Repositories](../../architecture/0035-repositories.md)
- [ADR-0036: Optimistic locking](../../architecture/0036-optimistic-locking.md)
- [ADR-0022: Separate test suites](../../testing/0022-separate-test-suites.md)
