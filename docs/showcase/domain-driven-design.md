# Domain-Driven Design

How the business model is expressed in code: aggregates that only change through their business operations and record each change as an event, value objects that protect their own rules, and domain errors that callers can react to.

## Aggregates

### Overview

An aggregate is the consistency boundary of the model: its invariants hold after every change. The `Order` aggregate is an immutable record whose public methods are the business operations of an order (place, confirm, reject, change the shipping address, request the cancellation and cancel). Each operation returns the new order and the event that records the change, and is safe to repeat.

### Where it is used

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/Order.java): the order aggregate and its operations.
- [catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/domain/Product.java](../../catalog-service/src/main/java/com/vromero/portfolio/catalog_service/product/domain/Product.java): the product aggregate, with a partial update.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain): `Aggregate`, which marks aggregate roots, and `Result`, the outcome of an operation.
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/AggregateArchRules.java](../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/AggregateArchRules.java): architecture rules that keep changes inside the aggregate and the creation of its events in the aggregate.

### How it is used

- The aggregate is a `record` whose canonical constructor validates every invariant (for example, the total of the order is the total of its lines), so an invalid order cannot exist. New orders are created with `Order.place`, which generates the id.
- Every change returns a new instance, built with the withers that [RecordBuilder](https://github.com/Randgalt/record-builder) generates at compile time. RecordBuilder is the only exception to the framework-free domain: nothing of it reaches the runtime. An architecture test fails the build if any class other than the aggregate uses its builder or withers, so the operations are the only way to change an order.
- Operations return `Result<Order, OrderEvent>`: the new order and the event that records the change, so a caller cannot use the new state without seeing that there is an event to publish.
- Data that an operation can leave out is an `Optional` parameter, never a nullable one: `Product.update` keeps the current value of what it is not given, and a price can change only its amount or only its currency.
- Operations are idempotent: when the order is already in the requested state, they return it unchanged, without an event, so retries and duplicate messages neither fail nor emit duplicate events.
- An operation that the status of the order does not allow throws `OrderStatusNotAllowedException`, which carries that status, so a caller (for example, a saga) can tell the cases apart.
- The domain never reads the system time: operations receive a `java.time.Clock`, and tests use a fixed one, so they assert exact moments.

### How to verify

1. Run the aggregate unit tests:

   ```bash
   cd order-service
   ./gradlew test --tests '*.order.domain.OrderTest'
   ```

   Expected: `BUILD SUCCESSFUL`. The report in `build/reports/tests/test/index.html` lists the tests of every operation, including the repeated requests and the statuses that reject them.

2. Place, confirm and try to cancel an order in `jshell`:

   ```bash
   ./gradlew jar
   (cd ../shared-kernel && ./gradlew jar)
   jshell --class-path build/libs/order-service-0.0.1-SNAPSHOT-plain.jar:../shared-kernel/build/libs/shared-kernel-0.0.1-SNAPSHOT.jar
   ```

   ```java
   import com.vromero.portfolio.order_service.order.domain.*;
   import com.vromero.portfolio.order_service.order.domain.address.*;
   import com.vromero.portfolio.order_service.order.domain.line.*;
   import com.vromero.portfolio.order_service.order.domain.status.*;
   import java.math.BigDecimal;
   import java.time.Clock;
   import java.util.*;
   var clock = Clock.systemUTC();
   var book = OrderLine.of(ProductId.of(UUID.randomUUID()), ProductName.of("Book"), Price.of(new BigDecimal("12.50"), Currency.getInstance("EUR")), Quantity.of(2));
   var address = Address.of(AddressLine1.of("Calle de Alcala 42"), null, City.of("Madrid"), null, PostalCode.of("28014"), ShippingCountry.SPAIN);
   var placed = Order.place(CustomerId.of(UUID.randomUUID()), OrderLines.of(List.of(book)), address, clock);
   System.out.println(placed.value().status() + " | " + placed.value().total() + " | " + placed.event().orElseThrow().getClass().getSimpleName());
   var confirmed = placed.value().confirm(clock);
   System.out.println(confirmed.value().status() + " | " + confirmed.event().orElseThrow().getClass().getSimpleName() + " | " + placed.value().status());
   var again = confirmed.value().confirm(clock);
   System.out.println(again.changed() + " | " + (again.value() == confirmed.value()));
   try { confirmed.value().cancel(clock); } catch (OrderStatusNotAllowedException e) { System.out.println(e.code() + " | " + e.status() + " | " + e.getMessage()); }
   ```

   Expected:

   ```text
   PENDING | 25.00 EUR | OrderPlaced
   CONFIRMED | OrderConfirmed | PENDING
   false | true
   order.status-not-allowed | CONFIRMED | order cannot be cancelled in status CONFIRMED
   ```

   The placed order keeps its status after the confirmation, confirming it again returns the same instance without an event, and an order can only be cancelled after its cancellation was requested.

3. Change an order from outside the aggregate with its withers, and run the architecture tests:

   ```bash
   cat > src/main/java/com/vromero/portfolio/order_service/order/domain/TemporaryConfirmation.java <<'JAVA'
   package com.vromero.portfolio.order_service.order.domain;
   import com.vromero.portfolio.order_service.order.domain.status.OrderStatus;
   class TemporaryConfirmation {
       Order confirm(Order order) { return order.withStatus(OrderStatus.CONFIRMED); }
   }
   JAVA

   ./gradlew architectureTest
   rm src/main/java/com/vromero/portfolio/order_service/order/domain/TemporaryConfirmation.java
   ```

   Expected: `AggregateArchTest` fails on `aggregateBuildersAreOnlyUsedByTheirAggregate`, naming the call in `TemporaryConfirmation`.

## Domain events

### Overview

Every change of an aggregate is recorded as a domain event, which other parts of the system will react to (for example, a saga that reserves the stock of a placed order).

### Where it is used

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/event/OrderEvent.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/event/OrderEvent.java): the events of the order: `OrderPlaced`, `ShippingAddressChanged`, `OrderConfirmed`, `OrderRejected`, `OrderCancellationRequested` and `OrderCancelled`.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/DomainEvent.java](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/aggregate/DomainEvent.java): the interface every event implements.

### How it is used

- Each aggregate has a `sealed` event interface, so a `switch` over its events is exhaustive and the compiler flags any event that is not handled.
- Each event is a record named in the past tense after the business fact, made of value objects. The event that creates an order carries the data its consumers need; the others carry only the new values: `ProductUpdated` leaves empty the parts of the product that did not change.
- Events live in the `event/` subpackage of the domain layer. They are created only by the aggregate, from its new state, and their moment is the moment the aggregate was updated. Their factories are public because they live in another package, so an ArchUnit rule (`domainEventsAreOnlyCreatedByTheirAggregate`) fails the build when any other class calls a factory or a constructor of an event.
- Domain events are never published as they are: infrastructure maps each one to an integration event with its own schema, and stores it in a transactional outbox in the same transaction as the change ([Distributed systems](distributed-systems.md#transactional-outbox)).

### How to verify

1. In the same `jshell` session as above, print the events:

   ```java
   System.out.println(placed.event().orElseThrow());
   System.out.println(confirmed.event().orElseThrow());
   ```

   Expected: an `OrderPlaced[...]` with the order id, customer, lines, total, shipping address and moment, and an `OrderConfirmed[...]` with only the order id and the moment, which is the `updatedAt` of the confirmed order.

2. Create an event outside its aggregate, and run the architecture tests:

   ```bash
   cat > src/main/java/com/vromero/portfolio/order_service/order/application/TemporaryEventFactory.java <<'JAVA'
   package com.vromero.portfolio.order_service.order.application;
   import com.vromero.portfolio.order_service.order.domain.Order;
   import com.vromero.portfolio.order_service.order.domain.event.OrderConfirmed;
   class TemporaryEventFactory {
       OrderConfirmed confirmed(Order order) { return OrderConfirmed.of(order); }
   }
   JAVA

   ./gradlew architectureTest
   rm src/main/java/com/vromero/portfolio/order_service/order/application/TemporaryEventFactory.java
   ```

   Expected: `AggregateArchTest` fails on `domainEventsAreOnlyCreatedByTheirAggregate`, naming the call in `TemporaryEventFactory`.

## Value objects

### Overview

Every value with a rule, however simple, is a value object that validates itself on construction, so an invalid value can never exist. Value objects get their validation, public name and equality from shared base classes, so each one only declares what is specific to it.

### Where it is used

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain): the order domain value objects, for example `OrderId`, `CustomerId`, `OrderLines`, `OrderLine`, `Price`, `Quantity`, `Total`, `Address`, `PostalCode`, `ShippingCountry`, `CancellationReason` and `CreatedAt`.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain): the shared base classes (`Value`, `TextValue`, `ShortText`, `MediumText`, `LongText`, `Id`, `Money`) and validations (`Validations`, `Text`, `Uuid`, `Numbers`, `Lists`, `Instants`).
- [shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java](../../shared-kernel/src/architectureFixtures/java/com/vromero/portfolio/shared_kernel/architecture/ValueObjectArchRules.java): architecture rule for text value objects.

### How it is used

- Single-value value objects extend `Value<T>`, which normalizes and then validates the value on construction, and provides final `equals`, `hashCode` and `toString`.
- Text value objects extend `ShortText`, `MediumText` or `LongText`, so their maximum length is a platform-wide standard visible in their declaration. An architecture test fails the build if a text value object does not extend one of them.
- Identifiers extend `Id`, a version 4 UUID; two identifiers of different types are never equal.
- Composite value objects, such as `Address`, combine value objects and tell their parts to validate the rules that involve several of them (*Tell, Don't Ask*): `country.validatePostalCode(postalCode)`.
- Amounts of money extend `Money`, an amount and a currency that is never rounded: an amount with more decimals than its currency allows is rejected. Subclasses such as `Price` and `Total` add their own rules, and totals of different currencies cannot be added.
- Closed sets of values, such as the countries orders are shipped to, are enums.
- A value object validates its content, not its presence: `City.of(null)` returns `null`, and the holder (`Address`, `Order`) rejects a missing mandatory part with its own name. Optional parts, such as the region, need no null checks.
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
   import com.vromero.portfolio.order_service.order.domain.address.*;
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

Rejected values and operations that break a business rule throw domain exceptions with a stable error code, never generic exceptions. Messages use the public name of each value object, never a class name, so they do not expose the internal structure of the code.

### Where it is used

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainException.java](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/DomainException.java) and [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/InvalidValueException.java](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/InvalidValueException.java): the base classes.
- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain/](../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/domain): the generic exceptions (`RequiredValueException`, `BlankValueException`, `TooLongValueException`, `MultiLineValueException`, `InvalidUuidException`).
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/InvalidPostalCodeException.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/InvalidPostalCodeException.java) and [order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/UnsupportedCountryException.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/domain/address/UnsupportedCountryException.java): exceptions of the order domain.

### How it is used

- Every domain exception extends `DomainException`, which carries an error code (for example, `value.too-long`). Rejected values throw a subclass of `InvalidValueException`, and operations that the state of an aggregate does not allow throw a subclass of `BusinessRuleViolationException` (for example, `OrderStatusNotAllowedException`). There is one subclass per kind of error, which defines its code and message once. Rejected values also carry the public name of the value (`field()`), which the REST API returns so clients can point to it ([REST API](rest-api.md)).
- Each value object declares its public name with `@ValueObjectName("city")`. Validations and exceptions read the name from the value object itself.
- A rejected value keeps its name apart from the reason (`city` and `must not be blank`), and the message is composed from both. So the name can be changed without parsing the message: a value rejected in an element of a list is named after its position (`lines[1].quantity`, by `Lists.convert`), and the REST API names it as the JSON of the request (`messageNaming`). An error of the whole list is named after the list, without blaming any element (`lines`).
- Tests check the exception type, code, field and message of every rejection.

### How to verify

1. In the same `jshell` session as above, create invalid values:

   ```java
   import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;
   try { City.of(" "); } catch (InvalidValueException e) { System.out.println(e.code() + " | " + e.getMessage()); }
   try { City.of("x".repeat(101)); } catch (InvalidValueException e) { System.out.println(e.code() + " | " + e.getMessage()); }
   try { ShippingCountry.of("DE"); } catch (InvalidValueException e) { System.out.println(e.code() + " | " + e.getMessage()); }
   try { Address.of(AddressLine1.of("Calle de Alcala 42"), null, City.of("Madrid"), null, PostalCode.of("SW1A 1AA"), ShippingCountry.SPAIN); } catch (InvalidValueException e) { System.out.println(e.code() + " | " + e.getMessage()); }
   ```

   Expected:

   ```text
   value.blank | city must not be blank
   value.too-long | city must have at most 100 characters, but had 101
   value.unsupported-country | country is not supported for shipping: DE
   value.invalid-postal-code | postalCode is not valid for ES: SW1A 1AA
   ```

2. In the same session, convert a list of quantities whose second one is invalid, and name the rejected value in another way:

   ```java
   import com.vromero.portfolio.shared_kernel.domain.list.Lists;
   try { Lists.convert("lines", List.of(2, 0), Quantity::of); } catch (InvalidValueException e) { System.out.println(e.code() + " | " + e.field() + " | " + e.reason()); System.out.println(e.getMessage()); System.out.println(e.messageNaming("lines[1].units")); }
   ```

   Expected:

   ```text
   value.too-small | lines[1].quantity | must be at least 1, but was 0
   lines[1].quantity must be at least 1, but was 0
   lines[1].units must be at least 1, but was 0
   ```

## Related ADRs

- [ADR-0016: Value objects](../adrs/architecture/0016-value-objects.md)
- [ADR-0017: Shared kernel](../adrs/architecture/0017-shared-kernel.md)
- [ADR-0018: Identifiers](../adrs/architecture/0018-identifiers.md)
- [ADR-0025: Text sizes](../adrs/architecture/0025-text-sizes.md)
- [ADR-0026: Domain exceptions](../adrs/architecture/0026-domain-exceptions.md)
- [ADR-0027: Public names in error messages](../adrs/architecture/0027-public-names-in-error-messages.md)
- [ADR-0028: Immutable aggregates](../adrs/architecture/0028-immutable-aggregates.md)
- [ADR-0029: Operation results](../adrs/architecture/0029-operation-results.md)
- [ADR-0030: Domain events](../adrs/architecture/0030-domain-events.md)
- [ADR-0031: Idempotent operations](../adrs/architecture/0031-idempotent-operations.md)
- [ADR-0032: Time in the domain](../adrs/architecture/0032-time-in-the-domain.md)
- [ADR-0054: Missing values](../adrs/architecture/0054-missing-values.md)
- [ADR-0055: Restoring persisted values](../adrs/architecture/0055-restoring-persisted-values.md)
- [ADR-0056: Closed sets of values](../adrs/architecture/0056-closed-sets-of-values.md)
- [ADR-0059: Generated aggregate copies](../adrs/architecture/0059-generated-aggregate-copies.md)
- [ADR-0060: Integration events](../adrs/architecture/0060-integration-events.md)
- [ADR-0078: Transactional outbox](../adrs/architecture/0078-transactional-outbox.md)
- [ADR-0109: Partial updates](../adrs/architecture/0109-partial-updates.md)
