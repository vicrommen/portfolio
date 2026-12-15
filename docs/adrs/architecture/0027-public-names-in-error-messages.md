# ADR-0027: Public names in error messages

## Status

Accepted

## Context

Error messages built from class names (for example, `ShippingCountry is not supported`) expose the internal structure of the code, and a class name is not always the name that should be shown for a value. The name used in a message must be chosen on purpose and declared in one place.

## Decision

- Error messages never contain class names.
- Every value object declares its public name with the `@ValueObjectName` annotation (for example, `@ValueObjectName("city")`). Enums that need the name in their own code declare it as a constant and use it in the annotation (`@ValueObjectName(ShippingCountry.NAME)`).
- `Value.name()` returns that name. Validations and exceptions receive the value object itself and read its name and value from it (for example, `Text.require(this)`, `Uuid.requireVersion4(this)`, `InvalidPostalCodeException.malformed(this)`), so no class is passed to obtain a name.
- Values that are not value objects get an explicit name through `ValueUtils.of(name, value)` or `ValueUtils.of(name, value, size)` and are validated in the same way. Composite value objects name their parts with constants (for example, `Address` uses `requireNonNull(ValueUtils.of(CITY, city))`). A shared composite base class, which cannot know the name of each subclass, names the parts after the value object, separated by a dot: `Money` names them `price.amount` and `price.currency` in a `Price`.
- Two parts of a composite never share a value object, even when they follow the same rules: each part is a value object of its own, with its own name, so that an error always tells which part was rejected (for example, `AddressLine1` and `AddressLine2`, named `line1` and `line2`, instead of one `AddressLine` for both). The rules they share come from their base class (`MediumText`).
- A value rejected while building an element of a list is named after the list and the position of the element, followed by a dot and its own name: a quantity rejected in the second line is `lines[1].quantity`. Only the code that builds the elements knows their position, so it converts them with `Lists.convert(name, elements, converter)`, which nests the rejected value in its position (`InvalidValueException.nestIn`, [ADR-0026](0026-domain-exceptions.md)). Positions count from zero, like the missing elements rejected by `Lists.requireNoNullElements` (`lines[1]`).
- An error about a list as a whole, and not about one of its elements, is named after the list, without position: an empty list, lines in different currencies, or two lines of the same product that cannot be merged are `lines`. No element is blamed, because which one is wrong cannot be told from its position: in four lines, the first in dollars and the others in euros, the wrong one is most likely the first.
- A value object without the annotation is a programming error: reading its name throws `IllegalStateException`.
- The rule is enforced by an architecture test (`ValueObjectArchRules`, applied by a `ValueObjectArchTest` in every Java project): every concrete, top-level class in a `domain` package that extends `Value` or `Money`, directly or indirectly, must be annotated with `@ValueObjectName`.

## Consequences

- Messages use deliberate, public names (`city must not be blank`) and do not reveal internal class names.
- A value rejected in a list tells which element it belongs to (`lines[1].quantity`), not only which part, and an error of the whole list does not blame any element.
- Renaming a class does not change its error messages.
- Every value object needs the annotation.

## Examples

### Good: Name declared once and read from the value object

```java
@ValueObjectName("city")
public final class City extends ShortText { ... }

// Text reads the name from the value object: "city must not be blank"
Text.require(this);
```

### Good: An error of the whole list named after the list

```text
lines[1].quantity must be at least 1, but was 0     one element is wrong: its position
lines must not be empty                             the list is wrong: no position
```

### Bad: An error of the whole list blamed on one element

```text
lines[3].unitPrice.currency must be in USD, but was in EUR   the first line may be the wrong one
```

### Bad: Class name in the message

```java
throw new BlankValueException(getClass().getSimpleName());   // "City must not be blank"
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/Address.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/Address.java): parts named with constants.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/AddressLine1.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/AddressLine1.java) and [AddressLine2.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/AddressLine2.java): one value object per part, so each line has its own name.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/ShippingCountry.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/ShippingCountry.java): enum with its name as a constant.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/money/Money.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/money/Money.java): parts named after the value object (`price.amount`).
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/list/Lists.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/list/Lists.java): `convert` names a rejected element after its position.
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java](../../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java): enforces the annotation.

## Related ADRs

- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0026: Domain exceptions](0026-domain-exceptions.md)
- [ADR-0019: Architecture tests](../testing/0019-architecture-tests.md)
