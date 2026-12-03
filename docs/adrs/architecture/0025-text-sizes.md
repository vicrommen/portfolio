# ADR-0025: Text sizes

## Status

Accepted

## Context

Most value objects hold text, and every text needs a maximum length: it protects the domain, and it must match the database columns and the API contracts. If each value object picks its own number, lengths become inconsistent across the platform (a name of 80 characters in one place and 120 in another), and a change in the policy has to be made in many places. Single-line values, such as a city, must also not contain line breaks.

## Decision

- The shared kernel defines a fixed set of standard text sizes in the `TextSize` enum:

  | Size     | Maximum length | Line breaks | Typical use                    |
  |----------|----------------|-------------|--------------------------------|
  | `SHORT`  | 100            | No          | Names, cities, regions, codes  |
  | `MEDIUM` | 255            | No          | Address lines, titles          |
  | `LONG`   | 2000           | Yes         | Descriptions, comments         |

- Every value object that holds a `String` declares one of these sizes and validates its value with `Text.require(type, value, size)`, which strips surrounding whitespace and rejects blank, too long and, for single-line sizes, multi-line values with a message named after the type.
- Value objects with a stricter format (for example, `PostalCode`) also declare a size, and then apply their own format rules. Enums parsed from text (for example, `ShippingCountry.of(code)`) validate the input the same way.
- Value objects do not use their own length numbers. A new size is added to `TextSize` only when none of the existing ones fits.
- Sizes are named after their length, not after a user interface control (no `TextArea`).
- The rule is enforced by an architecture test (`ValueObjectArchRules`, applied by a `ValueObjectArchTest` in every Java project): every record in a `domain` package with a `String` component must call `Text.require(Class, String, TextSize)`.
- Value objects stay `record`s ([ADR-0016](0016-value-objects.md)): sizes are applied by composition, not by inheriting from base classes such as `ShortText`, which would turn every text value object into a hand-written class and use up its only superclass.

## Consequences

- Text lengths are consistent across the platform and change in a single place.
- Database columns and API validation can be derived from the same sizes.
- Each text value object is a few lines long and its size is visible in its declaration.
- A value whose natural limit does not match any size has to use the closest larger one or justify a new size.

## Examples

### Good: Declares a standard size

```java
public record City(String value) {

    public static final TextSize SIZE = TextSize.SHORT;

    public City {
        value = Text.require(City.class, value, SIZE);
    }
}
```

### Bad: Own length and own validation

```java
public record City(String value) {

    public City {
        if (value == null || value.length() > 80) {
            throw new IllegalArgumentException("Invalid city");
        }
    }
}
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/TextSize.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/TextSize.java)
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Text.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Text.java)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/City.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/City.java)
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java](../../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java): enforces the rule.

## Related ADRs

- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0019: Architecture tests](../testing/0019-architecture-tests.md)
