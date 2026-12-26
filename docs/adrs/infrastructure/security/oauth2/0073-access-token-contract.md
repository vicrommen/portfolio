# ADR-0073: Access token contract

## Status

Accepted

## Context

A resource server trusts whatever token passes its validation. A JWT signed by the right identity provider is not enough: the same provider also signs ID tokens, which prove a login to a client and must never open an API, and access tokens for other services. The header of a JWT also says how it is signed, and a server that believes it can accept a token without a signature (`alg: none`) or one signed with HMAC using its own public key, which anyone can download.

RFC 9068 defines a standard profile of JWT access tokens: their type, their required claims and how a resource server validates them.

## Decision

- Access tokens follow RFC 9068. A microservice accepts a token only if all of these hold:

  | Part         | Rule                                                                                                      |
  |--------------|-----------------------------------------------------------------------------------------------------------|
  | `typ`        | `at+jwt` (or `application/at+jwt`): an ID token (`JWT`) is rejected.                                     |
  | `alg`        | `RS256` only, with a public key of the identity provider (JWKS, selected by `kid`): never `none` or HMAC. |
  | Signature    | Valid with that key.                                                                                      |
  | `iss`        | The realm of the identity provider, at its public URL.                                                    |
  | `aud`        | Contains the name of the microservice (`order-service`).                                                  |
  | `exp`, `nbf` | The token has not expired and is already valid.                                                          |

- The tokens carry these claims, and only these are read by the services: `sub` (the user or the service account, a UUID), `client_id` (the client that requested it), `scope`, `roles` (a flat list of the realm roles), `iat`, `exp`, `jti`, `auth_time` and `acr`. Other claims that the identity provider adds (`azp`, `sid`, `typ`) are ignored.
- Each microservice configures the validation with the properties of Spring Boot, all explicit, even when they match the default:
  - `issuer-uri`: the public URL of the realm, the one in `iss`. Set by each environment.
  - `jwk-set-uri`: where the public keys are downloaded, which may be an internal URL. Set by each environment. With both set, no discovery request is made at startup.
  - `audiences`: the name of the microservice, in its `application.yaml`.
  - `jws-algorithms`: `RS256`, in its `application.yaml`.
- The type is checked by a `JwtTypeValidator` of the shared kernel ([ADR-0072](0072-authentication-with-access-tokens.md)): Spring Security accepts only `JWT` by default, and Spring Boot adds every validator bean to the decoder.
- The reason why a token is rejected is never told to the client, which could use it to forge one: it is logged with the error id ([ADR-0046](../../api/rest/0046-api-error-responses.md)).

## Consequences

- An ID token, a token for another service, a token from another issuer, an unsigned token or one signed with HMAC are all rejected.
- The contract does not depend on Keycloak: any identity provider that issues RFC 9068 tokens can replace it.
- Keys can be rotated without restarting the services: the `kid` selects the key, and the JWKS publishes the old and the new one during the change.
- Tokens are not revoked before they expire: their lifespan is kept short (five minutes).

## Examples

### Good: The validation configured explicitly

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          audiences: order-service
          jws-algorithms: RS256
```

```yaml
  order-service:
    environment:
      - 'SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=http://localhost:8180/realms/portfolio'
      - 'SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI=http://keycloak:8080/realms/portfolio/protocol/openid-connect/certs'
```

### Good: The header and claims of an access token

```json
{ "alg": "RS256", "typ": "at+jwt", "kid": "88OUqMs-8OoxKgbuCTtbbt9-Bes5AwDjk_jgA-Mgv30" }
{
  "iss": "http://localhost:8180/realms/portfolio",
  "sub": "3703d0a2-89ca-4411-8434-65f9455be6e3",
  "aud": ["order-service", "inventory-service", "catalog-service"],
  "exp": 1797497399, "iat": 1797497099, "jti": "305570...",
  "client_id": "portfolio-cli", "scope": "openid", "auth_time": 1797497098, "acr": "1",
  "roles": ["USER"]
}
```

### Bad: Any JWT of the issuer is accepted

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8180/realms/portfolio   # no audience: tokens for any service, and ID tokens if the type is not checked
```

### Bad: The reason of the rejection told to the client

```json
{ "status": 401, "detail": "The aud claim is not valid" }
```

## Real world examples

- [order-service/src/main/resources/application.yaml](../../../../../order-service/src/main/resources/application.yaml): audience and algorithms of the service.
- [compose.yaml](../../../../../compose.yaml): public issuer and internal key set.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiSecurityAutoConfiguration.java](../../../../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiSecurityAutoConfiguration.java): the type of the token.

## Related ADRs

- [ADR-0072: Authentication with access tokens](0072-authentication-with-access-tokens.md)
- [ADR-0074: Keycloak realm as code](../keycloak/0074-keycloak-realm-as-code.md)
- [ADR-0046: API error responses](../../api/rest/0046-api-error-responses.md)
- [ADR-0075: Access tokens in end-to-end tests](../../../testing/0075-access-tokens-in-end-to-end-tests.md)
