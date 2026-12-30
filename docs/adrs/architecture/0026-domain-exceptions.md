# ADR-0026: Domain exceptions

## Status

Accepted

## Context

Value objects and aggregates reject invalid data by throwing exceptions. With generic exceptions such as `IllegalArgumentException`, the only information is a text message: callers cannot tell one error from another without parsing it, and the same kind of error is reported with different messages in different places.

## Decision

- Every exception thrown by the domain extends `DomainException` (shared kernel), an unchecked exception that carries a stable, machine-readable error code (`code()`) in addition to its message.
- Rejected values throw a subclass of `InvalidValueException`, which extends `DomainException`. It also carries the public name of the rejected value (`field()`, [ADR-0027](0027-public-names-in-error-messages.md)), passed by each subclass, so that callers can tell which value was rejected without parsing the message (for example, the `field` of the API error responses, [ADR-0046](../infrastructure/api/rest/0046-api-error-responses.md)). Each subclass passes the name and the reason apart: the reason is read after the name and never contains it (`must not be blank`). The message is composed from both (`city must not be blank`), so the value can be named in another way without parsing the message: `messageNaming(name)` composes it with another name (for example, the JSON path of a request), and `nestIn(name)` places the rejected value inside the one that contains it, keeping the type and the code of the exception (`quantity must not be null` becomes `lines[1].quantity must not be null`).
- Operations on an aggregate that does not exist throw a subclass of `NotFoundException`, which extends `DomainException`, named `<Aggregate>NotFoundException` (for example, `OrderNotFoundException`). They are thrown by the use cases that load the aggregate.
- Operations that break a business rule, although their values are valid (for example, an operation that the current status of an aggregate does not allow), throw a subclass of `BusinessRuleViolationException`, which extends `DomainException`.
- Something that a use case needs from outside and cannot answer now (for example, another microservice) is not an error of the domain: it is thrown as a subclass of `TemporarilyUnavailableException`, of the application layer of the shared kernel, which carries a code too ([ADR-0121](../infrastructure/api/rest/0121-requests-to-other-microservices.md)).
- There is one subclass per kind of error. Each one defines its code in a `CODE` constant and builds its own message, so no `throw` repeats them:

  | Exception                            | Module        | Code                                            |
  |--------------------------------------|---------------|-------------------------------------------------|
  | `RequiredValueException`             | shared kernel | `value.required`                                |
  | `BlankValueException`                | shared kernel | `value.blank`                                   |
  | `TooLongValueException`              | shared kernel | `value.too-long`                                |
  | `MultiLineValueException`            | shared kernel | `value.multi-line`                              |
  | `InvalidUuidException`               | shared kernel | `value.invalid-uuid`                            |
  | `FutureValueException`               | shared kernel | `value.future`                                  |
  | `NegativeValueException`             | shared kernel | `value.negative`                                |
  | `ValueTooSmallException`             | shared kernel | `value.too-small`                               |
  | `ZeroValueException`                 | shared kernel | `value.zero`                                    |
  | `TooManyDecimalsException`           | shared kernel | `value.too-many-decimals`                       |
  | `EmptyValueException`                | shared kernel | `value.empty`                                   |
  | `CurrencyMismatchException`          | shared kernel | `value.currency-mismatch`                       |
  | `UnknownValueException`              | shared kernel | `value.unknown`                                 |
  | `InvalidInstantException`            | shared kernel | `value.invalid-instant`                         |
  | `InvalidIntegerException`            | shared kernel | `value.invalid-integer`                         |
  | `InvalidDecimalException`            | shared kernel | `value.invalid-decimal`                         |
  | `InvalidCurrencyException`           | shared kernel | `value.invalid-currency`                        |
  | `NegativePageException`              | shared kernel | `criteria.page.negative`                        |
  | `PageSizeOutOfRangeException`        | shared kernel | `criteria.size.out-of-range`                    |
  | `WrongNumberOfFilterValuesException` | shared kernel | `criteria.filter.values-count`                  |
  | `UnknownFilterFieldException`        | shared kernel | `criteria.filter.field-unknown`                 |
  | `UnsupportedFilterOperatorException` | shared kernel | `criteria.filter.operator-unsupported`          |
  | `UnsupportedSortFieldException`      | shared kernel | `criteria.sort.field-unsupported`               |
  | `InvalidFilterException`             | shared kernel | (none: the code of the rejection it wraps)      |
  | `NotFoundException`                  | shared kernel | (none: base class, codes are set by subclasses) |
  | `BusinessRuleViolationException`     | shared kernel | (none: base class, codes are set by subclasses) |
  | `InvalidPostalCodeException`         | order-service | `value.invalid-postal-code`                     |
  | `UnsupportedCountryException`        | order-service | `value.unsupported-country`                     |
  | `UpdatedBeforeCreatedException`      | order-service, inventory-service, catalog-service | `value.updated-before-created`                  |
  | `ReservedAboveQuantityException`     | inventory-service                                 | `value.reserved-above-quantity`                 |
  | `ConflictingOrderLinesException`     | order-service | `value.conflicting-lines`                       |
  | `OrderTotalMismatchException`        | order-service | `value.total-mismatch`                          |
  | `TooManyProductsException`           | order-service | `value.too-many-products`                       |
  | `ProductsNotAvailableException`      | order-service | `order.products-not-available`                  |
  | `OrderStatusNotAllowedException`     | order-service | `order.status-not-allowed`                      |
  | `OrderNotFoundException`             | order-service | `order.not-found`                               |
  | `InsufficientStockException`         | inventory-service | `stock.insufficient`                        |
  | `StockQuantityLimitExceededException` | inventory-service | `stock.quantity-limit-exceeded`          |
  | `MovementOfAnotherProductException`  | inventory-service | `stock.movement-of-another-product`         |
  | `MovementNotAnExitException`         | inventory-service | `stock.movement-not-an-exit`                |
  | `MovementStatusNotAllowedException`  | inventory-service | `stock.movement-status-not-allowed`         |
  | `ConflictingMovementException`       | inventory-service | `stock.conflicting-movement`                |
  | `StockAlreadyRegisteredException`    | inventory-service | `stock.already-registered`                  |
  | `StockNotFoundException`             | inventory-service | `stock.not-found`                           |
  | `ProductNotFoundException`           | catalog-service | `product.not-found`                           |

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
        super(CODE, name, "must not be blank");   // the reason, without the name
    }
}

throw new BlankValueException(name);
```

### Bad: The name inside the reason

```java
super(CODE, name, name + " must not be blank");   // "city city must not be blank"
```

### Bad: Generic exception with only a message

```java
throw new IllegalArgumentException(name + " must not be blank");
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainException.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainException.java)
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/InvalidValueException.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/InvalidValueException.java)
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/text/BlankValueException.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/text/BlankValueException.java)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/InvalidPostalCodeException.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/InvalidPostalCodeException.java): one exception with a factory method per case.

## Related ADRs

- [ADR-0121: Requests to other microservices](../infrastructure/api/rest/0121-requests-to-other-microservices.md)
- [ADR-0046: API error responses](../infrastructure/api/rest/0046-api-error-responses.md)
- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0027: Public names in error messages](0027-public-names-in-error-messages.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0023: Shared test fixtures](../testing/0023-shared-test-fixtures.md)
