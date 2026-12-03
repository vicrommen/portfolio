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

- Every text value object extends one base class per size, from the shared kernel: `ShortText`, `MediumText` or `LongText`. They extend `TextValue` ([ADR-0016](0016-value-objects.md)), which strips surrounding whitespace in `normalize` and validates the value with `Text.require(this)` in `validate()`. `Text` reads the name, value and size from the value object itself, and rejects blank, too long and, for single-line sizes, multi-line values (`BlankValueException`, `TooLongValueException`, `MultiLineValueException`).
- Value objects with a stricter format (for example, `PostalCode`) also extend a size class, and add their own normalization and format rule by overriding `normalize` and `validate`, calling the parent methods first.
- Text that is not a value object (for example, the code received by `ShippingCountry.of(code)`) is validated with `ValueUtils.of(name, value, size)`, which creates a text value with the given name and size and validates it the same way.
- Value objects do not use their own length numbers. A new size is added to `TextSize` only when none of the existing ones fits.
- Sizes are named after their length, not after a user interface control (no `TextArea`).
- The rule is enforced by an architecture test (`ValueObjectArchRules`, applied by a `ValueObjectArchTest` in every Java project): every concrete, top-level class in a `domain` package that is a `Value<String>`, directly or indirectly, must extend `ShortText`, `MediumText` or `LongText`.

## Consequences

- Text lengths are consistent across the platform and change in a single place.
- Database columns and API validation can be derived from the same sizes.
- The size of a text value object is visible in its declaration (`extends ShortText`), and it writes no validation code.
- A value whose natural limit does not match any size has to use the closest larger one or justify a new size.

## Examples

### Good: Extends a standard size

```java
@ValueObjectName("city")
public final class City extends ShortText {

    private City(String value) {
        super(value);
    }

    public static City of(String value) {
        return new City(value);
    }
}
```

### Bad: Own length and own validation

```java
public final class City {

    private final String value;

    public City(String value) {
        if (value == null || value.length() > 80) {
            throw new IllegalArgumentException("Invalid city");
        }
        this.value = value;
    }
}
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/TextSize.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/TextSize.java)
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Text.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/Text.java)
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/ShortText.java](../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/ShortText.java)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/City.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/City.java)
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/PostalCode.java](../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/PostalCode.java): size plus its own format rule.
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java](../../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java): enforces the rule.

## Related ADRs

- [ADR-0016: Value objects](0016-value-objects.md)
- [ADR-0017: Shared kernel](0017-shared-kernel.md)
- [ADR-0019: Architecture tests](../testing/0019-architecture-tests.md)
