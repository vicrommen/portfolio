# ADR-0103: Test doubles

## Status

Accepted

## Context

Most tests use real objects: the domain, mothers and real infrastructure ([ADR-0061](0061-adapter-tests-against-real-infrastructure.md)). Some need to replace a port, to see what a class sends to it (for example, the metrics of a use case, [ADR-0045](0045-application-service-tests.md)), or a Spring bean, to test a slice of the application without the rest. A mock that checks which methods are called couples the test to the structure of the code ([ADR-0045](0045-application-service-tests.md)); a double copied into several tests drifts apart.

## Decision

- A port is replaced in a test by a fake written by hand: a class that implements the port and keeps what it receives (for example, `RecordingMetrics`, which keeps each metric as a record). The test checks what it kept with ordinary assertions, by value.
- A fake used by a single test class is a nested class of it. A fake used by several test classes lives in the test fixtures, in `utils/doubles/`, next to the mothers and assertions ([ADR-0020](0020-object-mothers.md), [ADR-0021](0021-custom-assertions.md)).
- Mockito is used only to replace a Spring bean in a slice test (`@MockitoBean`, for example in a `@WebMvcTest`), when the slice does not load what the bean needs. It stubs what the slice needs, and checks a call only when the call is the behaviour under test (for example, the customer that the controller passes to the use case).

## Consequences

- A test reads as the values a class produces, not as the calls it makes, and survives a refactoring of its calls.
- A fake is code to maintain, and must change with its port.
- A slice test can still replace what it does not load.

## Examples

### Good: A fake nested in the test that uses it

```java
class PlaceOrderMetricsTest {

    record Recorded(String kind, String name, double value, Map<String, String> tags) {
    }

    static class RecordingMetrics implements Metrics {

        private final List<Recorded> recorded = new ArrayList<>();

        @Override
        public void increment(String name, double amount, Map<String, String> tags) {
            recorded.add(new Recorded("counter", name, amount, tags));
        }
        // ...
    }
}
```

### Good: A bean replaced in a slice test

```java
@WebMvcTest(PlaceOrderController.class)
class KeycloakAccessTokenIntegrationTest {

    @MockitoBean
    private PlaceOrder placeOrder;
}
```

### Bad: A mock that checks the calls of a port

```java
new PlaceOrderMetrics(metrics).placed(order);

verify(metrics).increment(eq("orders.placed.product.units"), anyDouble(), anyMap());   // checks a call, not what was recorded
```

### Bad: The same fake copied into several tests

```text
PlaceOrderMetricsTest.RecordingMetrics
CancelOrderMetricsTest.RecordingMetrics   # belongs in utils/doubles/
```

## Real world examples

- [order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetricsTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrderMetricsTest.java): a fake of a port, nested in its test.
- [shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/ObservedOutboxPublisherIntegrationTest.java](../../../shared-kernel/src/integrationTest/java/com/vromero/portfolio/shared_kernel/infrastructure/outbox/ObservedOutboxPublisherIntegrationTest.java): a fake registered as a bean of an integration test.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/infrastructure/security/KeycloakAccessTokenIntegrationTest.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/infrastructure/security/KeycloakAccessTokenIntegrationTest.java): a bean replaced in a slice test.

## Related ADRs

- [ADR-0020: Object mothers](0020-object-mothers.md)
- [ADR-0021: Custom assertions](0021-custom-assertions.md)
- [ADR-0045: Application service tests](0045-application-service-tests.md)
- [ADR-0061: Adapter tests against real infrastructure](0061-adapter-tests-against-real-infrastructure.md)
