# ADR-0116: Failed events

## Status

Accepted

## Context

The events of a partition are processed in order, so one that fails holds the ones behind it. Retrying it forever stops the partition when it can never succeed, and skipping it loses a valid event when the failure was temporary. By default, Spring Kafka retries it nine times without waiting and then skips it, with only a log line.

An event also differs from a request in its version conflicts ([ADR-0036](../../../architecture/0036-optimistic-locking.md)). A client decides on the state it read, so only it knows whether its change still makes sense. An event tells a fact that is true whatever the state of the aggregate, and nobody waits for an answer.

## Decision

- What happens to a failed event depends on whether trying again can help:

| Failure | Retries | Then |
|---------|---------|------|
| It will always fail: the message cannot be read (`UnreadableEventException`), it cannot be processed as a command (`UnprocessableCommandException`), or the domain rejects it (`DomainException`) | None | Dead letter queue |
| Temporary: the database is not available, or another transaction got in the way, such as a version conflict | Without limit, waiting from 1 second, doubled each time, up to 1 minute | Processed when it succeeds |
| Any other, such as an error of the code | 5, after 1, 2, 4, 8 and 16 seconds | Dead letter queue |

- The same rules apply to the commands ([ADR-0126](../0126-command-bindings.md)).
- A repeated message is not a failure, nor is a rejected command: they never reach the error handler ([ADR-0113](../0113-event-processors.md), [ADR-0125](../../../architecture/application/0125-command-processing.md)).
- A retry runs the whole use case again, in a new transaction, so it loads the current state of the aggregate. Neither the use case nor the processor retries anything.
- The rules are written once for every microservice, in the error handler of the `spring` feature of the shared kernel (`MessageErrorHandlerAutoConfiguration`, [ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)), which Spring Boot applies to every listener. A listener declares no rules of its own.
- The exceptions of the messages that will always fail extend `UnprocessableMessageException`, of the same feature, so the error handler does not know each of them.
- Dead letter queues are defined in [ADR-0117](0117-dead-letter-queues.md).

## Consequences

- A malformed event never stops its partition, and an error of the code stops it for about half a minute.
- An outage of the database sends no valid event to the dead letter queue: the events wait for it.
- A change that conflicts with another one is applied on the new state, instead of being lost.
- The wait stops the thread of the consumer, so it also delays the other partitions that it reads.
- An event sent to the dead letter queue loses its turn: the following ones of its aggregate are processed without it, and may fail because of it.
- A failure classified as temporary by mistake holds its partition until someone notices.

## Examples

### Good: The rules in the error handler

```java
DefaultErrorHandler errorHandler = new DefaultErrorHandler(deadLetterQueue, aFewTimes);
errorHandler.setBackOffFunction((message, exception) -> isTemporary(exception) ? untilProcessed : aFewTimes);
errorHandler.addNotRetryableExceptions(UnprocessableMessageException.class, DomainException.class);
```

### Bad: A failure swallowed by the listener

```java
try {
    processor.process(event);
}
catch (RuntimeException failure) {
    log.warn("Event {} failed", event.id());   // consumed: the event is lost
}
```

### Bad: Every failure sent to the dead letter queue

```java
new DefaultErrorHandler(deadLetterQueue, new FixedBackOff(0, 0));   // a restart of the database empties the topic into it
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/messaging/kafka/MessageErrorHandlerAutoConfiguration.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/messaging/kafka/MessageErrorHandlerAutoConfiguration.java): the rules of every microservice.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/EventParser.java](../../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/EventParser.java): the messages that cannot be read.

## Related ADRs

- [ADR-0026: Domain exceptions](../../../architecture/0026-domain-exceptions.md)
- [ADR-0036: Optimistic locking](../../../architecture/0036-optimistic-locking.md)
- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0111: Transactional inbox](../../../architecture/0111-transactional-inbox.md)
- [ADR-0113: Event processors](../0113-event-processors.md)
- [ADR-0117: Dead letter queues](0117-dead-letter-queues.md)
