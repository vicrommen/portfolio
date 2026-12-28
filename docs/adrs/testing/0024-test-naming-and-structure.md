# ADR-0024: Test naming and structure

## Status

Accepted

## Context

Tests are read far more often than they are written: by reviewers, by whoever breaks them, and by evaluators of this portfolio. Without shared conventions, each microservice ends up with its own naming styles, test classes in the wrong suite, and test bodies whose intent has to be reverse-engineered from the code.

## Decision

- Test class names end with the suffix of their suite ([ADR-0022](0022-separate-test-suites.md)):
  - Unit tests: `<ClassUnderTest>Test`, in the same package as the class under test (for example, `order.domain.OrderIdTest`).
  - Contract tests: `<Subject>ContractTest`, named after the payload that a consumer reads or the events that a producer publishes (for example, `ProductCreatedPayloadContractTest`, [ADR-0119](0119-contract-tests.md)).
  - Integration tests: `<Subject>IntegrationTest`, named after the adapter under test (for example, `PostgreSqlOrderRepositoryIntegrationTest`).
  - End-to-end tests: `<UseCase>EndToEndTest`, named after the use case (for example, `PlaceOrderEndToEndTest`, [ADR-0051](0051-end-to-end-tests.md)).
  - Architecture tests: `<Scope>ArchTest`, named after the rules they enforce (for example, `HexagonalArchTest`).
- Abstract base classes are not tests and are named after their role (for example, `AbstractIntegrationTest`).
- The suffixes are enforced by shared ArchUnit rules (`TestNamingArchRules`, in the shared kernel's architecture fixtures), applied by a `TestNamingArchTest` in every Java project, including the shared kernel. They analyze the compiled classes of every suite and fail the build when a test class does not match its suite.
- Test method names describe the expected behaviour in the third person, without `test` or `should` prefixes, so that class and method read as a sentence (for example, `OrderIdTest.rejectsMalformedString`).
- Test bodies are split into `// Given`, `// When` and `// Then` blocks, separated by a blank line. Each comment describes the step in plain language for human readers (for example, `// Given a string with an invalid UUID format`).
  - A test without preconditions omits `// Given`.
  - When the action and the check are a single statement (for example, an assertion that a creation is rejected), the `// When` and `// Then` comments are placed together above it.
- Test classes and test methods are package-private; JUnit 5 does not require them to be public. Base classes extended from other packages may be public.

## Consequences

- Test reports and test classes read as a specification of the behaviour.
- A test cannot end up in the wrong suite unnoticed: the build fails.
- Writing the step comments takes a little more effort, and they must be kept in sync with the code.

## Examples

### Good: Behaviour name and described steps

```java
@Test
void rejectsMalformedString() {
    // Given a string with an invalid UUID format
    String value = OrderIdMother.malformedValue();

    // When an OrderId is created from it
    // Then it is rejected as malformed
    assertRejectedAsMalformed(value, () -> OrderId.of(value));
}
```

### Bad: Technical name, no visible structure, wrong suffix

```java
public class OrderIdTests {

    @Test
    public void testOf3() {
        String value = "not-a-uuid";
        assertThatThrownBy(() -> OrderId.of(value)).isInstanceOf(IllegalArgumentException.class);
    }
}
```

## Real world examples

- [order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java](../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/domain/OrderIdTest.java)
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/TestNamingArchRules.java](../../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/TestNamingArchRules.java): the shared rules that enforce the suffixes.
- [order-service/src/architectureTest/java/com/vromero/portfolio/order_service/TestNamingArchTest.java](../../../order-service/src/architectureTest/java/com/vromero/portfolio/order_service/TestNamingArchTest.java): applies them to the order service.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/id/IdTest.java](../../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/domain/id/IdTest.java)

## Related ADRs

- [ADR-0022: Separate test suites](0022-separate-test-suites.md)
- [ADR-0019: Architecture tests](0019-architecture-tests.md)
- [ADR-0020: Object mothers](0020-object-mothers.md)
- [ADR-0021: Custom assertions](0021-custom-assertions.md)
- [ADR-0119: Contract tests](0119-contract-tests.md)
