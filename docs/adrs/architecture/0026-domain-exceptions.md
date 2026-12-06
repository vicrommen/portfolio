# ADR-0026: Domain exceptions

## Status

Accepted

## Context

Value objects and aggregates reject invalid data by throwing exceptions. With generic exceptions such as `IllegalArgumentException`, the only information is a text message: callers cannot tell one error from another without parsing it, and the same kind of error is reported with different messages in different places.

## Decision

- Every exception thrown by the domain extends `DomainException` (shared kernel), an unchecked exception that carries a stable, machine-readable error code (`code()`) in addition to its message.
- Rejected values throw a subclass of `InvalidValueException`, which extends `DomainException`.
- Operations that break a business rule, although their values are valid (for example, an operation that the current status of an aggregate does not allow), throw a subclass of `BusinessRuleViolationException`, which extends `DomainException`.
- Saving an aggregate that is no longer at its stored version (an optimistic locking conflict) throws `VersionConflictException`, which extends `DomainException`: the operation was valid on the state it was given, but that state is no longer the stored one ([ADR-0036](0036-optimistic-locking.md)). Write repositories throw it, so callers do not depend on the exceptions of the persistence technology.
- There is one subclass per kind of error. Each one defines its code in a `CODE` constant and builds its own message, so no `throw` repeats them:

  | Exception                        | Module        | Code                                            |
  |----------------------------------|---------------|-------------------------------------------------|
  | `RequiredValueException`         | shared kernel | `value.required`                                |
  | `BlankValueException`            | shared kernel | `value.blank`                                   |
  | `TooLongValueException`          | shared kernel | `value.too-long`                                |
  | `MultiLineValueException`        | shared kernel | `value.multi-line`                              |
  | `InvalidUuidException`           | shared kernel | `value.invalid-uuid`                            |
  | `FutureValueException`           | shared kernel | `value.future`                                  |
  | `NegativeValueException`         | shared kernel | `value.negative`                                |
  | `ValueTooSmallException`         | shared kernel | `value.too-small`                               |
  | `TooManyDecimalsException`       | shared kernel | `value.too-many-decimals`                       |
  | `EmptyValueException`            | shared kernel | `value.empty`                                   |
  | `CurrencyMismatchException`      | shared kernel | `value.currency-mismatch`                       |
  | `BusinessRuleViolationException` | shared kernel | (none: base class, codes are set by subclasses) |
  | `VersionConflictException`       | shared kernel | `aggregate.version-conflict`                    |
  | `InvalidPostalCodeException`     | order-service | `value.invalid-postal-code`                     |
  | `UnsupportedCountryException`    | order-service | `value.unsupported-country`                     |
  | `UpdatedBeforeCreatedException`  | order-service | `value.updated-before-created`                  |
  | `ConflictingOrderLinesException` | order-service | `value.conflicting-lines`                       |
  | `OrderTotalMismatchException`    | order-service | `value.total-mismatch`                          |
  | `OrderStatusNotAllowedException` | order-service | `order.status-not-allowed`                      |

- Exceptions for generic rules live in the shared kernel; exceptions for rules of a single domain live in that domain (for example, `InvalidPostalCodeException` in `order/domain`).
- When one kind of error has several cases, the exception provides a static factory method per case (for example, `InvalidPostalCodeException.malformed(...)` and `notValidFor(...)`).
- The domain never throws `IllegalArgumentException` or other generic runtime exceptions to reject data. Generic exceptions are only allowed for programming errors, which no caller should handle (for example, `ValueObjectNames` throws `IllegalStateException` when a value object lacks `@ValueObjectName`).
- Error codes are part of the public contract: once published, they never change.

## Consequences

- Callers react to errors by type or code, not by parsing messages.
- Each kind of error has a single message format.
- Every new kind of error requires a new exception class.

## Examples

### Good: Specific exception that builds its own code and message

```java
public class BlankValueException extends InvalidValueException {

    public static final String CODE = "value.blank";

    public BlankValueException(String name) {
        super(CODE, name + " must not be blank");
    }
}

throw new BlankValueException(name);
```

### Bad: Generic exception with only a message

```java
throw new IllegalArgumentException(name + " must not be blank");
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainException.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainException.java)
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/InvalidValueException.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/InvalidValueException.java)
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/BlankValueException.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/BlankValueException.java)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/InvalidPostalCodeException.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/InvalidPostalCodeException.java): one exception with a factory method per case.

## Related ADRs

- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0027: Public names in error messages](0027-public-names-in-error-messages.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0023: Shared test fixtures](../testing/0023-shared-test-fixtures.md)
- [ADR-0036: Optimistic locking](0036-optimistic-locking.md)
