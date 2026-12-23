# ADR-0023: Shared test fixtures

## Status

Accepted

## Context

Every identifier in the platform extends the shared kernel's `Id` and inherits the same validation and equality. Without shared test helpers, each microservice would repeat the same invalid inputs (malformed and non-version-4 values), the same checks and the same expected error messages for each of its identifiers, and those copies would drift from `Id` over time.

## Decision

- The `shared-kernel` module publishes test fixtures with Gradle's `java-test-fixtures` plugin (`shared-kernel/src/testFixtures`), with generic object mothers and assertions for its building blocks, following [ADR-0020](0020-object-mothers.md) and [ADR-0021](0021-custom-assertions.md) (for example, `IdMother` and `IdAssertions`).
- Checks common to every value object are also shared, in `ValueObjectAssertions`, and every assertions class delegates to them: equality by value, and rejection with the expected `InvalidValueException` subclass, error code, field (the public name of the rejected value) and message. The same applies to shared validations, such as `ValidationsAssertions` for `Validations` and `TextAssertions` for `Text`.
- Generic fixtures define, once, the inputs and the expected behaviour of the building block, including the expected rejection messages.
- Microservices consume them from their own test fixtures (`testFixturesApi testFixtures(libs.shared.kernel)`).
- Each microservice object still has its own mother and assertions class, as required by ADR-0020 and ADR-0021. For shared building blocks they are thin, typed wrappers that delegate to the generic fixtures (for example, `OrderIdAssertions.assertRejectedAsNull(...)` calls `IdAssertions.assertRejectedAsNull(OrderId.class, ...)`).
- The shared kernel tests its own building blocks with the same fixtures (for example, `IdTest`).
- The metrics that the shared kernel records for every microservice are read in the end-to-end tests with readers of the shared fixtures, in `utils/metrics/` (`UseCaseMetricsReader`, `PublishedEventMetricsReader`): beans of the tests only, registered with `@Import` in `AbstractEndToEndTest`, that find each metric by its name and tags in the meter registry. Their assertions live in `utils/assertions/metrics/`. A test reads a metric before and after its request, since the registry is shared by every test of the context.
- The support to test the authentication of a microservice is shared too, since the contract of the access tokens is the same for all of them ([ADR-0073](../infrastructure/security/oauth2/0073-access-token-contract.md)): `AccessTokenMother`, in `utils/mothers/security/`, and `JwksServer`, `PortfolioRealmContainer` and `RealmUser`, in `utils/security/`. What differs between microservices is a parameter: the audience of the tokens and the image of Keycloak. They are used directly, without a wrapper in each microservice, because an access token is not an object of the microservice.
- A library that only some suites have (for example, Testcontainers) is a compile-only dependency of the shared fixtures: the suites that use those classes already have it.

## Consequences

- Inputs, checks and expected messages for shared building blocks are defined once, next to the code they test.
- A change in `Id` is covered by the shared kernel's own tests and by every microservice that delegates to the fixtures.
- Microservice tests depend on the shared kernel's test fixtures, which must stay as stable as the shared kernel itself.

## Examples

### Good: Microservice assertions delegate to the shared fixtures

```java
public static void assertRejectedAsNull(ThrowingCallable creation) {
    IdAssertions.assertRejectedAsNull(OrderId.class, creation);
}
```

### Bad: Each microservice repeats the shared rules

```java
public static void assertRejectedAsNull(ThrowingCallable creation) {
    assertThatThrownBy(creation).hasMessage("orderId must not be null");
}
```

## Real world examples

- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/IdMother.java](../../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/IdMother.java)
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/assertions/IdAssertions.java](../../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/assertions/IdAssertions.java)
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/id/IdTest.java](../../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/id/IdTest.java)
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/metrics/UseCaseMetricsReader.java](../../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/metrics/UseCaseMetricsReader.java): a reader of a metric recorded by the shared kernel.
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/security/AccessTokenMother.java](../../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/mothers/security/AccessTokenMother.java): a mother used directly by the microservices, with the audience as a parameter.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java](../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/OrderIdAssertions.java)

## Related ADRs

- [ADR-0017: Shared kernel](../architecture/0017-shared-kernel.md)
- [ADR-0020: Object mothers](0020-object-mothers.md)
- [ADR-0021: Custom assertions](0021-custom-assertions.md)
- [ADR-0022: Separate test suites](0022-separate-test-suites.md)
- [ADR-0075: Access tokens in end-to-end tests](0075-access-tokens-in-end-to-end-tests.md)
