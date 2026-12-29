# ADR-0043: Application service input and output

## Status

Accepted

## Context

Application services are called by infrastructure adapters, such as REST controllers or message listeners ([ADR-0014](../0014-hexagonal-architecture.md)). If they receive domain objects, every adapter has to know and build the domain model, and conversion code is repeated in each of them. If they receive the raw format of a transport (for example, JSON text), the application layer has to know how every adapter encodes its data.

## Decision

- Application services receive their input as scalars and standard Java value types (`UUID`, `String`, `BigDecimal`, `int`, `Currency`, `Instant`, ...), never domain objects, with two exceptions:
  - Constants of domain enums that are not value objects of their own are received as the enum, as defined in [ADR-0065](0065-domain-enums-as-application-input.md).
  - Searches are received as a `Criteria` of the shared kernel ([ADR-0039](../0039-search-criteria.md)), built by the adapter. The types of `shared_kernel.domain.criteria` describe a search in general, not the model of an aggregate, so adapters do not need to know the domain to build them; which fields can be searched, and how their values are read, is decided by the white list of the use case, which the service applies with `criteria.validate(...)` before calling the read port ([ADR-0062](0062-search-field-white-lists.md)).
- They return the aggregate they create or change, as stored (for example, `PlaceOrder` returns the new `Order`, with its version), or scalars and standard Java value types when there is no aggregate to return. Returning the aggregate spares the caller a second read to build its response: with read replicas, that read could return a copy that does not have the change yet. Adapters convert the aggregate into their own format (for example, a REST response); they never change it.
- Converting the format of the input (for example, the text of a JSON field into a `UUID` or a `Currency`) is the job of the infrastructure adapter, which rejects malformed input before it reaches the application.
- The application service converts its input into value objects and lets the domain validate them. It does not validate on its own. Optional input needs no null checks: single-value factories return `null` for `null` ([ADR-0054](../0054-missing-values.md)), and the holder decides what is mandatory.
- Input that is not a single value (for example, the lines of an order) is a `record` of scalars in the folder of the use case ([ADR-0042](0042-application-services.md)). The record converts itself into value objects through package-private methods (for example, `Line.toRequestedLines(lines)`), so the service only orchestrates and adapters only see its data.
- Conversions keep missing items as `null`, through `ValueUtils.ofNullable`, so that the domain rejects them with its own error (for example, `lines[1] must not be null`).
- Data that the caller does not own is not received, but obtained by the use case (for example, the price of a product comes from the catalog, not from who places the order).
- Lists are converted with `Lists.convert(name, elements, converter)`, which also keeps missing elements as `null` and names a value rejected in an element after its position (for example, `lines[1].quantity must not be null`, [ADR-0027](../0027-public-names-in-error-messages.md)).

## Consequences

- Adapters do not build the domain model: they pass scalars and records in, and only read the aggregates they get back.
- The domain is the only place where input is validated, and errors always carry its codes and public names.
- Each new adapter only converts its transport format into standard Java types.
- Use cases with many inputs have long signatures. A record groups them only when they form a structure of their own, not just to shorten a signature.
- Searches are validated in two places: the shape of the search (page, size, number of values of an operator) when the adapter builds its `Criteria`, and its fields, operators and values by the white list of the use case. Both reject it with the codes and public names of the domain.

## Examples

### Good: Scalars in, a record for structured input, the stored aggregate out

```java
public Order place(UUID customerId, List<Line> lines, String line1, String line2, String city,
        String region, String postalCode, String country) {
    RequestedLines requested = Line.toRequestedLines(lines);
    OrderLines orderLines = await(productCatalog.findAvailable(requested.productIds())).toOrderLines(requested);
    Order order = Order.place(CustomerId.of(customerId), orderLines,
            toShippingAddress(line1, line2, city, region, postalCode, country), clock).value();
    return orderRepository.save(order);
}

public record Line(UUID productId, Integer quantity) {

    static RequestedLines toRequestedLines(List<Line> lines) {
        return RequestedLines.of(Lists.convert(OrderLines.NAME, lines, Line::toRequestedLine));
    }
}
```

### Good: A search received as the criteria of the shared kernel

```java
@Transactional(readOnly = true)
public Page<Order> search(Criteria criteria) {
    return orderQueryRepository.search(criteria.validate(SearchOrdersWhiteList.instance()));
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
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrders.java](../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/application/search/SearchOrders.java): a search received as a `Criteria` and validated by the white list of the use case.

## Related ADRs

- [ADR-0014: Hexagonal architecture](../0014-hexagonal-architecture.md)
- [ADR-0016: Value objects](../0016-value-objects.md)
- [ADR-0042: Application services](0042-application-services.md)
- [ADR-0045: Application service tests](../../testing/0045-application-service-tests.md)
- [ADR-0054: Missing values](../0054-missing-values.md)
- [ADR-0065: Domain enums as application input](0065-domain-enums-as-application-input.md)
- [ADR-0039: Search criteria](../0039-search-criteria.md)
- [ADR-0062: Search field white lists](0062-search-field-white-lists.md)
