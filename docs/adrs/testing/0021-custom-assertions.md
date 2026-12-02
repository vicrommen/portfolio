# ADR-0021: Custom assertions

## Status

Accepted

## Context

Checking that an object is in the expected state often takes several low-level assertions. Repeating them in each test duplicates code, makes tests harder to read and leads to inconsistent checks (for example, one test compares `equals` but forgets `hashCode`). The same checks are needed by unit, integration and end-to-end tests.

## Decision

- Every object used in tests (aggregates, value objects, DTOs, commands, events, etc.) has an assertions class named `<Object>Assertions` with the reusable checks for that object.
- Assertions classes are `final` classes with a private constructor and only static methods, implemented with AssertJ.
- Method names start with `assert` and describe the expectation in domain terms (for example, `assertEquals`, `assertCreatedFrom`, `assertRejected`, `assertIsCancelled`).
- Parameters follow the order expected, then actual.
- An assertion method checks everything that defines the expectation (for example, `assertEquals` checks both `equals` and `hashCode`).
- Assertions classes contain no object creation; test data comes from mothers ([ADR-0020](0020-object-mothers.md)).
- Assertions classes live in the test fixtures source folder (`src/testFixtures`, Gradle `java-test-fixtures`) under `utils/assertions/`, organized by domain like the production code, so that every test suite shares them (for example, `utils/assertions/order/OrderIdAssertions.java`).

## Consequences

- Tests express expectations in domain language and are shorter.
- Checks are consistent across all tests, and improving one improves them all.
- Every new object requires an assertions class.

## Examples

### Good: Domain assertion that checks everything that defines the expectation

```java
public static void assertEquals(OrderId expected, OrderId actual) {
    assertThat(actual).isEqualTo(expected);
    assertThat(actual).hasSameHashCodeAs(expected);
}

@Test
void isEqualWhenValuesAreEqual() {
    OrderId orderId = OrderIdMother.random();

    assertEquals(orderId, OrderIdMother.withValue(orderId.value()));
}
```

### Bad: Low-level checks repeated in each test

```java
@Test
void isEqualWhenValuesAreEqual() {
    OrderId orderId = OrderId.generate();
    OrderId other = OrderId.of(orderId.value());

    assertThat(other).isEqualTo(orderId); // hashCode not checked
}
```

## Real world examples

- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java)
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java)

## Related ADRs

- [ADR-0022: Separate test suites](0022-separate-test-suites.md)
- [ADR-0023: Shared test fixtures](0023-shared-test-fixtures.md)
- [ADR-0020: Object mothers](0020-object-mothers.md)
