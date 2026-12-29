# Security

How the microservices know who calls them: OAuth 2.0 access tokens (JWT) issued by Keycloak, validated by every service as a resource server.

## Authentication with access tokens (OAuth 2.0 resource server)

### Overview

Every endpoint requires an access token by default, sent as `Authorization: Bearer <token>`; the health of the service is the only public endpoint, declared by method and path. The services keep no users, passwords or sessions: they validate the signature of the token with the public keys of Keycloak, and the authenticated user is the subject (`sub`) of the token. An order is placed for that user, never for a customer named in the request.

Requests without a token, or with one that is not valid, are answered with the same RFC 9457 error responses as any other error, with the `WWW-Authenticate` header of RFC 6750. The reason why a token is rejected is never told to the client, which could use it to forge one: it is only logged, with the error id.

| Request | Answer |
|---|---|
| Without a token | `401`, `authentication.required`, `WWW-Authenticate: Bearer` |
| Expired, for another service, from another issuer, an ID token, with a wrong signature, unsigned, signed with HMAC, not a JWT | `401`, `authentication.invalid-token`, `WWW-Authenticate: Bearer error="invalid_token"` |
| `GET /actuator/health` | `200` without a token |

### Where it is used

- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiSecurityAutoConfiguration.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiSecurityAutoConfiguration.java): the filter chain shared by every microservice: protected by default, stateless, only access tokens.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiAuthenticationEntryPoint.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiAuthenticationEntryPoint.java): hands the failures of the security filters to the exception handlers of Spring MVC.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/AuthenticationExceptionHandler.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/api/rest/AuthenticationExceptionHandler.java): the two `401` responses.
- [order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderController.java](../../order-service/src/main/java/com/vromero/portfolio/order_service/order/infrastructure/api/rest/place/PlaceOrderController.java): the customer taken from the subject of the token.
- [order-service/src/main/resources/application.yaml](../../order-service/src/main/resources/application.yaml) and [compose.yaml](../../compose.yaml): the audience and algorithm of the service, and where its tokens come from.

### How it is used

- The security configuration lives in the `spring` feature of the shared kernel, as a Spring Boot auto-configuration that runs before the ones of Spring Boot. Spring Security is compile-only there, so only the microservices that have it are resource servers, and each bean can be replaced by one of the microservice.
- Authentication fails in the filters of Spring Security, before Spring MVC. A custom `AuthenticationEntryPoint` hands the failure to the `HandlerExceptionResolver` of Spring MVC, so it gets the same format, error id and log as any other error.
- When a service calls another one to serve a request, it forwards the access token of the user: the other service validates it as any other request, and knows which user it is for (see [Requests between microservices](distributed-systems.md#requests-between-microservices)).
- Controllers read the user with `@AuthenticationPrincipal Jwt` and pass its subject to the use case as a plain value.

### How to verify

1. Start the whole system from the repository root (see [Running locally](../../README.md#running-locally)), wait until `curl http://localhost:8080/actuator/health` answers `{"status":"UP"}` without a token, and load the credentials of `.env` into the shell:

   ```bash
   set -a; . ./.env; set +a
   ```

2. Get an access token for another service, with the client credentials flow, and keep it in `TOKEN`. It lasts five minutes: when a request answers `401` with `authentication.invalid-token`, run this again.

   ```bash
   TOKEN=$(curl -s -u "portfolio-service:$KEYCLOAK_PORTFOLIO_SERVICE_CLIENT_SECRET" -d grant_type=client_credentials \
     http://localhost:8180/realms/portfolio/protocol/openid-connect/token | jq -r .access_token)
   ```

3. Search orders with it: `curl -i http://localhost:8080/api/v1/orders -H "Authorization: Bearer $TOKEN"`. Expected: `200` with a page of orders.
4. Search them without a token: `curl -i http://localhost:8080/api/v1/orders`. Expected: `401` with `WWW-Authenticate: Bearer`, `"code":"authentication.required"` and `"detail":"An access token is required: send it in the Authorization header as Bearer <token>"`.
5. Search them with an altered token: `curl -i http://localhost:8080/api/v1/orders -H "Authorization: Bearer ${TOKEN}x"`. Expected: `401` with `WWW-Authenticate: Bearer error="invalid_token"`, `"code":"authentication.invalid-token"` and `"detail":"The access token is not valid: request a new one"`.
6. Search them with an ID token, which Keycloak signs with the same key but which proves a login to a client and must not open an API:

   ```bash
   ID_TOKEN=$(curl -s -u "portfolio-service:$KEYCLOAK_PORTFOLIO_SERVICE_CLIENT_SECRET" -d grant_type=client_credentials -d scope=openid \
     http://localhost:8180/realms/portfolio/protocol/openid-connect/token | jq -r .id_token)
   curl -s http://localhost:8080/api/v1/orders -H "Authorization: Bearer $ID_TOKEN"
   ```

   Expected: `401` with `"code":"authentication.invalid-token"` and the same `detail`, without the reason. Look for its `errorId` in the log, `docker compose logs order-service | grep <errorId>`: it gives the reason, `The aud claim is not valid`.
7. Get a token as the user `alice`, with the device authorization flow of command line tools:

   ```bash
   DEVICE=$(curl -s -d client_id=portfolio-cli -d scope=openid \
     http://localhost:8180/realms/portfolio/protocol/openid-connect/auth/device)
   echo "$DEVICE" | jq -r .verification_uri_complete
   ```

   Open that URL in a browser, sign in as `alice` with the password `KEYCLOAK_REALM_ALICE_PASSWORD` of `.env`, and press `Yes` to grant access. Then exchange the device code for her token:

   ```bash
   ALICE=$(curl -s -d client_id=portfolio-cli -d grant_type=urn:ietf:params:oauth:grant-type:device_code \
     -d device_code=$(echo "$DEVICE" | jq -r .device_code) \
     http://localhost:8180/realms/portfolio/protocol/openid-connect/token | jq -r .access_token)
   ```

8. Create a product and keep its id in `KEYBOARD`, as in step 2 of [REST API](rest-api.md#how-to-verify), and place an order with her token:

   ```bash
   curl -s -X POST http://localhost:8080/api/v1/orders -H "Authorization: Bearer $ALICE" -H 'Content-Type: application/json' -d '{
     "lines": [{"productId": "'$KEYBOARD'", "quantity": 2}],
     "shippingAddress": {"line1": "Calle Mayor 1", "city": "Madrid", "postalCode": "28013", "country": "ES"}
   }' | jq .customerId
   ```

   Expected: `"3703d0a2-89ca-4411-8434-65f9455be6e3"`, the id of `alice` in the realm.
9. Run the tests that check every endpoint against every kind of invalid token, and the tokens of a real Keycloak (Docker needed): see [Access tokens in tests](testing.md#access-tokens-in-tests).

## Access token contract (RFC 9068)

### Overview

A token signed by the right issuer is not enough: the same issuer signs ID tokens and tokens for other services, and the header of a JWT says how it is signed, so a careless server can accept one without a signature (`alg: none`) or one signed with HMAC using its own public key. The services only accept access tokens as RFC 9068 defines them, and check every part:

| Part | Rule |
|---|---|
| `typ` | `at+jwt`: an ID token (`JWT`) is rejected |
| `alg` | `RS256` only, with a public key of Keycloak selected by `kid` |
| `iss` | The realm, at its public URL |
| `aud` | Contains the name of the service, such as `order-service`, `inventory-service` or `catalog-service` |
| `exp` | Not expired; tokens last five minutes |

The services read only `sub`, `client_id`, `scope` and `roles` (a flat list of the realm roles).

### Where it is used

- [order-service/src/main/resources/application.yaml](../../order-service/src/main/resources/application.yaml): the audience and the algorithm, explicit even when they match the defaults.
- [compose.yaml](../../compose.yaml): the public issuer, and the internal URL from which the keys are downloaded.
- [shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiSecurityAutoConfiguration.java](../../shared-kernel/src/spring/java/com/vromero/portfolio/shared_kernel/infrastructure/security/ApiSecurityAutoConfiguration.java): the check of the type, which Spring Security does not make by default for `at+jwt`.

### How it is used

- The issuer is the URL that clients use (`http://localhost:8180`), and the keys are downloaded from inside the Docker network (`http://keycloak:8080`). With both URLs configured, the service sends no discovery request at startup.
- Keys can be rotated without restarting the services: the `kid` of the header selects the key, and Keycloak publishes the old and the new one during the change.

### How to verify

1. Get a token in `TOKEN`, as in step 2 of [Authentication](#how-to-verify), and define a function that decodes a part of a JWT:

   ```bash
   jwt() { local p=$(echo "$1" | cut -d. -f$2 | tr '_-' '/+'); while [ $((${#p} % 4)) -ne 0 ]; do p="$p="; done; echo "$p" | base64 -d | jq .; }
   ```

2. Decode its header, `jwt $TOKEN 1`. Expected: `"alg": "RS256"`, `"typ": "at+jwt"` and a `kid`.
3. Decode its claims, `jwt $TOKEN 2`. Expected: `"iss": "http://localhost:8180/realms/portfolio"`, an `aud` with `order-service`, `inventory-service` and `catalog-service`, `"client_id": "portfolio-service"`, an `exp` five minutes after `iat`, and the `sub` of the service account of `portfolio-service`.
4. Decode the header of the ID token of step 6 of [Authentication](#how-to-verify), `jwt $ID_TOKEN 1`. Expected: `"typ": "JWT"`, the type that the services reject.
5. Run the end-to-end tests of authentication (Docker needed):

   ```bash
   cd order-service
   ./gradlew endToEndTest --tests '*AuthenticationEndToEndTest'
   ```

   Expected: `BUILD SUCCESSFUL`. Among its cases, every endpoint with a token `without a signature (algorithm none)` and `signed with HMAC using the public key`.

## Keycloak realm as code

### Overview

Keycloak is the identity provider, with a PostgreSQL database of its own. Its realm is not configured by hand in the console: it is a JSON file in the repository, imported when Keycloak starts, so it is reviewed like code and every environment and test runs the same one. Passwords and secrets are not in the file: it reads them from `.env`.

The realm defines its own client scopes, so tokens carry only what the services read, and one client per kind of caller, each with only the flow it needs:

| Client | Flow | Caller |
|---|---|---|
| `portfolio-web` | Authorization code with PKCE (S256) | Browser applications |
| `portfolio-cli` | Device authorization grant | Command line tools |
| `portfolio-service` | Client credentials | Other services |
| `order-service`, `inventory-service`, `catalog-service` | None | Only the audiences of the tokens |

Its users have fixed ids: `admin` (role `ADMIN`), `alice` and `bob` (role `USER`).

### Where it is used

- [keycloak/portfolio-realm.json](../../keycloak/portfolio-realm.json): the realm.
- [compose.yaml](../../compose.yaml): Keycloak, its database and the import of the realm.
- [shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/security/PortfolioRealmContainer.java](../../shared-kernel/src/testFixtures/java/com/vromero/portfolio/shared_kernel/utils/security/PortfolioRealmContainer.java): the same file imported by the tests and by `bootTestRun`.

### How it is used

- Access tokens are lightweight and have the type `at+jwt`. Clients do not have full scope: their tokens only carry the roles mapped to them.
- No client allows the password grant or the implicit flow. A change of the realm is made in the file, and applied by recreating the volumes: `docker compose down -v`.

### How to verify

1. With the whole system started, read the configuration that the realm publishes: `curl -s http://localhost:8180/realms/portfolio/.well-known/openid-configuration | jq '{issuer, jwks_uri, device_authorization_endpoint}'`. Expected: the issuer `http://localhost:8180/realms/portfolio` and the URLs of its keys and of the device flow.
2. Open `http://localhost:8180/admin` and sign in with `KEYCLOAK_ADMIN_USER` and `KEYCLOAK_ADMIN_PASSWORD` of `.env`. In the realm `portfolio`, `Clients` lists `portfolio-web`, `portfolio-cli`, `portfolio-service`, `order-service`, `inventory-service` and `catalog-service`, besides the ones that Keycloak creates in every realm (`account`, `admin-cli`, ...), and `Users` lists `admin`, `alice` and `bob`.
3. Try the password grant, which no client allows:

   ```bash
   curl -s -d client_id=portfolio-cli -d grant_type=password -d username=alice -d "password=$KEYCLOAK_REALM_ALICE_PASSWORD" \
     http://localhost:8180/realms/portfolio/protocol/openid-connect/token
   ```

   Expected: `"error":"unauthorized_client"`.
4. Run the integration test that gets tokens from a real Keycloak with this realm and sends them to the service (Docker needed):

   ```bash
   cd order-service
   ./gradlew integrationTest --tests '*KeycloakAccessTokenIntegrationTest'
   ```

   Expected: `BUILD SUCCESSFUL`, with the tokens of `alice`, `admin` and `portfolio-service` accepted and a request without a token rejected.

## Related ADRs

- [ADR-0072: Authentication with access tokens](../adrs/infrastructure/security/oauth2/0072-authentication-with-access-tokens.md)
- [ADR-0073: Access token contract](../adrs/infrastructure/security/oauth2/0073-access-token-contract.md)
- [ADR-0074: Keycloak realm as code](../adrs/infrastructure/security/keycloak/0074-keycloak-realm-as-code.md)
- [ADR-0046: API error responses](../adrs/infrastructure/api/rest/0046-api-error-responses.md)
- [ADR-0057: Shared Spring Boot configuration](../adrs/architecture/0057-shared-spring-boot-configuration.md)
- [ADR-0075: Access tokens in end-to-end tests](../adrs/testing/0075-access-tokens-in-end-to-end-tests.md)
- [ADR-0076: Authentication tested for every endpoint](../adrs/testing/0076-authentication-tested-for-every-endpoint.md)
