# ADR-0111: Transactional inbox

## Status

Accepted

## Context

Messages between services are delivered at least once: events reach the broker through the outbox ([ADR-0078](0078-transactional-outbox.md)), and when Debezium loses its position it publishes the whole outbox again ([ADR-0091](../infrastructure/messaging/debezium/0091-outbox-capture.md)). Idempotent operations ([ADR-0031](0031-idempotent-operations.md)) are not enough to discard the repeated ones: an old event that arrives again after newer ones asks for a change that the aggregate no longer has. For example, if a product was renamed from A to B, processing the event with the name A again would restore the old name.

## Decision

- A microservice that processes messages registers each one in an inbox: a table of its own database with the messages already processed, written in the same transaction as the changes made by their processing.
- The application port is `Inbox` (shared kernel, `application/inbox/`), with a single method, `register(messageId, type)`. It is a port of the application layer because the business model does not need it ([ADR-0014](0014-hexagonal-architecture.md)).
- A message is identified by its id, given by its producer (for example, the `id` header of an event, [ADR-0092](../infrastructure/messaging/debezium/0092-outbox-message-format.md)), and its type, a constant of the enum `MessageType`. The type is the kind of message (`EVENT` or `COMMAND`), not the type of the event (`product.created.v1`).
- Registering a message already processed throws a `MessageAlreadyProcessedException`, which rolls back the transaction. The transaction is rolled back even if the caller catches the exception inside it.
- `MessageAlreadyProcessedException` is not a domain exception ([ADR-0026](0026-domain-exceptions.md)): receiving a message twice breaks no business rule.
- The use case of an event registers it, in the transaction it already opens ([ADR-0044](application/0044-transactional-application-services.md)): the id of the event is its first parameter, and registering it is its first statement. A command is registered by `CommandExecutor`, also in the application layer ([ADR-0125](application/0125-command-processing.md)). Infrastructure never opens the transaction nor uses the inbox.
- The infrastructure that calls the application layer catches the exception, outside the transaction, and treats the message as consumed: it is never retried ([ADR-0113](../infrastructure/messaging/0113-event-processors.md)).
- The observation of the use cases does not count the exception as an error ([ADR-0099](../infrastructure/observability/opentelemetry/0099-use-case-observations.md)).
- The inbox never opens a transaction of its own (`@Transactional(propagation = MANDATORY)`): registering a message outside the transaction that processes it fails.
- A message is registered before its changes are made, so that a repeated one is rejected without doing the work first.
- The messages of the inbox are never deleted: the rows of the outbox are not either, so any of them can be published again.
- How the messages are stored is defined in [ADR-0112](../infrastructure/database/0112-inbox-table.md).

## Consequences

- A message changes the database once, however many times it is delivered.
- A message whose processing fails is not registered, so it can be retried.
- A repeated message cannot go unnoticed: a caller that forgets to handle it gets an error, never changes applied twice.
- An expected situation is reported with an exception, which every consumer has to tell from a real failure.
- Only the changes of the database are protected: a call to another system made while the message is processed is not undone.
- A microservice processes each message once, so everything it does with a message happens in the same transaction.
- The inbox does not order the messages: one that arrives before another it depends on is not detected.
- Every use case that processes events repeats the registration, and cannot be called without the id of an event.
- The inbox grows with every message, without limit.

## Examples

### Good: The message registered by the use case, in the transaction of its changes

```java
@Transactional
public Stock rename(UUID eventId, UUID productId, String productName) {
    inbox.register(eventId, MessageType.EVENT);   // rejected if it was already processed
    // the changes of the message
}
```

### Good: The repeated message discarded outside the transaction

```java
try {
    processor.process(event);   // calls the use case, which opens the transaction
}
catch (MessageAlreadyProcessedException repeated) {
    // already rolled back: the message is consumed, not retried
}
```

### Bad: A result that the caller can ignore

```java
inbox.register(messageId, MessageType.EVENT);   // returns false for a repeated message: nobody checks it, and it is applied twice
```

### Bad: The message registered in a transaction of its own

```java
transaction.executeWithoutResult(status -> inbox.register(messageId, MessageType.EVENT));
transaction.executeWithoutResult(status -> process(message));   // if it fails, the message is lost: its retry is rejected
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/application/inbox/Inbox.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/application/inbox/Inbox.java): the application port.
- [shared-kernel/src/inbox/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlInbox.java](../../../shared-kernel/src/inbox/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlInbox.java): the adapter, which requires a transaction and rejects repeated messages.
- [shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlInboxIntegrationTest.java](../../../shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/postgresql/PostgreSqlInboxIntegrationTest.java): the changes of a repeated message rolled back, also when its rejection is ignored.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/application/rename/RenameStockOnProductNameUpdated.java](../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/application/rename/RenameStockOnProductNameUpdated.java): a use case that registers its event.

## Related ADRs

- [ADR-0014: Hexagonal architecture](0014-hexagonal-architecture.md)
- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0031: Idempotent operations](0031-idempotent-operations.md)
- [ADR-0078: Transactional outbox](0078-transactional-outbox.md)
- [ADR-0091: Outbox capture](../infrastructure/messaging/debezium/0091-outbox-capture.md)
- [ADR-0092: Outbox message format](../infrastructure/messaging/debezium/0092-outbox-message-format.md)
- [ADR-0112: Inbox table](../infrastructure/database/0112-inbox-table.md)
- [ADR-0113: Event processors](../infrastructure/messaging/0113-event-processors.md)
