# ADR-0043: Application service input and output

## Status

Accepted

## Context

Application services are called by infrastructure adapters, such as REST controllers or message listeners ([ADR-0014](../0014-hexagonal-architecture.md)). If they receive domain objects, every adapter has to know and build the domain model, and conversion code is repeated in each of them. If they receive the raw format of a transport (for example, JSON text), the application layer has to know how every adapter encodes its data.

## Decision

- Application services receive their input as scalars and standard Java value types (`UUID`, `String`, `BigDecimal`, `int`, `Currency`, `Instant`, ...), never domain objects.
- They return the aggregate they create or change, as stored (for example, `PlaceOrder` returns the new `Order`, with its version), or scalars and standard Java value types when there is no aggregate to return. Returning the aggregate spares the caller a second read to build its response: with read replicas, that read could return a copy that does not have the change yet. Adapters convert the aggregate into their own format (for example, a REST response); they never change it.
- Converting the format of the input (for example, the text of a JSON field into a `UUID` or a `Currency`) is the job of the infrastructure adapter, which rejects malformed input before it reaches the application.
- The application service converts its input into value objects and lets the domain validate them. It does not validate on its own. Optional input needs no null checks: single-value factories return `null` for `null` ([ADR-0016](../0016-value-objects.md)), and the holder decides what is mandatory.
- Input that is not a single value (for example, the lines of an order) is a `record` of scalars in the folder of the use case ([ADR-0042](0042-application-services.md)). The record converts itself into value objects through package-private methods (for example, `Line.toOrderLines(lines)`), so the service only orchestrates and adapters only see its data.
- Constants of a domain enum that is not a value object of its own (for example, the operator of a search filter) are received as their exact name, as text, and read with `Enums.of(name, type, text)` of the shared kernel: it returns `null` for `null` and rejects any other unknown text with `value.unknown`, named after the value. So the domain validates them like any other input, and adapters never depend on domain enums.
- Conversions keep missing items as `null`, through `ValueUtils.ofNullable`, so that the domain rejects them with its own error (for example, `lines[1] must not be null`).

## Consequences

- Adapters do not build the domain model: they pass scalars and records in, and only read the aggregates they get back.
- The domain is the only place where input is validated, and errors always carry its codes and public names.
- Each new adapter only converts its transport format into standard Java types.
- Use cases with many inputs have long signatures. A record groups them only when they form a structure of their own, not just to shorten a signature.

## Examples

### Good: Scalars in, a record for structured input, the stored aggregate out

```java
public Order place(UUID customerId, List<Line> lines, String line1, String line2, String city,
        String region, String postalCode, String country) {
    Order order = Order.place(CustomerId.of(customerId), Line.toOrderLines(lines),
            toShippingAddress(line1, line2, city, region, postalCode, country), clock).value();
    return orderRepository.save(order);
}

public record Line(UUID productId, String productName, BigDecimal unitPrice, Currency currency, int quantity) {

    static OrderLines toOrderLines(List<Line> lines) { ... }
}
```

### Bad: Domain objects in, and parsing in the application layer

```java
public Order place(CustomerId customerId, OrderLines lines, Address address) { ... }

Currency currency = Currency.getInstance(text);   // the adapter's job, and not a domain error
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/PlaceOrder.java): scalar input, the stored aggregate as output, and the conversion of the address.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/Line.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/place/Line.java): a record of scalars that converts itself into value objects.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchFilter.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchFilter.java): a record that receives an enum as text and reads it with `Enums.of`.

## Related ADRs

- [ADR-0014: Hexagonal architecture](../0014-hexagonal-architecture.md)
- [ADR-0016: Value objects](../0016-value-objects.md)
- [ADR-0042: Application services](0042-application-services.md)
- [ADR-0045: Application service tests](../../testing/0045-application-service-tests.md)
