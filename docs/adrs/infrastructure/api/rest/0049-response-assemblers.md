# ADR-0049: Response assemblers

## Status

Accepted

## Context

Application services return the aggregates they create or change ([ADR-0043](../../../architecture/application/0043-application-service-input-and-output.md)), and REST adapters convert them into their own format. Serializing domain objects directly would tie the JSON to the domain model: renaming a value object would break clients, and internal parts, such as the version, would leak into the body. If each controller converts the aggregate on its own, the same order is answered in different ways by different endpoints, and the conversion of shared parts (an address, an amount) is repeated.

## Decision

- A REST API never serializes domain objects. Every response is a `record` of standard Java types: `UUID` for identifiers, `String` for texts, enum names and codes (for example, the ISO 3166-1 code of a country), `Instant` for moments, `BigDecimal` for decimals, written as JSON strings ([ADR-0053](0053-json-types.md)), and `MoneyResponse` for amounts. Optional parts that the domain object does not have are `null`.
- The version of an aggregate is never in the body: it travels in the `ETag` header ([ADR-0048](0048-etags-and-conditional-requests.md)).
- Responses are built by a `<Object>ResponseAssembler`: a `final` class with a private constructor and a single static method, `toResponse(object)`, in the `infrastructure/api/rest/` package of the domain, shared by the endpoints of every use case ([ADR-0068](0068-rest-adapter-packages.md)).
- Every aggregate has its assembler, and so does every composite value object that can appear in more than one response (for example, an order line or an address). The assembler of the aggregate delegates to them, so each part is answered in the same way everywhere.
- Building blocks shared by every microservice are built by the shared kernel (`spring` feature, [ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)): `MoneyResponse.of(money)` for amounts and `PageResponse.of(page, assembler)` for pages of search results.
- Response records have no conversion methods: the conversion lives only in the assembler. The records of the shared kernel are the exception, since they cannot know the assemblers of the microservices.
- Every assembler has a unit test. Its checks live in `<Response>Assertions.assertRepresents(domainObject, response)` ([ADR-0021](../../../testing/0021-custom-assertions.md)), which compares every field with the domain object and expects `null` for the optional parts it does not have. `MoneyResponseAssertions` lives in the test fixtures of the shared kernel.

## Consequences

- The JSON of a resource is defined in one place and is the same in every endpoint that answers it.
- The domain model can change without changing the API, as long as the assembler keeps the response.
- Composite value objects can be reused by new responses without converting them again.
- Every response adds a record, an assembler, an assertions class and a test.

## Examples

### Good: The aggregate assembler delegates to the assemblers of its parts

```java
public final class OrderResponseAssembler {

    private OrderResponseAssembler() {
    }

    public static OrderResponse toResponse(Order order) {
        return new OrderResponse(order.id().value(), order.customerId().value(), order.status().name(),
                order.lines().value().stream().map(OrderLineResponseAssembler::toResponse).toList(),
                MoneyResponse.of(order.total()), AddressResponseAssembler.toResponse(order.shippingAddress()),
                ValueUtils.ofNullable(order.cancellationReason(), CancellationReason::value), ...);
    }
}

@Test
void representsEveryPartOfTheOrder() {
    Order order = OrderMother.random();

    assertRepresents(order, OrderResponseAssembler.toResponse(order));
}
```

### Bad: The controller answers the aggregate

```java
@GetMapping("/orders/{id}")
public Order get(@PathVariable UUID id) { ... }   // the JSON follows the domain model, version included
```

### Bad: Each controller converts the aggregate on its own

```java
return new OrderResponse(order.id().value(), ...);   // repeated, and soon different, in every controller
```

### Bad: The version in the body

```java
public record OrderResponse(UUID id, ..., long version) { }   // it belongs in the ETag
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/OrderResponseAssembler.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/OrderResponseAssembler.java): the assembler of an aggregate, delegating to the assemblers of its parts.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/AddressResponseAssembler.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/AddressResponseAssembler.java): the assembler of a reusable composite value object, with optional parts.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/PageResponse.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/PageResponse.java): a shared building block that receives the assembler of its items.
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/api/rest/OrderResponseAssertions.java](../../../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/assertions/order/api/rest/OrderResponseAssertions.java): the assertions that check a response against its domain object.

## Related ADRs

- [ADR-0053: JSON types](0053-json-types.md)
- [ADR-0043: Application service input and output](../../../architecture/application/0043-application-service-input-and-output.md)
- [ADR-0047: REST API conventions](0047-rest-api-conventions.md)
- [ADR-0048: ETags and conditional requests](0048-etags-and-conditional-requests.md)
- [ADR-0014: Hexagonal architecture](../../../architecture/0014-hexagonal-architecture.md)
- [ADR-0017: Shared kernel](../../../architecture/0017-shared-kernel.md)
- [ADR-0021: Custom assertions](../../../testing/0021-custom-assertions.md)
- [ADR-0068: REST adapter packages](0068-rest-adapter-packages.md)
