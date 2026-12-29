# ADR-0046: API error responses

## Status

Accepted

## Context

Every microservice rejects requests: invalid values, broken business rules, malformed JSON, version conflicts, unexpected failures. If each controller builds its own error body, clients have to learn a different format per endpoint, they can only tell errors apart by parsing messages, and internal details (exception messages, SQL, stack traces) can leak.

## Decision

- Every error response of a REST API is an RFC 9457 problem detail (`application/problem+json`) with its standard members (`type`, `title`, `status`, `detail`, `instance`) and these extra properties:

  | Property  | Present                                    | Content                                                                                       |
  |-----------|--------------------------------------------|-----------------------------------------------------------------------------------------------|
  | `code`    | Always                                     | Stable, machine-readable type of the error. Clients react to it, never to `detail`.           |
  | `errorId` | Always                                     | Identifier of this occurrence, also written to the log ([ADR-0064](0064-error-ids-and-logging.md)).                        |
  | `field`   | Invalid values and values of the wrong type, and errors about one part of the request | The JSON path of the request (`lines[0].quantity`), also for values rejected by the domain, whose public name (ADR-0027) is translated ([ADR-0070](0070-domain-names-in-request-paths.md)); the name of a parameter (`page`), or of the parameter of a filter of a search (`createdAt[lt]`, [ADR-0071](0071-search-query-string-syntax.md)); the name the domain gives it when it is not in the request; or the name of the header (`If-Match`, `Idempotency-Key`). |

- Controllers never build error responses: they let exceptions through, and the `@RestControllerAdvice` of the shared kernel translate them:

  | Exception                                                                                               | Status   | `code`                                                                             |
  |---------------------------------------------------------------------------------------------------------|----------|------------------------------------------------------------------------------------|
  | `InvalidValueException`                                                                                 | 400      | The code of the exception, with its `field` translated into the request (ADR-0070) |
  | `NotFoundException`                                                                                     | 404      | The code of the exception                                                          |
  | `BusinessRuleViolationException`                                                                        | 409      | The code of the exception                                                          |
  | `TemporarilyUnavailableException` (something that the use case needs, such as another microservice, cannot answer now) | 503 | The code of the exception (`product-catalog.unavailable`) |
  | `ApiException` (errors in the use of HTTP, raised by controllers)                                       | Its own  | Its own, with its `field` if it has one                                            |
  | Body or parameter of the wrong type, or a query parameter that breaks the syntax of a search (ADR-0071) | 400      | `request.invalid-format`, with the `field`                                         |
  | Body that cannot be read                                                                                | 400      | `request.malformed-body`                                                           |
  | Any other Spring MVC exception                                                                          | Spring's | `request.<status>` (`request.method-not-allowed`), `server.<status>` for 5xx       |
  | `OptimisticLockingFailureException`                                                                     | 412      | `resource.version-conflict`                                                        |
  | `QueryTimeoutException` and `TransactionTimedOutException`                                              | 503      | `server.timeout`                                                                   |
  | No access token ([ADR-0072](../../security/oauth2/0072-authentication-with-access-tokens.md))           | 401      | `authentication.required`, with `WWW-Authenticate: Bearer`                         |
  | An access token that is not valid ([ADR-0073](../../security/oauth2/0073-access-token-contract.md))     | 401      | `authentication.invalid-token`, with `WWW-Authenticate: Bearer error="invalid_token"` |
  | Any other exception, including integrity violations                                                     | 500      | `server.internal-error`                                                            |

- `ApiExceptionHandler` translates domain, `TemporarilyUnavailableException`, `ApiException` and Spring MVC exceptions. `PersistenceExceptionHandler` translates the conflicts that the write repositories let through ([ADR-0036](../../../architecture/0036-optimistic-locking.md)) and the transactions that exceed their time limit, and `AuthenticationExceptionHandler` the failures of authentication. Both have the highest precedence, so the catch-all handler of `ApiExceptionHandler` never answers them with a 500.
- Authentication fails in the filters of Spring Security, outside Spring MVC. The `AuthenticationEntryPoint` of the shared kernel hands those failures to the exception handlers of Spring MVC, so they get the same format, error id and log as any other error.
- A `401` never tells why a token was rejected (expired, another audience, a wrong signature): a client could use it to forge one. Its `detail` is always the same, and the reason is only logged with the error id ([ADR-0064](0064-error-ids-and-logging.md)).
- A transaction that exceeds its time limit is answered with a `503`, not with a `500`: it was rolled back, so it changed nothing and the client can send the same request again. The limit can interrupt a query, such as one that waits for a locked row (`QueryTimeoutException`), or be found exceeded when the next one starts (`TransactionTimedOutException`): both are answered alike.
- A dependency that cannot answer now ([ADR-0121](0121-requests-to-other-microservices.md)) is a `503` too: nothing was changed, and the client can send the same request again. Its `detail` never tells the technical cause, which is only logged. A dependency that answers something that is not understood is a bug, and a `500`.
- Integrity violations, including a duplicated key, are bugs, never client errors. They are answered with a 500, and no handler inspects the database error that caused them, so the shared kernel knows nothing of the database underneath.
- `detail` is the message of the domain exception, which only contains public names ([ADR-0027](../../../architecture/0027-public-names-in-error-messages.md)). A 500 never exposes its cause: its `detail` is always `An unexpected error occurred`.
- The handlers live in the `spring` feature of the shared kernel ([ADR-0057](../../../architecture/0057-shared-spring-boot-configuration.md)) and are registered by `ApiRestAutoConfiguration` in every servlet microservice. Spring MVC, Spring's data access exceptions and Jackson are compile-only dependencies of the feature: each handler is registered only when its library is present.
- Error codes are part of the public contract, like the codes of domain exceptions ([ADR-0026](../../../architecture/0026-domain-exceptions.md)): once published, they never change.

## Consequences

- Every endpoint of every microservice answers errors in the same standard format, and clients tell errors apart by `code`.
- Clients can point to the rejected value through `field`, also when the JSON does not even match the request.
- No internal detail leaks to clients.
- A client can tell a request that it can repeat as it is (`503`) from a failure of the service (`500`).
- Errors raised outside Spring MVC do not go through the handlers by themselves: each source of them, like the security filters, must hand them over.
- The `code` of Spring MVC errors is derived from the status, so it only tells the kind of protocol error, not its exact cause.

## Examples

### Good: The controller lets the domain reject the request

```java
@PostMapping("/orders")
public ResponseEntity<OrderResponse> place(@RequestBody PlaceOrderRequest request) {
    Order order = placeOrder.place(...);   // an InvalidValueException becomes a 400 with code and field
    ...
}
```

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "city must not be blank",
  "instance": "/api/v1/orders",
  "code": "value.blank",
  "field": "city",
  "errorId": "E-20261209T101530Z-3f2a9c1b"
}
```

### Bad: The controller builds its own error body

```java
try {
    return ResponseEntity.ok(placeOrder.place(...));
}
catch (InvalidValueException exception) {
    return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
}
```

### Bad: An unexpected error exposes its cause

```java
@ExceptionHandler(Exception.class)
ProblemDetail handle(Exception exception) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, exception.getMessage());
}
```

## Real world examples

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiExceptionHandler.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiExceptionHandler.java): domain, protocol and Spring MVC errors.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/PersistenceExceptionHandler.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/PersistenceExceptionHandler.java): version conflicts and timeouts.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiAuthenticationEntryPoint.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiAuthenticationEntryPoint.java): errors of the security filters handed to the handlers.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiRestAutoConfiguration.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/ApiRestAutoConfiguration.java): registration only when the libraries are present.

## Related ADRs

- [ADR-0121: Requests to other microservices](0121-requests-to-other-microservices.md)
- [ADR-0026: Domain exceptions](../../../architecture/0026-domain-exceptions.md)
- [ADR-0027: Public names in error messages](../../../architecture/0027-public-names-in-error-messages.md)
- [ADR-0036: Optimistic locking](../../../architecture/0036-optimistic-locking.md)
- [ADR-0017: Shared kernel](../../../architecture/0017-shared-kernel.md)
- [ADR-0057: Shared Spring Boot configuration](../../../architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0064: Error ids and logging](0064-error-ids-and-logging.md)
- [ADR-0018: Identifiers](../../../architecture/0018-identifiers.md)
- [ADR-0047: REST API conventions](0047-rest-api-conventions.md)
- [ADR-0070: Domain names in request paths](0070-domain-names-in-request-paths.md)
- [ADR-0048: ETags and conditional requests](0048-etags-and-conditional-requests.md)
- [ADR-0071: Search query string syntax](0071-search-query-string-syntax.md)
- [ADR-0072: Authentication with access tokens](../../security/oauth2/0072-authentication-with-access-tokens.md)
- [ADR-0073: Access token contract](../../security/oauth2/0073-access-token-contract.md)
