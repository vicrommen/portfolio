# ADR-0118: Consumed event tests

## Status

Accepted

## Context

A request to an API and an event read from a topic are two forms of input of a use case. Both have to be covered by the safety net of the end-to-end tests ([ADR-0051](0051-end-to-end-tests.md)), but an event has no response: its result is seen only in what it leaves behind.

These tests need a broker, but only to deliver messages: they do not test a dialect, as those of a database do ([ADR-0061](0061-adapter-tests-against-real-infrastructure.md)).

## Decision

- Each processed event has an end-to-end test class of its use case, `<UseCase>EndToEndTest`. Its request is the message, sent to its topic as the producer does.
- The broker is embedded: `@EmbeddedKafka` in `AbstractEndToEndTest`, with the topics that the service reads and their dead letter queues, and the automatic creation of topics disabled. It is an exception to the containers of [ADR-0013](0013-shared-containers-for-integration-tests.md): it runs inside the JVM of the tests, and belongs to the Spring context.
- The tests send each message with `sendAndAwait`, which waits until the service commits its offset, whatever the result. They never wait for a fixed time.
- They cover every behaviour that can be observed:
  - Success: the state left, and the event published ([ADR-0084](0084-published-event-tests.md)).
  - Events that change nothing, such as a repeated one: the state is the same, nothing is published and nothing is sent to the dead letter queue.
  - Every rejection: the message in the dead letter queue as it was sent, with its reason, and the state unchanged.
- The headers are read in the same way for every event, so messages without them are tested in one class only.
- The messages are built by an object mother per event (`<Event>MessageMother`, [ADR-0020](0020-object-mothers.md)), with every header and member as the producer publishes them. Topics, headers and members are literals, never the payload record of the service: they are the contract with the producer.
- A test finds its messages in the dead letter queue by the id of its event, since the queue is shared by every test.

## Consequences

- A change in the name of the topic, the type of the event or a member that the service reads breaks a test.
- The embedded broker starts faster than a container and needs no Docker, but it is a single node: replication is not tested.
- A test with another Spring configuration starts another broker.
- The messages are written by hand: if the producer changes what it publishes, these tests do not notice.
- Retries are not covered: a test would have to wait for them.

## Examples

### Good: The message as the request, and its observable result

```java
sendAndAwait(ProductUpdatedMessageMother.withName(productId, "Backpack"));

Stock renamed = stockOf(productId);
assertStoredAsRenamed(stored, "Backpack", renamed);
assertPublishedAsRenamed(renamed, published, outboxEventReader.findByAggregateId(productId));
```

### Good: A rejected event

```java
sendAndAwait(message);

assertDeadLetter(message, "productName must not be blank", deadLettersOf(message));
```

### Bad: The use case called directly

```java
renameStockOnProductNameUpdated.rename(eventId, productId, "Backpack");   // the message is never read
```

### Bad: A fixed wait

```java
kafkaTemplate.send(message);
Thread.sleep(2000);   // slow when it is enough, and fails when it is not
```

## Real world examples

- [inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/AbstractEndToEndTest.java](../../../inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/AbstractEndToEndTest.java): the embedded broker, `sendAndAwait` and `deadLettersOf`.
- [inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/stock/RegisterStockOnProductCreatedEndToEndTest.java](../../../inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/stock/RegisterStockOnProductCreatedEndToEndTest.java): an event that creates an aggregate, and the messages that cannot be read.
- [inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/stock/RenameStockOnProductNameUpdatedEndToEndTest.java](../../../inventory-service/src/endToEndTest/java/com/vromero/portfolio/inventory_service/stock/RenameStockOnProductNameUpdatedEndToEndTest.java): an event that changes an aggregate, or leaves it unchanged.

## Related ADRs

- [ADR-0013: Shared containers for integration tests](0013-shared-containers-for-integration-tests.md)
- [ADR-0051: End-to-end tests](0051-end-to-end-tests.md)
- [ADR-0084: Published event tests](0084-published-event-tests.md)
- [ADR-0113: Event processors](../infrastructure/messaging/0113-event-processors.md)
- [ADR-0117: Dead letter queues](../infrastructure/messaging/kafka/0117-dead-letter-queues.md)
