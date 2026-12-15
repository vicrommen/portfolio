# ADR-0070: Domain names in request paths

## Status

Accepted

## Context

The domain names every rejected value with its public name ([ADR-0027](../../../architecture/0027-public-names-in-error-messages.md)), and the API error responses carry it in `field` ([ADR-0046](0046-api-error-responses.md)). A request record names its fields after the JSON that clients send, which does not always match the domain: the unit price of a line is `unitPrice` in the JSON and `price` in the domain. Returning the name of the domain points the client to a member that its request does not have.

Renaming the value objects after the JSON would tie the domain to one API, and building the JSON path in the domain would make it know the request. Errors of other kinds already carry a name of the request: Jackson gives the JSON path of a value of the wrong type, and controllers give the name of a header (`If-Match`).

## Decision

- The `field` of a value rejected by the domain is the JSON path of the body of the request, and its `detail` names the value in the same way.
- A component of a request record whose JSON name differs from the name the domain gives its value is annotated with `@DomainName` (shared kernel, `spring` feature, [ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)), with the names the domain gives it: `@DomainName("price") MoneyRequest unitPrice`. Components with the same name in both are not annotated.
- A component has one JSON name and may have several domain names (`@DomainName({"price", "cost"})`), when the domain names the value differently depending on where it ends up. Two components of the same record never declare the same domain name: it is a programming error, which throws `IllegalStateException`.
- The name is translated one segment at a time, walking the type of the `@RequestBody` of the handler that served the request, so an annotation applies wherever its record appears. Positions are kept: `lines[1].price.amount` becomes `lines[1].unitPrice.amount`.
- The name is returned as the domain gives it when the request has no body, or when one of its segments is not in the body (for example, a value calculated by the domain or the criteria of a search). A missing mapping never turns the error into another one.
- Only the handler of `InvalidValueException` translates, through `DomainFieldNames`, and composes the detail with that name (`InvalidValueException.messageNaming`, [ADR-0026](../../../architecture/0026-domain-exceptions.md)). `Problems.ofField` does not translate: the other errors with a `field` already carry a name of the request.

## Consequences

- Clients get the name and the position of the member they sent, also when the domain names it in another way.
- The domain and the request records keep their own names, and the mapping is declared next to the field it maps.
- Only the differences are declared; a component that is renamed without an annotation is reported with the name of the domain.
- A name that cannot be found in the body is returned as it is, so a missing or wrong annotation is not detected by the handler: the end-to-end tests check the `field` of every rejection ([ADR-0051](../../../testing/0051-end-to-end-tests.md)).
- The names of each record are read by reflection once, and cached.

## Examples

### Good: Only the component whose names differ is annotated

```java
public record PlaceOrderLineRequest(UUID productId, String productName,
        @DomainName("price") MoneyRequest unitPrice, Integer quantity) { }
```

```json
{
  "status": 400,
  "detail": "lines[0].unitPrice must not be negative: -1.00",
  "code": "value.negative",
  "field": "lines[0].unitPrice"
}
```

### Bad: The domain named after the JSON

```java
@ValueObjectName("unitPrice")   // the domain renamed to match one API
public final class Price extends Money { ... }
```

### Bad: Translating every field of the error responses

```java
ProblemDetail ofField(..., String field, ...) {
    problem.setProperty(FIELD, domainFieldNames.toRequestPath(field, request));   // also the JSON paths of Jackson and the headers
}
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainName.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainName.java): the annotation.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainFieldNames.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainFieldNames.java): the translation, segment by segment.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderLineRequest.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderLineRequest.java): an annotated component.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): the translated `field` and `detail` of every rejection.

## Related ADRs

- [ADR-0027: Public names in error messages](../../../architecture/0027-public-names-in-error-messages.md)
- [ADR-0026: Domain exceptions](../../../architecture/0026-domain-exceptions.md)
- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0050: Request DTOs](0050-request-dtos.md)
- [ADR-0051: End-to-end tests](../../../testing/0051-end-to-end-tests.md)
- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
