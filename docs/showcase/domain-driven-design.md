# Domain-Driven Design

How the business model is expressed in code: value objects that protect their own rules, and domain errors that callers can react to.

## Value objects

### Overview

Every value with a rule, however simple, is a value object that validates itself on construction, so an invalid value can never exist. Value objects get their validation, public name and equality from shared base classes, so each one only declares what is specific to it.

### Where it is used

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain): the order domain value objects: `OrderId`, `Address`, `AddressLine`, `City`, `Region`, `PostalCode` and `ShippingCountry`.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain): the shared base classes (`Value`, `TextValue`, `ShortText`, `MediumText`, `LongText`, `Id`) and validations (`Validations`, `Text`, `Uuid`).
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java](../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java): architecture rule for text value objects.

### How it is used

- Single-value value objects extend `Value<T>`, which normalizes and then validates the value on construction, and provides final `equals`, `hashCode` and `toString`.
- Text value objects extend `ShortText`, `MediumText` or `LongText`, so their maximum length is a platform-wide standard visible in their declaration. An architecture test fails the build if a text value object does not extend one of them.
- Identifiers extend `Id`, a version 4 UUID; two identifiers of different types are never equal.
- Composite value objects, such as `Address`, combine value objects and tell their parts to validate the rules that involve several of them (*Tell, Don't Ask*): `country.validatePostalCode(postalCode)`.
- Closed sets of values, such as the countries orders are shipped to, are enums.
- Generic building blocks live in the shared kernel, so every microservice validates the same way.

### How to verify

1. Run the domain unit tests:

   ```bash
   cd order-service
   ./gradlew test --tests '*.order.domain.*'
   ```

   Expected: `BUILD SUCCESSFUL`. The report in `build/reports/tests/test/index.html` lists one test class per value object.

2. Try the value objects in `jshell`:

   ```bash
   ./gradlew jar
   jshell --class-path build/libs/order-service-0.0.1-SNAPSHOT-plain.jar:../shared-kernel/build/libs/shared-kernel-0.0.1-SNAPSHOT.jar
   ```

   ```java
   import com.vromero.portfolio.order_service.order.domain.*;
   City.of("  Madrid ").equals(City.of("Madrid"))
   ```

   Expected: `true`: the value is normalized on construction, and equality is by value.

3. Add a text value object that does not declare a standard size, and run the architecture tests:

   ```bash
   cat > src/main/java/com/vromero/portfolio/order_service/order/domain/TemporaryText.java <<'JAVA'
   package com.vromero.portfolio.order_service.order.domain;
   import com.vromero.portfolio.shared_kernel.domain.Value;
   import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
   @ValueObjectName("temporary")
   public final class TemporaryText extends Value<String> {
       private TemporaryText(String value) { super(value); }
       @Override protected void validate() { }
   }
   JAVA

   ./gradlew architectureTest
   rm src/main/java/com/vromero/portfolio/order_service/order/domain/TemporaryText.java
   ```

   Expected: `ValueObjectArchTest` fails on `stringValueObjectsHaveABoundedSize`, naming `TemporaryText`.

## Domain exceptions

### Overview

Rejected values throw domain exceptions with a stable error code, never generic exceptions. Messages use the public name of each value object, never a class name, so they do not expose the internal structure of the code.

### Where it is used

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainException.java](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainException.java) and [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/InvalidValueException.java](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/InvalidValueException.java): the base classes.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain): the generic exceptions (`RequiredValueException`, `BlankValueException`, `TooLongValueException`, `MultiLineValueException`, `InvalidUuidException`).
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/InvalidPostalCodeException.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/InvalidPostalCodeException.java) and [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/UnsupportedCountryException.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/UnsupportedCountryException.java): exceptions of the order domain.

### How it is used

- Every domain exception extends `DomainException`, which carries an error code (for example, `value.too-long`). Rejected values throw a subclass of `InvalidValueException`, one per kind of error, which defines its code and message once.
- Each value object declares its public name with `@ValueObjectName("city")`. Validations and exceptions read the name from the value object itself.
- Tests check the exception type, code and message of every rejection.

### How to verify

1. In the same `jshell` session as above, create invalid values:

   ```java
   import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;
   try { City.of(" "); } catch (InvalidValueException e) { System.out.println(e.code() + " | " + e.getMessage()); }
   try { City.of("x".repeat(101)); } catch (InvalidValueException e) { System.out.println(e.code() + " | " + e.getMessage()); }
   try { ShippingCountry.of("DE"); } catch (InvalidValueException e) { System.out.println(e.code() + " | " + e.getMessage()); }
   try { Address.of(AddressLine.of("Calle de Alcala 42"), null, City.of("Madrid"), null, PostalCode.of("SW1A 1AA"), ShippingCountry.SPAIN); } catch (InvalidValueException e) { System.out.println(e.code() + " | " + e.getMessage()); }
   ```

   Expected:

   ```text
   value.blank | city must not be blank
   value.too-long | city must have at most 100 characters, but had 101
   value.unsupported-country | country is not supported for shipping: DE
   value.invalid-postal-code | postalCode is not valid for ES: SW1A 1AA
   ```

## Related ADRs

- [ADR-0016: Value objects](../adrs/architecture/0016-value-objects.md)
- [ADR-0017: Shared kernel](../adrs/architecture/0017-shared-kernel.md)
- [ADR-0018: Identifiers](../adrs/architecture/0018-identifiers.md)
- [ADR-0025: Text sizes](../adrs/architecture/0025-text-sizes.md)
- [ADR-0026: Domain exceptions](../adrs/architecture/0026-domain-exceptions.md)
- [ADR-0027: Public names in error messages](../adrs/architecture/0027-public-names-in-error-messages.md)
