# ADR-0053: JSON types

## Status

Accepted

## Context

The JSON type of each value is part of the contract of a REST API. Many clients (JavaScript, for example) read every JSON number as a binary floating point number, which rounds decimals: `12.50` is read as `12.5`, and some amounts cannot be represented exactly.

Jackson, by default, converts silently between types: `"2"` is read as the integer 2, `123` as the text `"123"`, and before it was configured a quantity of `1.5` was truncated to 1. A client that sends a value of the wrong type gets an answer that hides its mistake.

## Decision

- Every value has one JSON type, in requests and responses alike:
  - Decimals (`BigDecimal`) are JSON strings in plain notation (`"12.50"`, never `12.5` or `"1.25E+1"`), so that no client rounds them. Amounts are no exception: they are a decimal and a currency (`MoneyRequest`, `MoneyResponse`).
  - Integers are JSON numbers, texts are JSON strings and booleans are JSON booleans.
- A value of another JSON type is rejected, never converted: a decimal sent as a number, `"2"` or `1.5` for an integer, `123` or `true` for a text, `"true"` or `1` for a boolean. It is answered as a value of the wrong type, with its JSON path in `field` ([ADR-0046](0046-api-error-responses.md)).
- Unknown members are ignored, so that a client can send a body written for a later version of the API.
- These types are applied by `ApiJsonMapperBuilderCustomizer` (shared kernel, `spring` feature), registered by `ApiRestAutoConfiguration` in the mapper that Spring Boot builds. Microservices do not configure Jackson on their own.
- Request and response records declare decimals as `BigDecimal`, never as `String`.

## Consequences

- Every microservice reads and writes values in the same way, without configuring Jackson, and a client never loses precision in a decimal.
- Clients must send decimals as strings: a JSON number for an amount is rejected.
- The JSON types are tested once, in the shared kernel. Each microservice only checks that they reach its mapper.

## Examples

### Good: A decimal declared as a decimal, written as a string by the shared configuration

```java
public record MoneyResponse(BigDecimal amount, String currency) { ... }   // {"amount": "12.50", "currency": "EUR"}
```

### Bad: A decimal converted to text by hand

```java
public record MoneyResponse(String amount, String currency) { ... }   // every decimal needs its own conversion
```

### Bad: A decimal sent as a JSON number

```json
{"unitPrice": {"amount": 12.50, "currency": "EUR"}}
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizer.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizer.java): the JSON types, applied to the mapper that Spring Boot builds.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizerTest.java](../../../../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiJsonMapperBuilderCustomizerTest.java): one case per rejected conversion.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/MoneyResponse.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/MoneyResponse.java): a response that declares its decimal as `BigDecimal`.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/JacksonConfigurationIntegrationTest.java](../../../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/JacksonConfigurationIntegrationTest.java): checks that the JSON types reach the mapper of the service.

## Related ADRs

- [ADR-0046: API error responses](0046-api-error-responses.md)
- [ADR-0047: REST API conventions](0047-rest-api-conventions.md)
- [ADR-0049: Response assemblers](0049-response-assemblers.md)
- [ADR-0050: Request DTOs](0050-request-dtos.md)
- [ADR-0017: Shared kernel](../../../architecture/0017-shared-kernel.md)
