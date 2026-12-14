# ADR-0047: REST API conventions

## Status

Accepted

## Context

Every microservice exposes a REST API. If each one chooses its own paths and versioning, clients have to learn the rules of every service, and an incompatible change to an endpoint breaks its existing clients.

The JSON types of the values are part of the same contract. Many clients (JavaScript, for example) read every JSON number as a binary floating point number, which rounds decimals: `12.50` is read as `12.5`, and some amounts cannot be represented exactly. And Jackson, by default, converts silently between types: `"2"` is read as the integer 2, `123` as the text `"123"`, and before it was configured a quantity of `1.5` was truncated to 1. A client that sends a value of the wrong type gets an answer that hides its mistake.

## Decision

- Every path of a REST API starts with its major version: `/api/v1`.
- Controllers of version 1 extend `ApiV1Controller` (shared kernel, `spring` feature), which sets the `/api/v1` root path with a class-level `@RequestMapping`.
- Controllers never declare a class-level `@RequestMapping`, which would replace the one of their parent: they declare the path of their resource on each handler method (`@PostMapping("/orders")`).
- Resources are named in plural lowercase kebab-case (`/orders`), and a single resource is identified by its id in the path (`/orders/{id}`).
- An incompatible change is published under the next version (`/api/v2`), with its own parent controller; the previous version stays available until its clients have moved.
- Errors follow [ADR-0046](0046-api-error-responses.md).
- Every value has one JSON type, in requests and responses alike:
  - Decimals (`BigDecimal`) are JSON strings in plain notation (`"12.50"`, never `12.5` or `"1.25E+1"`), so that no client rounds them. Amounts are no exception: they are a decimal and a currency (`MoneyRequest`, `MoneyResponse`).
  - Integers are JSON numbers, texts are JSON strings and booleans are JSON booleans.
  - A value of another JSON type is rejected, never converted: a decimal sent as a number, `"2"` or `1.5` for an integer, `123` or `true` for a text, `"true"` or `1` for a boolean. It is answered as a value of the wrong type, with its JSON path in `field` ([ADR-0046](0046-api-error-responses.md)).
  - Unknown members are ignored, so that a client can send a body written for a later version of the API.
- These JSON types are applied by `ApiJsonMapperBuilderCustomizer` (shared kernel, `spring` feature), registered by `ApiRestAutoConfiguration` in the mapper that Spring Boot builds. Request and response records declare decimals as `BigDecimal`, never as `String`, and microservices do not configure Jackson on their own.

## Consequences

- Every API is versioned and laid out in the same way, so a client of one service already knows the others.
- The version of an endpoint is set in a single place.
- The compiler does not prevent a class-level `@RequestMapping` in a controller: it is a review rule.
- Every microservice reads and writes values in the same way, without configuring Jackson, and a client never loses precision in a decimal.
- Clients must send decimals as strings: a JSON number for an amount is rejected.
- The JSON types are tested once, in the shared kernel. Each microservice only checks that they reach its mapper.

## Examples

### Good: The controller extends the version and maps its resource on the method

```java
@RestController
public class PlaceOrderController extends ApiV1Controller {

    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> place(@RequestBody PlaceOrderRequest request) { ... }
}
```

### Bad: A class-level mapping that replaces the version

```java
@RestController
@RequestMapping("/orders")
public class PlaceOrderController extends ApiV1Controller { ... }   // served at /orders, not /api/v1/orders
```

### Bad: The version written in every controller

```java
@PostMapping("/api/v1/orders")
```

### Good: A decimal declared as a decimal, written as a string by the shared configuration

```java
public record MoneyResponse(BigDecimal amount, String currency) { ... }   // {"amount": "12.50", "currency": "EUR"}
```

### Bad: A decimal converted to text by hand, or read from a number

```java
public record MoneyResponse(String amount, String currency) { ... }   // every decimal needs its own conversion
```

```json
{"unitPrice": {"amount": 12.50, "currency": "EUR"}}
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiV1Controller.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiV1Controller.java)
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizer.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizer.java): the JSON types of the APIs, with its unit test [ApiJsonMapperBuilderCustomizerTest.java](../../../../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizerTest.java).
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/JacksonConfigurationIntegrationTest.java](../../../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/JacksonConfigurationIntegrationTest.java): checks that the JSON types reach the mapper of the service.

## Related ADRs

- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0048: ETags and conditional requests](0048-etags-and-conditional-requests.md)
- [ADR-0014: Hexagonal architecture](../../../architecture/0014-hexagonal-architecture.md)
- [ADR-0017: Shared kernel](../../../architecture/0017-shared-kernel.md)
