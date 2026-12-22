# ADR-0100: Business metrics of the use cases

## Status

Accepted

## Context

Some use cases produce figures that the business follows, such as the amount ordered or the units sold of each product. Which figures matter is a decision of the use case; how they are stored is a technical detail that may change (Micrometer today). Metrics are no business rule, so the domain must not know about them ([ADR-0014](../../../architecture/0014-hexagonal-architecture.md)), and a use case that is rolled back must record nothing.

## Decision

- Business metrics are recorded through `Metrics`, a port of the application layer of the shared kernel (`application/metrics/`), with no technology in it:
  - `increment(name, amount, tags)`: adds an amount to a counter.
  - `record(name, value, tags)`: records a value in a distribution (its count, total and maximum).
- Its adapter is `MicrometerMetrics`, in the `spring` feature of the shared kernel, created by `MicrometerMetricsAutoConfiguration` when the microservice has a Micrometer meter registry ([ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)). Within a transaction, it records the metrics once it is committed, and never if it is rolled back.
- What a use case measures is decided by a class of its own, `<UseCase>Metrics`, package-private, in the folder of the use case ([ADR-0042](../../../architecture/application/0042-application-services.md)): it extracts the values from the aggregate and sends them to the port. The use case creates it from the port in its constructor (it is not a bean), and calls it once the aggregate is stored, so the metrics of each use case are read in its own folder.
- Metric names follow `<aggregates>.<past action>.<measure>`, in lowercase and separated by dots (for example, `orders.placed.amount`, `orders.placed.product.units`). Tag names are lowercase and separated by dots too (for example, `product.id`).
- Tags have a bounded set of values, such as a currency or a product of the catalog: each value is a new time series. Never the id of an aggregate that every request creates (for example, the id of an order), nor free text.
- `<UseCase>Metrics` is unit tested with a fake `Metrics` that keeps what it receives, checking names, values and tags as literals. The adapter is unit tested in the shared kernel.

## Consequences

- The metrics of a use case are a decision of the application, visible next to it; the technology that stores them can change without touching it.
- The domain stays free of metrics.
- A use case that is rolled back records nothing, without any code in it.

## Examples

### Good: A use case that decides its metrics

```java
class PlaceOrderMetrics {

    void placed(Order order) {
        metrics.record("orders.placed.amount", order.total().amount().doubleValue(),
                Map.of("currency", order.total().currency().getCurrencyCode()));
        for (OrderLine line : order.lines().value()) {
            metrics.increment("orders.placed.product.units", line.quantity().value(),
                    Map.of("product.id", line.productId().value().toString()));
        }
    }
}
```

```java
public PlaceOrder(OrderRepository orderRepository, OutboxPublisher outboxPublisher, Metrics metrics, Clock clock) {
    this.metrics = new PlaceOrderMetrics(metrics);
}
```

### Bad: The use case depends on Micrometer

```java
meterRegistry.counter("orders.placed").increment();   // the application depends on the technology
```

### Bad: The adapter decides what is measured

```java
class MicrometerOrderMetrics implements OrderMetrics {

    public void placed(Order order) {
        // the infrastructure decides which figures of the order matter
    }
}
```

### Bad: An unbounded tag

```java
metrics.increment("orders.placed", 1, Map.of("order.id", order.id().toString()));   // one time series per order
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/application/metrics/Metrics.java](../../../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/application/metrics/Metrics.java): the port.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/MicrometerMetrics.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/micrometer/MicrometerMetrics.java): the adapter, which waits for the commit.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetrics.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetrics.java): the metrics of a use case.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetricsTest.java](../../../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetricsTest.java): their test, with a fake port.

## Related ADRs

- [ADR-0014: Hexagonal architecture](../../../architecture/0014-hexagonal-architecture.md)
- [ADR-0042: Application services](../../../architecture/application/0042-application-services.md)
- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0098: Telemetry export](0098-telemetry-export.md)
- [ADR-0099: Use case observations](0099-use-case-observations.md)
