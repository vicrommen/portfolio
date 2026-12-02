# Unit testing with object mothers and custom assertions

## Overview

Tests are written as readable scenarios using two reusable kinds of helper per tested object: an object mother, which creates instances for each scenario, and an assertions class, which checks expectations in domain terms. Both are shared by unit, integration and end-to-end tests, so test data and checks are defined once.

## Where it is used

- [order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java): unit tests of the `OrderId` value object.
- [order-service/src/test/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/utils/mothers/order/OrderIdMother.java): object mother.
- [order-service/src/test/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java](../../order-service/src/test/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java): custom assertions.

## How it is used

- Object mothers (`<Object>Mother`): static methods named after scenarios, such as `random()`, `withValue(...)` or `malformedValue()`. Tests state which kind of object they use, not how it is built.
- Custom assertions (`<Object>Assertions`): static methods named after expectations, such as `assertEquals`, `assertCreatedFrom` or `assertRejected`, built on AssertJ. Each one checks everything that defines the expectation; for example, `assertEquals` checks both `equals` and `hashCode`.
- Shared location: mothers and assertions live under `utils/mothers/` and `utils/assertions/` in the test sources, organized by domain, so any kind of test can reuse them.
- Unit tests do not start Spring or containers, so they run in milliseconds.

## How to verify

1. Run the `OrderId` unit tests:

   ```bash
   cd order-service
   ./gradlew test --tests '*OrderIdTest'
   ```

   Expected: `BUILD SUCCESSFUL`. The report in `build/reports/tests/test/index.html` lists the scenarios: generation, creation from UUID and string, equality, and rejection of null, malformed and non-version-4 values.

2. Read `OrderIdTest`: each test is a short scenario that uses `OrderIdMother` for its data and `OrderIdAssertions` for its checks.

## Related ADRs

- [ADR-0020: Object mothers](../adrs/testing/0020-object-mothers.md)
- [ADR-0021: Custom assertions](../adrs/testing/0021-custom-assertions.md)
