# ADR-0070: Domain names in request paths

## Status

Accepted

## Context

The domain names every rejected value with its public name ([ADR-0027](../../../architecture/0027-public-names-in-error-messages.md)), and the API error responses carry it in `field` ([ADR-0046](0046-api-error-responses.md)). A request record names its fields after the JSON that clients send, which does not always match the domain: the changes of several stocks are `adjustments` in the JSON and `changes` in the domain. Paths differ too: the domain names the parts of an address by themselves (`city`), because it does not know that an address is the shipping address of an order, while the request that places an order has them inside `shippingAddress`. The same happens outside the body: the domain names the page of a search `criteria.page`, while the client sends the query parameter `page`. Returning the name of the domain points the client to a member that its request does not have.

Renaming the value objects after the JSON would tie the domain to one API, and building the JSON path in the domain would make it know the request. Errors of other kinds already carry a name of the request: Jackson gives the JSON path of a value of the wrong type, and controllers give the name of a header (`If-Match`).

## Decision

- The `field` of a value rejected by the domain is the name of the request that holds it: the JSON path of the body, or the name of a parameter of the query string, the path or the headers. Its `detail` names the value in the same way.
- The names that the domain gives in another way are declared with `@DomainName` (shared kernel, `spring` feature, [ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)), repeated once per target, where the value of the request is declared: on the record of the body for its members (`@DomainName(origin = "city", target = "shippingAddress.city")`), and on the parameter of the handler for a parameter of the query string, the path or the headers (`@DomainName(origin = "criteria.page", target = "page")`). Wherever it is declared, it means the same: the target is a name of the request, and the origin the names that the domain gives to its value, so a target may have several origins (`origin = {"price", "cost"}`).
- The names of a request are the JSON paths of its body and the names of the parameters of its handler. A parameter that receives the whole query string (`@RequestParam MultiValueMap`) has every name, since the parameters that will be sent are not known.
- Paths are written without positions. The name of the domain is looked up without them, by its longest mapped beginning, and its positions are put back in the same order in the lists of the target: with `origin = "lines.price", target = "lines.unitPrice"`, `lines[1].price.amount` becomes `lines[1].unitPrice.amount`. An origin also maps the names that start with it, so the parts of a value are not declared one by one.
- A name that the domain gives without a position is also translated into a member of a list, and the path has no position either: with `origin = "change", target = "adjustments.change"`, `change` becomes `adjustments.change`. It happens when the application service does not receive the list of the request, so the domain cannot tell which element was rejected.
- Only the differences are declared. A name without a mapping, or whose translation the request does not have (`criteria.page.value` with the parameter `page`, which has no parts), is returned as the domain gives it. A mapping that is missing after a field of the request is renamed is not detected by the handler: the end-to-end tests check the `field` of every rejection ([ADR-0051](../../../testing/0051-end-to-end-tests.md)), and a renamed field changes what they expect.
- A target that is not a name of the request, or an origin mapped twice in the same request (also once on the body and once on a parameter), is a programming error, which throws `IllegalStateException`.
- A rejected filter of a search is not translated by `@DomainName`: it is named as the parameter of its query string, `createdAt[lt]`, by `FilterParameter` ([ADR-0071](0071-search-query-string-syntax.md)), so that it is told apart from another filter on the same field.
- Only the handler of `InvalidValueException` translates, through `DomainFieldNames` or `FilterParameter`, and composes the detail with that name (`InvalidValueException.messageNaming`, [ADR-0026](../../../architecture/0026-domain-exceptions.md)). `Problems.ofField` does not translate: the other errors with a `field` already carry a name of the request.

## Consequences

- Clients get the name of the member they sent, also when the domain names or nests it in another way, and its position when the domain knows it.
- The domain and the requests keep their own names, and the mapping of each value is declared in one place, next to the declaration of the value in the request.
- The body, the path, the query string and the headers are translated by the same rule.
- A name that the handler cannot find in the request is returned as the domain gives it, so a missing mapping is only detected by the expectations of the end-to-end tests.
- Mappings are text: a target is checked against the request when the mappings of its handler are first read, not when it is compiled. A target on a parameter that receives the whole query string cannot be checked.
- A record reused as a part of several bodies is mapped in each of them, since a target is a path from the root of the body.

## Examples

### Good: The paths that differ, declared on the record of the body

```java
@DomainName(origin = "total", target = "lines")
@DomainName(origin = "city", target = "shippingAddress.city")
public record PlaceOrderRequest(List<PlaceOrderLineRequest> lines, ShippingAddressRequest shippingAddress) { }
```

```json
{
  "status": 400,
  "detail": "shippingAddress.city must not be blank",
  "code": "value.blank",
  "field": "shippingAddress.city"
}
```

### Good: The parameters that the domain names in another way, declared on them

```java
@GetMapping("/orders")
public PageResponse<OrderResponse> search(
        @RequestParam @DomainName(origin = "criteria.sort.field", target = "sort") MultiValueMap<String, String> params,
        @RequestParam(defaultValue = "0") @DomainName(origin = "criteria.page", target = "page") Integer page) { ... }
```

```json
{
  "status": 400,
  "detail": "page must not be negative: -1",
  "code": "criteria.page.negative",
  "field": "page"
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
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderRequest.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderRequest.java): values nested in the JSON and a calculated value.
- [inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/api/rest/adjust/AdjustStocksRequest.java](../../../../../inventory-service/src/main/java/com/vromero/portfolio/inventory_service/adjustment/infrastructure/api/rest/adjust/AdjustStocksRequest.java): a renamed list.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/get/GetOrderController.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/get/GetOrderController.java): the id of the path, which the domain names `orderId`, mapped on its parameter.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainFieldNamesTest.java](../../../../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/DomainFieldNamesTest.java): mappings declared on the body, on parameters of the query string and the path, and on both in the same request.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java](../../../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/PlaceOrderEndToEndTest.java): the translated `field` and `detail` of every rejection.

## Related ADRs

- [ADR-0027: Public names in error messages](../../../architecture/0027-public-names-in-error-messages.md)
- [ADR-0026: Domain exceptions](../../../architecture/0026-domain-exceptions.md)
- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0050: Request DTOs](0050-request-dtos.md)
- [ADR-0051: End-to-end tests](../../../testing/0051-end-to-end-tests.md)
- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0071: Search query string syntax](0071-search-query-string-syntax.md)
