# ADR-0113: Event processors

## Status

Accepted

## Context

A topic carries every event of an aggregate ([ADR-0086](kafka/0086-topic-naming.md)), in several types and versions ([ADR-0082](0082-integration-event-types.md)), and a consumer is usually interested in a few of them. If the listener of the topic decided what to do with each one, it would grow with every event and mix reading messages with calling use cases.

## Decision

- Each topic has one listener. It only finds out who processes each message, by its `eventType` header ([ADR-0092](debezium/0092-outbox-message-format.md)), and never reads the payload itself.
- Each version of an event has its own processor: a Spring bean that implements `EventProcessor<E>`, with the name of its event (`eventName()`), the class of its payload (`payloadType()`) and `process(Event<E>)`. The name is a literal, version included.
- The processors are collected by the name of their event when the application starts. Two processors of the same event stop it from starting.
- An event without a processor is ignored, with a log line at `DEBUG`: other services publish events that this one does not need.
- `EventParser` turns the message into an `Event<E>`, with the id of the event and its payload. A message that it cannot read is rejected with an `UnreadableEventException`.
- A processor only translates the event into a call to one application service, with scalars ([ADR-0043](../../architecture/application/0043-application-service-input-and-output.md)). It may decide not to call it when the event has nothing for this service. It has no transaction and does not use the inbox: both belong to the use case, which receives the id of the event ([ADR-0111](../../architecture/0111-transactional-inbox.md)).
- The listener catches `MessageAlreadyProcessedException`, outside the transaction of the use case, and logs it at `DEBUG`: the event is consumed.
- The classes live in `infrastructure/messaging/kafka/event/` of their domain. Each version of an event has its own package, `<event>/v<version>/`, with its processor and its payload (for example, `event/productcreated/v1/`).

## Consequences

- A new event, or a new version, is processed by adding a package, without changing any class that exists.
- Two versions of an event can be processed at the same time while its producer moves from one to the other.
- An event whose name is misspelt in its processor is ignored without an error: only its end-to-end test detects it ([ADR-0118](../../testing/0118-consumed-event-tests.md)).
- Each use case that processes events repeats the registration in the inbox.

## Examples

### Good: A processor that only calls its use case

```java
@Component
class ProductCreatedProcessor implements EventProcessor<ProductCreatedPayload> {

    public String eventName() {
        return "product.created.v1";
    }

    public Class<ProductCreatedPayload> payloadType() {
        return ProductCreatedPayload.class;
    }

    public void process(Event<ProductCreatedPayload> event) {
        ProductCreatedPayload payload = event.payload();
        registerStockOnProductCreated.register(event.id(), payload.productId(), payload.name());
    }
}
```

### Bad: A listener that knows every event

```java
@KafkaListener(topics = "catalog-service.product.events")
void listen(ConsumerRecord<String, String> message) {
    switch (eventType(message)) {   // grows with every event and version
        case "product.created.v1" -> registerStock.register(...);
        case "product.updated.v1" -> renameStock.rename(...);
    }
}
```

### Bad: The transaction and the inbox in the processor

```java
@Transactional
public void process(Event<ProductCreatedPayload> event) {
    inbox.register(event.id(), MessageType.EVENT);   // the use case is not safe without this adapter
    registerStock.register(...);
}
```

## Real world examples

- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/ProductEventsListener.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/ProductEventsListener.java): the listener of a topic.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/EventProcessors.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/EventProcessors.java): the processors, by the name of their event.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productcreated/v1/ProductCreatedProcessor.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productcreated/v1/ProductCreatedProcessor.java): a processor that always calls its use case.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productupdated/v1/ProductUpdatedProcessor.java](../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/stock/infrastructure/messaging/kafka/event/productupdated/v1/ProductUpdatedProcessor.java): a processor that calls it only if the name changed.

## Related ADRs

- [ADR-0082: Integration event types](0082-integration-event-types.md)
- [ADR-0111: Transactional inbox](../../architecture/0111-transactional-inbox.md)
- [ADR-0114: Consumed event payloads](0114-consumed-event-payloads.md)
- [ADR-0116: Failed events](kafka/0116-failed-events.md)
