# ADR-0070: Domain names in request paths

## Status

Accepted

## Context

The domain names every rejected value with its public name ([ADR-0027](../../../architecture/0027-public-names-in-error-messages.md)), and the API error responses carry it in `field` ([ADR-0046](0046-api-error-responses.md)). A request record names its fields after the JSON that clients send, which does not always match the domain: the unit price of a line is `unitPrice` in the JSON and `price` in the domain. Paths differ too: the domain names the parts of an address by themselves (`city`), because it does not know that an address is the shipping address of an order, while the request that places an order has them inside `shippingAddress`. Returning the name of the domain points the client to a member that its request does not have.

Renaming the value objects after the JSON would tie the domain to one API, and building the JSON path in the domain would make it know the request. Errors of other kinds already carry a name of the request: Jackson gives the JSON path of a value of the wrong type, and controllers give the name of a header (`If-Match`).

## Decision

- The `field` of a value rejected by the domain is the JSON path of the body of the request, and its `detail` names the value in the same way.
- The record of a body declares the paths that the domain names in another way with `@DomainName` (shared kernel, `spring` feature, [ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)), repeated once per target: `@DomainName(origin = "city", target = "shippingAddress.city")`. The target is a JSON path of the body, and the origin the names that the domain gives to its value, so a target may have several origins (`origin = {"price", "cost"}`).
- Paths are written without positions. The name of the domain is looked up without them, by its longest mapped beginning, and its positions are put back in the same order in the lists of the target: with `origin = "lines.price", target = "lines.unitPrice"`, `lines[1].price.amount` becomes `lines[1].unitPrice.amount`. An origin also maps the names that start with it, so the parts of a value are not declared one by one.
- Only the differences are declared. A name without a mapping must be a path of the body as it is (`lines[0].quantity`).
- A name that is neither mapped nor a path of the body is a programming error: a field of the request was renamed, or a value of the domain was not mapped (for example, one that the domain calculates, such as `total`). The translation fails, so it is detected by the end-to-end tests, which check the `field` of every rejection ([ADR-0051](../../../testing/0051-end-to-end-tests.md)). A target that is not a path of the record, or an origin mapped twice, is a programming error too.
- A request without body is not translated: its names are returned as the domain gives them (for example, the criteria of a search).
- Only the handler of `InvalidValueException` translates, through `DomainFieldNames`, and composes the detail with that name (`InvalidValueException.messageNaming`, [ADR-0026](../../../architecture/0026-domain-exceptions.md)). `Problems.ofField` does not translate: the other errors with a `field` already carry a name of the request.

## Consequences

- Clients get the name and the position of the member they sent, also when the domain names or nests it in another way.
- The domain and the request records keep their own names, and the mapping of each body is declared in one place, on its record.
- Renaming a field of a request without mapping it breaks the end-to-end tests of its rejections, instead of returning a wrong `field`.
- Mappings are text: a target is checked against the record when it is first read, not when it is compiled.
- A record reused as a part of several bodies is mapped in each of them, since a target is a path from the root of the body.

## Examples

### Good: The paths that differ, declared on the record of the body

```java
@DomainName(origin = "lines.price", target = "lines.unitPrice")
@DomainName(origin = "city", target = "shippingAddress.city")
public record PlaceOrderRequest(List<PlaceOrderLineRequest> lines, ShippingAddressRequest shippingAddress) { }
```

```json
{
  "status": 400,
  "detail": "lines[1].unitPrice must not be negative: -1.00",
  "code": "value.negative",
  "field": "lines[1].unitPrice"
}
```

### Bad: The domain named after the JSON

```java
@ValueObjectName("unitPrice")   // the domain renamed to match one API
public final class Price extends Money { ... }
```

### Bad: A name that is not in the body returned as it is

```json
{ "field": "total" }   // the request has no total: the client cannot find it
```

### Bad: Translating every field of the error responses

```java
ProblemDetail ofField(..., String field, ...) {
    problem.setProperty(FIELD, domainFieldNames.toRequestPath(field, request));   // also the JSON paths of Jackson and the headers
}
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainName.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainName.java): the annotation.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainFieldNames.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainFieldNames.java): the translation.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderRequest.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderRequest.java): a renamed value, values nested in the JSON and a calculated value.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): the translated `field` and `detail` of every rejection.

## Related ADRs

- [ADR-0027: Public names in error messages](../../../architecture/0027-public-names-in-error-messages.md)
- [ADR-0026: Domain exceptions](../../../architecture/0026-domain-exceptions.md)
- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0050: Request DTOs](0050-request-dtos.md)
- [ADR-0051: End-to-end tests](../../../testing/0051-end-to-end-tests.md)
- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
