# ADR-0045: Application service tests

## Status

Accepted

## Context

Application services only orchestrate: they convert their input, call the aggregate and store it ([ADR-0042](../architecture/application/0042-application-services.md)). A unit test of that orchestration, with the ports replaced by test doubles, checks which methods are called and in which order: the structure of the code, not its behaviour. Any refactoring of the layer breaks it, while the business rules it exercises are already tested in the domain. An integration test of a single use case only adds the wiring of the Spring context, which end-to-end tests cover anyway. The conversions of the input records are different: they turn one value into another, and a field mapped to the wrong place loses data without any error. So are the white lists of searches ([ADR-0062](../architecture/application/0062-search-field-white-lists.md)): they are not orchestration but a declaration of what a caller may search, and a field or operator declared by mistake exposes data without any error. The business metrics of a use case ([ADR-0100](../infrastructure/observability/opentelemetry/0100-business-metrics-of-the-use-cases.md)) are a conversion too: an aggregate turned into names, values and tags, and a wrong one goes unnoticed until someone reads the metric.

## Decision

- The orchestration of application services has no unit or integration tests of its own. It is covered by end-to-end tests ([ADR-0051](0051-end-to-end-tests.md)), which run each use case from its endpoint or its event and also check that the layers are connected correctly.
- The conversions of the input records into value objects ([ADR-0043](../architecture/application/0043-application-service-input-and-output.md)) are unit tested in `src/test`, like persistence mappers ([ADR-0037](../infrastructure/database/0037-persistence-mappers.md)): a test builds the records from domain values with their object mother, converts them back, and compares the result with the original values. It also checks that missing items are passed to the domain as `null`.
- The white list of a use case that searches is unit tested in `src/test`, in the folder of the use case: a test validates criteria built with their object mothers against it, and checks each field it accepts, with the value its value object converts, and the fields, operators and sorts it rejects.
- The metrics of a use case (`<UseCase>Metrics`) are unit tested in `src/test`, in the folder of the use case: a test records an aggregate built with its object mother through a fake `Metrics` port ([ADR-0103](0103-test-doubles.md)), and checks every name, value and tag it receives, as literals.
- Business rules are tested in the domain, and adapters with integration tests against real infrastructure ([ADR-0013](0013-shared-containers-for-integration-tests.md)).

## Consequences

- Refactoring an application service does not break any test as long as its behaviour stays the same.
- A use case has no automated test of its orchestration until its endpoint, or the processor of its event, and its end-to-end tests exist. In the meantime, the Spring context loaded by the integration tests only proves that its bean can be created.
- Input records have object mothers that build them from domain values ([ADR-0020](0020-object-mothers.md)).

## Examples

### Good: A conversion tested by its result

```java
@Test
void convertsEveryLineIntoTheSameRequestedLine() {
    // Given requested lines, sent as scalars
    RequestedLines expected = RequestedLinesMother.random();
    List<Line> lines = expected.value().stream().map(LineMother::from).toList();

    // When they are converted into value objects
    RequestedLines converted = Line.toRequestedLines(lines);

    // Then every part of every line is kept
    assertEquals(expected, converted);
}
```

### Good: A white list tested by what it accepts and rejects

```java
@Test
void rejectsSortingByTheStatus() {
    // Given a search sorted by status, which cannot be sorted by
    Sort sort = OrderSortMother.byStatus();
    Criteria criteria = CriteriaMother.withSorts(sort);

    // When it is validated against the white list of the orders
    // Then it is rejected as unsupported
    assertRejectedAsUnsupportedSortField(sort.field(), () -> criteria.validate(SearchOrdersWhiteList.instance()));
}
```

### Good: The metrics of a use case tested by what the port receives

```java
@Test
void recordsTheAmountOfTheOrderByItsCurrency() {
    // Given a placed order
    Order order = OrderMother.random();

    // When it is recorded
    new PlaceOrderMetrics(metrics).placed(order);

    // Then its total is recorded in the distribution of the amounts, tagged with its currency
    assertThat(metrics.recorded).contains(new Recorded("distribution", "orders.placed.amount",
            order.total().amount().doubleValue(), Map.of("currency", order.total().currency().getCurrencyCode())));
}
```

### Bad: A test of the orchestration, coupled to the calls it makes

```java
placeOrder.place(...);

verify(orderRepository).save(any(Order.class));   // fails if the use case is restructured
```

## Real world examples

- [order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/LineTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/LineTest.java): the conversion of an input record, tested by its result.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/place/LineMother.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/place/LineMother.java): the mother that builds input records from domain values.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/application/search/SearchOrdersWhiteListTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/application/search/SearchOrdersWhiteListTest.java): the white list of a use case, tested by what it accepts and rejects.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetricsTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetricsTest.java): the metrics of a use case, tested through a fake port.

## Related ADRs

- [ADR-0013: Shared containers for integration tests](0013-shared-containers-for-integration-tests.md)
- [ADR-0020: Object mothers](0020-object-mothers.md)
- [ADR-0022: Separate test suites](0022-separate-test-suites.md)
- [ADR-0037: Persistence mappers](../infrastructure/database/0037-persistence-mappers.md)
- [ADR-0042: Application services](../architecture/application/0042-application-services.md)
- [ADR-0043: Application service input and output](../architecture/application/0043-application-service-input-and-output.md)
- [ADR-0062: Search field white lists](../architecture/application/0062-search-field-white-lists.md)
- [ADR-0100: Business metrics of the use cases](../infrastructure/observability/opentelemetry/0100-business-metrics-of-the-use-cases.md)
- [ADR-0103: Test doubles](0103-test-doubles.md)
