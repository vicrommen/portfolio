# ADR-0050: Request DTOs

## Status

Accepted

## Context

Application services receive scalars and standard Java types, and the domain is the only place where input is validated ([ADR-0043](../../../architecture/application/0043-application-service-input-and-output.md)). A REST adapter still has to read the body of a request into something. Reading it into domain objects would tie the JSON to the domain model and validate it during deserialization, with errors that do not carry the domain codes. Validating it again in the adapter (for example, with Bean Validation) would duplicate the rules of the domain with different codes and messages. Primitive fields would turn a missing value into a default one (`0`, `false`) that the domain cannot tell apart from a real value.

## Decision

- The body of a REST request is always read into a `record` of the infrastructure layer, never into a domain object or a `Map`.
- Naming: the request of a use case is `<UseCase>Request` (`PlaceOrderRequest`), its own parts are `<UseCase><Part>Request` (`PlaceOrderLineRequest`), and parts that other requests can reuse are `<Part>Request` (`ShippingAddressRequest`).
- When the whole body of a use case is a reusable part, that part is the request: it is not copied or wrapped in a `<UseCase>Request` (`PATCH /orders/{id}/shipping-address` reads a `ShippingAddressRequest`).
- Fields have standard nullable types only (`UUID`, `String`, `Integer`, `BigDecimal`, `Currency`, lists and other request records), never primitives.
- Requests are not validated: no Bean Validation annotations and no checks of their own. Missing fields are `null`, and the domain rejects them with its code and public name. The only annotation of their components is `@DomainName`, on those whose JSON name differs from the name the domain gives their value, so that its errors name the member of the request ([ADR-0070](0070-domain-names-in-request-paths.md)).
- The only errors raised while reading a request are those of its format, detected by Jackson (a malformed UUID, an unknown currency, a value of another JSON type, [ADR-0053](0053-json-types.md)). They are answered with `400 request.invalid-format` and the JSON path in `field`; a body that is not valid JSON is answered with `400 request.malformed-body` ([ADR-0046](0046-api-error-responses.md)).
- Unlike responses ([ADR-0049](0049-response-assemblers.md)), request records may have package-private methods that convert them into the input of their use case (`PlaceOrderLineRequest.toLines`). Conversions keep missing items as `null` with `ValueUtils.ofNullable`, and a missing nested object is passed on with every part missing (`ShippingAddressRequest.EMPTY`), so that the domain names the missing part.
- Amounts are received as `MoneyRequest` (shared kernel, `spring` feature, [ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)), which has the shape of `MoneyResponse`, so that a client can send back an amount as it received it: the amount is a JSON string, never a number ([ADR-0053](0053-json-types.md)).
- Every request record lives in the package of the use case that reads it, or in `rest/` if several do ([ADR-0068](0068-rest-adapter-packages.md)), and has an object mother in the matching folder of `utils/mothers/<domain>/api/rest/` ([ADR-0020](../../../testing/0020-object-mothers.md)), with a `from(<domain object>)` method that builds it from valid domain data. Its conversion methods have unit tests: every part is kept, a missing list is `null` and a missing item stays at its position.

## Consequences

- Every rule is checked once, by the domain, and every error carries its codes and public names.
- Clients get the same error for a missing field whether they leave it out or send `null`.
- The JSON of a request is decoupled from the domain model.
- A request that is incomplete in many fields is rejected one field at a time, as the domain finds them.

## Examples

### Good: Nullable fields and a conversion that keeps missing items

```java
public record PlaceOrderLineRequest(UUID productId, String productName, MoneyRequest unitPrice, Integer quantity) {

    static List<Line> toLines(List<PlaceOrderLineRequest> lines) {
        return ValueUtils.ofNullable(lines,
                all -> all.stream().map(line -> ValueUtils.ofNullable(line, PlaceOrderLineRequest::toLine)).toList());
    }
}
```

### Bad: Validation in the request

```java
public record PlaceOrderLineRequest(@NotNull UUID productId, @Positive Integer quantity) { }   // rules and codes duplicated
```

### Bad: A reusable part copied into the request of a use case

```java
public record ChangeShippingAddressRequest(String line1, String line2, String city, String region,
        String postalCode, String country) { }   // the same fields as ShippingAddressRequest
```

### Bad: A primitive field

```java
public record PlaceOrderLineRequest(UUID productId, int quantity) { }   // a missing quantity arrives as 0
```

### Bad: A domain object as the body

```java
@PostMapping("/orders")
public ResponseEntity<OrderResponse> place(@RequestBody OrderLines lines) { ... }
```

## Real world examples

- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderRequest.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderRequest.java): the request of a use case, with a missing nested object passed on with every part missing.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderLineRequest.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderLineRequest.java): a part that converts itself into the input of the use case.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/MoneyRequest.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/MoneyRequest.java): a shared request part.
- [order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderLineRequestTest.java](../../../../../order-service/src/test/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderLineRequestTest.java): the tests of a conversion.

## Related ADRs

- [ADR-0053: JSON types](0053-json-types.md)
- [ADR-0043: Application service input and output](../../../architecture/application/0043-application-service-input-and-output.md)
- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0047: REST API conventions](0047-rest-api-conventions.md)
- [ADR-0049: Response assemblers](0049-response-assemblers.md)
- [ADR-0016: Value objects](../../../architecture/0016-value-objects.md)
- [ADR-0017: Shared kernel](../../../architecture/0017-shared-kernel.md)
- [ADR-0020: Object mothers](../../../testing/0020-object-mothers.md)
- [ADR-0068: REST adapter packages](0068-rest-adapter-packages.md)
- [ADR-0070: Domain names in request paths](0070-domain-names-in-request-paths.md)
