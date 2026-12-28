# ADR-0101: Use case logs

## Status

Accepted

## Context

Whoever supports the microservice needs to know what each use case did with an aggregate: that an order was placed, that its address changed. Traces show it only for the requests they sample, and do not carry the ids of the aggregates, so they cannot be searched by them. Logs are kept for every request, and are exported with the trace of the request ([ADR-0102](../../infrastructure/observability/opentelemetry/0102-opentelemetry-logback-appender.md)). They must not hold personal data, nor repeat the errors that are already logged by the API ([ADR-0064](../../infrastructure/api/rest/0064-error-ids-and-logging.md)) or by the error handler of the events ([ADR-0117](../../infrastructure/messaging/kafka/0117-dead-letter-queues.md)).

## Decision

- Each application service ([ADR-0042](0042-application-services.md)) logs its outcome with a logger of SLF4J of its own class, one line per outcome, written in the service itself.
- `INFO` when the use case changes an aggregate: the ids of the aggregate and the ones related to it, and the resulting status or version (for example, `Order {} placed by customer {} with {} lines`).
- `DEBUG` when it changes nothing: a repeated operation that leaves the aggregate unchanged ([ADR-0031](../0031-idempotent-operations.md)), and every read.
- Never personal data or free text written by a customer (for example, an address or a cancellation reason): only ids, statuses, versions, counts, and criteria whose fields hold no personal data.
- Placeholders of SLF4J (`{}`), never concatenation.
- Errors are not logged by the use case: whoever calls it does. The API logs every error it answers, with its error id ([ADR-0064](../../infrastructure/api/rest/0064-error-ids-and-logging.md)), and the error handler of the listeners logs every event sent to a dead letter queue ([ADR-0117](../../infrastructure/messaging/kafka/0117-dead-letter-queues.md)).
- Logs are not tested: a test of the exact line breaks with every change of wording and checks no behaviour.

## Consequences

- What happened to an aggregate is found in the logs by its id, for every request, and from the log line its trace.
- At the default level, only the changes are logged; reads and repetitions appear only when `DEBUG` is enabled to look into a problem.
- A new field in the criteria of a search, or in a log line, must be checked against personal data.
- A log line is written before the transaction is committed: a failed commit leaves the line, followed by the error that its caller logs.

## Examples

### Good: The outcome of a change, with ids only

```java
Order saved = orderRepository.save(result.value());
result.event().ifPresent(outboxPublisher::publish);
log.info("Shipping address of order {} changed, in version {}", saved.id(), saved.version());
```

### Good: An unchanged result at DEBUG

```java
if (!result.changed()) {
    log.debug("Shipping address of order {} unchanged: it already has that address, in version {}",
            order.id(), order.version());
    return result.value();
}
```

### Bad: Personal data in the log

```java
log.info("Order {} shipped to {}", saved.id(), saved.shippingAddress());   // the address of a customer
```

### Bad: An error logged by the use case

```java
Order order = orderQueryRepository.findById(id).orElseThrow(() -> {
    log.warn("Order {} not found", id);   // the API logs it again
    return new OrderNotFoundException(id);
});
```

### Bad: Concatenation

```java
log.debug("Order " + order.id() + " read");   // built even when DEBUG is disabled
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java): a change logged with its ids.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/requestcancellation/RequestOrderCancellation.java): a change and a repetition, without the reason.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrders.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrders.java): a read at DEBUG, with its criteria.

## Related ADRs

- [ADR-0031: Idempotent operations](../0031-idempotent-operations.md)
- [ADR-0042: Application services](0042-application-services.md)
- [ADR-0064: Error ids and logging](../../infrastructure/api/rest/0064-error-ids-and-logging.md)
- [ADR-0102: OpenTelemetry Logback appender](../../infrastructure/observability/opentelemetry/0102-opentelemetry-logback-appender.md)
- [ADR-0117: Dead letter queues](../../infrastructure/messaging/kafka/0117-dead-letter-queues.md)
