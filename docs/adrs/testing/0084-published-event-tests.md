# ADR-0084: Published event tests

## Status

Accepted

## Context

The events a microservice publishes through its outbox ([ADR-0078](../architecture/0078-transactional-outbox.md)) are behaviour that other services rely on, as much as its API. Each event is translated by its own mapper ([ADR-0081](../infrastructure/messaging/0081-outbox-event-mappers.md)), so the compiler no longer checks that every event has one, and the application never reads the outbox, so it has no read port that a test could use ([ADR-0051](0051-end-to-end-tests.md)).

## Decision

- Each mapper has a unit test, `<Mapper>Test` in `src/test`, like a persistence mapper ([ADR-0037](../infrastructure/database/0037-persistence-mappers.md)): it gets the event from the operation of the aggregate that emits it, translates it, and checks the row against the resulting aggregate. It covers the optional parts that are missing, when the event has any.
- An integration test of each aggregate, `<Aggregate>OutboxEventMappersIntegrationTest`, reads the events permitted by its sealed event interface and the mappers registered in the Spring context, and checks that each event has exactly one mapper.
- End-to-end tests check the events a use case publishes, as part of the state it leaves:
  - Success: the events of the aggregate before the request are read, and exactly one event is added, with its complete row (type, aggregate, moment and payload).
  - An operation that leaves the aggregate unchanged: no event is added (`OutboxEventAssertions.assertNothingPublished`).
- They read the outbox with `OutboxEventReader` (shared kernel test fixtures): a bean of the tests only, registered with `@Import` in `AbstractEndToEndTest`, that uses the package-private repository of the outbox from its own package. It is an exception to the `utils/` folders of the fixtures ([ADR-0020](0020-object-mothers.md), [ADR-0021](0021-custom-assertions.md)), since it must live in that package.
- The expected rows are checked with the assertions of the events of the aggregate (`<Aggregate>OutboxEventAssertions`), shared by the unit and end-to-end tests. Types, members and values are literals; payloads are compared as JSON, not as text, since the database orders the members of a `JSONB` value.
- The publisher of the shared kernel is tested against PostgreSQL in the integration suite of the shared kernel ([ADR-0061](0061-adapter-tests-against-real-infrastructure.md)), with sample events and mappers, and so are the decorator that notifies the observers and each observer of the shared kernel ([ADR-0078](../architecture/0078-transactional-outbox.md)): an observer is notified of each event stored, never of a rejected one, and an observer that waits for the transaction does nothing when it is rolled back.

## Consequences

- A missing mapper, a changed type or a missing member of a payload breaks a test before any consumer notices.
- The contract of each event is written once, in its assertions, and both suites check it.
- Tests read the outbox through a class that the application does not have.

## Examples

### Good: The event added by a use case, checked after its request

```java
List<OutboxEventEntity> events = outboxEventReader.findByAggregateId(id);

OrderResponse response = change(id, "\"0\"", request)...;

Order stored = orderQueryRepository.findById(OrderId.of(id)).orElseThrow();
assertPublishedAsShippingAddressChanged(stored, events, outboxEventReader.findByAggregateId(id));
```

### Good: No event when the aggregate is unchanged

```java
assertNothingPublished(events, outboxEventReader.findByAggregateId(id));
```

### Bad: The payload compared as text

```java
assertThat(event.getPayload()).isEqualTo("{\"orderId\": \"...\", \"occurredAt\": \"...\"}");   // the database reorders the members
```

### Bad: A list of mappers written in the test

```java
List<OutboxEventMapper<?>> mappers = List.of(new OrderPlacedOutboxEventMapper(json), ...);   // misses the mapper that was forgotten
```

## Real world examples

- [order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/ShippingAddressChangedOutboxEventMapperTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/ShippingAddressChangedOutboxEventMapperTest.java): a mapper test with missing optional parts.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderOutboxEventMappersIntegrationTest.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/OrderOutboxEventMappersIntegrationTest.java): every event of the aggregate has one mapper.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/ChangeShippingAddressEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/ChangeShippingAddressEndToEndTest.java): the event added, and none when unchanged.
- [shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlOutboxPublisherIntegrationTest.java](../../../shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlOutboxPublisherIntegrationTest.java): the publisher against PostgreSQL.
- [shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/ObservedOutboxPublisherIntegrationTest.java](../../../shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/ObservedOutboxPublisherIntegrationTest.java): the observers notified, and not of a rejected event.
- [shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/MicrometerPublishedEventCounterIntegrationTest.java](../../../shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/MicrometerPublishedEventCounterIntegrationTest.java): an observer that counts only committed events.

## Related ADRs

- [ADR-0020: Object mothers](0020-object-mothers.md)
- [ADR-0021: Custom assertions](0021-custom-assertions.md)
- [ADR-0037: Persistence mappers](../infrastructure/database/0037-persistence-mappers.md)
- [ADR-0051: End-to-end tests](0051-end-to-end-tests.md)
- [ADR-0061: Adapter tests against real infrastructure](0061-adapter-tests-against-real-infrastructure.md)
- [ADR-0078: Transactional outbox](../architecture/0078-transactional-outbox.md)
- [ADR-0081: Outbox event mappers](../infrastructure/messaging/0081-outbox-event-mappers.md)
