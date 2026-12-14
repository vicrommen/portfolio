# ADR-0020: Object mothers

## Status

Accepted

## Context

Tests need objects in many different states. Building them inline in each test duplicates setup code, hides the scenario being tested among construction details, and forces every test to change when a constructor changes. The same objects are needed by unit, integration and end-to-end tests.

## Decision

- Every object used in tests (aggregates, value objects, DTOs, commands, events, etc.) has an object mother: a class named `<Object>Mother` that creates instances for tests.
- Mothers are `final` classes with a private constructor and only static methods.
- Method names describe the scenario, not the construction details (for example, `random()`, `withValue(...)`, `cancelled()`, `withoutLines()`).
- `random()` returns a valid instance with random values; tests that do not care about specific values use it.
- Mothers may also provide raw inputs for scenarios that cannot be represented as a valid instance (for example, `malformedValue()` for an id that does not parse), so invalid cases are reusable too.
- Mothers of composite objects use the mothers of their parts.
- Mothers contain no assertions and no test logic.
- Mothers live in the test fixtures source folder (`src/testFixtures`, Gradle `java-test-fixtures`) under `utils/mothers/`, organized by domain like the production code, so that every test suite shares them (for example, `utils/mothers/order/OrderIdMother.java`).

## Consequences

- Tests read as scenarios: the setup states what kind of object is used, not how it is built.
- Construction changes are made in one place.
- Test data is reused across unit, integration and end-to-end tests.
- Every new object requires a mother class.

## Examples

### Good: Test data from a mother with intention-revealing names

```java
@Test
void rejectsMalformedString() {
    String value = OrderIdMother.malformedValue();

    assertRejected(() -> OrderId.of(value), "OrderId is not a valid UUID: " + value);
}
```

### Bad: Test data built inline in every test

```java
@Test
void rejectsMalformedString() {
    assertThatThrownBy(() -> OrderId.of("not-a-uuid"))
            .isInstanceOf(IllegalArgumentException.class);
}
```

## Real world examples

- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java): mother of a value object, with raw inputs for invalid cases (`malformedValue()`).
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/IdMother.java](../../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/IdMother.java): generic mother in the shared kernel, reused by the mothers of every identifier.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderMother.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderMother.java): mother of an aggregate, built from the mothers of its parts, with methods for each scenario.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/api/rest/place/PlaceOrderRequestMother.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/mothers/order/api/rest/place/PlaceOrderRequestMother.java): mother of a request DTO, with copies of a valid request with one value changed.

## Related ADRs

- [ADR-0022: Separate test suites](0022-separate-test-suites.md)
- [ADR-0023: Shared test fixtures](0023-shared-test-fixtures.md)
- [ADR-0021: Custom assertions](0021-custom-assertions.md)
- [ADR-0015: Package by domain, then by layer](../architecture/0015-package-by-domain-then-layer.md)
