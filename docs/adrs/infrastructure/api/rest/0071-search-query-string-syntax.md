# ADR-0071: Search query string syntax

## Status

Accepted

## Context

A search receives its criteria ([ADR-0039](../../../architecture/0039-search-criteria.md)): filters with an operator and one or several values, sorts with a direction, and a page with its size. A `GET` has no body, so they travel in the query string, and every endpoint of every microservice must read them in the same way, so that clients learn the syntax once.

The syntax must say which operator each filter uses, allow several filters on the same field (a range of dates), several values for one filter and several sorts in order, and be readable when typed by hand. Its errors must name the parameter that the client wrote, not the name that the domain gives to the value.

## Decision

- A filter is `field[operator]=value`, with the operator in lowercase: `eq`, `ne`, `gt`, `gte`, `lt`, `lte`, `contains`, `in`, `nin`, `between`.
  - `in` and `nin` repeat the parameter once per value: `status[in]=CONFIRMED&status[in]=CANCELLED`.
  - `between` separates its two values by a comma: `createdAt[between]=2026-01-01T00:00:00Z,2026-02-01T00:00:00Z`. In any other operator, a comma is part of the value.
  - Every filter must be met, also several on the same field: `createdAt[gt]=...&createdAt[lt]=...`.
- A sort is `sort=field` or `sort=field,asc|desc`, with the direction in lowercase and ascending by default. It is repeated once per sort, in their order, and the id ascending always comes last ([ADR-0063](../../database/0063-stable-search-order.md)).
- The page is `page`, from `0`, and its size is `size`, `20` by default.
- Any other parameter is rejected: an unknown parameter is not ignored, so a typo never answers a search without its filter.
- The syntax is read by `CriteriaQueryString.parse(parameters, page, size)` (shared kernel, `spring` feature, [ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)), which builds the `Criteria`. `FilterParameter` is the only place that knows how a filter is written (`field[operator]`), both to read it and to name it in an error.
- The controller receives the whole query string as a `@RequestParam MultiValueMap<String, String>`, and `page` and `size` as `@RequestParam int` with their defaults. It maps the names of the domain to them with `@DomainName` on those parameters ([ADR-0070](0070-domain-names-in-request-paths.md)): `criteria.page` to `page`, `criteria.size` to `size` and `criteria.sort.field` to `sort`.
- Errors ([ADR-0046](0046-api-error-responses.md)):
  - A parameter that breaks the syntax (unknown, a filter without operator, an unknown operator or one in capitals, a malformed sort) is rejected by the parser with `400` `request.invalid-format`, naming the parameter as it was sent in `field`: `status[EQ]`, `color`, `sort`.
  - The rules of the criteria (the number of values of an operator, the page, the size) and those of the white list of the use case (the fields, operators and values it accepts, [ADR-0062](../../../architecture/application/0062-search-field-white-lists.md)) are left to the domain, which rejects them with their own codes. A rejected filter is named as its parameter (`createdAt[lt]`), so that it is told apart from another filter on the same field.
- The brackets are accepted without encoding, as `curl -g` and people typing URLs send them: `QueryStringBracketsCustomizer` lets Tomcat accept `[` and `]` in the query string, and `ApiRestAutoConfiguration` registers it in every microservice that runs on Tomcat.
- The answer is `200` with a `PageResponse` of the responses of the items, without an `ETag` ([ADR-0048](0048-etags-and-conditional-requests.md)).

## Consequences

- Every search of every microservice has the same syntax, defaults and errors, and a controller only declares its parameters.
- Clients write the operator next to the field, so a range on one field and a list of values need no other convention.
- Errors name what the client wrote, including the operator of the filter.
- Tomcat is configured to accept the brackets unencoded, which the URL standard does not allow; a microservice on another server needs its own configuration.
- A value of a filter that contains a comma cannot be used with `between`, whose separator is the comma.

## Examples

### Good: Filters, a sort and a page in the query string

```text
GET /api/v1/orders?customerId[eq]=0b6c...&status[in]=CONFIRMED&status[in]=CANCELLED&sort=createdAt,desc&page=1&size=10
```

### Good: A controller that only declares the parameters of the search

```java
@GetMapping("/orders")
public PageResponse<OrderResponse> search(
        @RequestParam @DomainName(origin = "criteria.sort.field", target = "sort")
        MultiValueMap<String, String> parameters,
        @RequestParam(defaultValue = "0") @DomainName(origin = "criteria.page", target = "page") int page,
        @RequestParam(defaultValue = "20") @DomainName(origin = "criteria.size", target = "size") int size) {
    Page<Order> orders = searchOrders.search(CriteriaQueryString.parse(parameters, page, size));
    return PageResponse.of(orders, OrderResponseAssembler::toResponse);
}
```

### Good: A rejected filter named as its parameter

```json
{
  "status": 400,
  "detail": "createdAt[lt] must be an ISO-8601 instant, such as 2026-01-01T00:00:00Z, but was yesterday",
  "code": "value.invalid-instant",
  "field": "createdAt[lt]"
}
```

### Bad: A filter without operator, or a syntax of its own per endpoint

```text
GET /api/v1/orders?status=CONFIRMED                  # rejected: request.invalid-format, field status
GET /api/v1/orders?filter=status:eq:CONFIRMED        # another syntax for the same search
```

### Bad: An unknown parameter ignored

```text
GET /api/v1/orders?staus[eq]=CONFIRMED               # answering every order hides the typo
```

### Bad: Reading the query string in each controller

```java
@GetMapping("/orders")
public PageResponse<OrderResponse> search(@RequestParam(required = false) String status,
        @RequestParam(required = false) Instant createdAfter) { ... }   // one parameter per filter and operator
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/CriteriaQueryString.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/CriteriaQueryString.java): reads the syntax into the criteria.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/FilterParameter.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/FilterParameter.java): the only place that knows how a filter is written.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/search/SearchOrdersController.java](../../../../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/search/SearchOrdersController.java): a search endpoint.
- [order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/SearchOrdersEndToEndTest.java](../../../../../order-service/src/endToEndTest/java/com/vromero/portfolio/order_service/order/SearchOrdersEndToEndTest.java): every part of the syntax and its errors, through the API.

## Related ADRs

- [ADR-0039: Search criteria](../../../architecture/0039-search-criteria.md)
- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0047: REST API conventions](0047-rest-api-conventions.md)
- [ADR-0048: ETags and conditional requests](0048-etags-and-conditional-requests.md)
- [ADR-0062: Search field white lists](../../../architecture/application/0062-search-field-white-lists.md)
- [ADR-0063: Stable search order](../../database/0063-stable-search-order.md)
- [ADR-0070: Domain names in request paths](0070-domain-names-in-request-paths.md)
- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
