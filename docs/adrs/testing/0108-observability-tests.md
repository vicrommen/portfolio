# ADR-0108: Observability tests

## Status

Accepted

## Context

A use case is observed in two ways. The shared kernel gives every use case the same observability, without any code in it: its timer, the counter of the events it publishes and the trace that those events carry. Some use cases also record metrics of their own, for the people who follow the business ([ADR-0100](../infrastructure/observability/opentelemetry/0100-business-metrics-of-the-use-cases.md)).

Checking the first kind in the end-to-end test of every use case repeats the same checks in every microservice, and fills with metrics the tests that describe behaviour. Not checking the second kind there leaves nothing to notice that a use case stopped recording its metrics.

## Decision

- Generic observability, the one that every use case gets from the shared kernel, is tested once, in the integration suite of the shared kernel: a sample use case that publishes a sample event is called with the auto-configurations that a microservice has.
- The sample use case is a `@Service` in an `application` package, like those of a microservice. It lives outside the package of the test application, so only the tests that import it load it.
- End-to-end tests never check generic observability.
- The metrics of its own that a use case records are checked in its end-to-end test, in a test method apart from those of its behaviour. Names and tags are literals.
- The meter registry is shared by every test, so a metric whose tags are not unique to the test is read before and after the request, and the difference is checked.

## Consequences

- A new use case needs no test of its generic observability.
- End-to-end tests describe behaviour, and only those of the use cases with metrics of their own mention metrics.
- A refactoring that stops recording the metrics of a use case breaks its end-to-end test.
- A microservice that lacks a dependency that generic observability needs, such as AspectJ, is not detected by any test.

## Examples

### Good: The metrics of a use case, in its end-to-end test

```java
@Test
void recordsTheAmountAndTheUnitsOfThePlacedOrder() {
    ...
    assertThat(unitsOrdered(line.productId())).isEqualTo(line.quantity().value().doubleValue());
}
```

### Good: Generic observability, with the sample use case of the shared kernel

```java
renameSample.rename(Uuid.generate(), "renamed");

assertThat(executions("none")).isEqualTo(executions + 1);
```

### Bad: Generic observability in the end-to-end test of a use case

```java
long succeeded = executions("GetOrder", "none");
client.get().uri("/api/v1/orders/" + id).exchange().expectStatus().isOk();
assertThat(executions("GetOrder", "none")).isEqualTo(succeeded + 1);   // the same for every use case
```

## Real world examples

- [shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/UseCaseObservabilityIntegrationTest.java](../../../shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/observability/UseCaseObservabilityIntegrationTest.java): the timer, the counter and the trace of the sample use case.
- [shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/sample/application/RenameSample.java](../../../shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/sample/application/RenameSample.java): the sample use case.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): the metrics of its own that placing an order records.

## Related ADRs

- [ADR-0051: End-to-end tests](0051-end-to-end-tests.md)
- [ADR-0099: Use case observations](../infrastructure/observability/opentelemetry/0099-use-case-observations.md)
- [ADR-0100: Business metrics of the use cases](../infrastructure/observability/opentelemetry/0100-business-metrics-of-the-use-cases.md)
