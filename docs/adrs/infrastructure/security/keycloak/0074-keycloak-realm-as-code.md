# ADR-0074: Keycloak realm as code

## Status

Accepted

## Context

The microservices need an identity provider that issues access tokens ([ADR-0072](../oauth2/0072-authentication-with-access-tokens.md)) for users and for other services. Keycloak is open source, runs in a container and implements OAuth 2.0 and OpenID Connect.

A realm configured by hand in the administration console cannot be reviewed, is lost when its database is recreated, and differs between environments. The default realm of Keycloak also puts in its tokens claims, audiences and roles that no service uses.

## Decision

- Keycloak is the identity provider, with a PostgreSQL database of its own ([ADR-0007](../../../architecture/0007-database-per-microservice.md)), in the root Compose environment ([ADR-0009](../../docker/0009-root-compose-development-environment.md)) at `http://localhost:8180`.
- The realm `portfolio` is defined in `keycloak/portfolio-realm.json`, imported when Keycloak starts (`--import-realm`). It is never changed in the console: every change goes to the file, and the volumes are recreated (`docker compose down -v`) to import it again. Tests and local runs import the same file, not a copy.
- Passwords and client secrets are not in the file: it reads them from environment variables (`${KEYCLOAK_REALM_ALICE_PASSWORD}`), set in `.env` ([ADR-0011](../../docker/0011-credentials-in-environment-files.md)).
- Tokens contain only what the contract needs ([ADR-0073](../oauth2/0073-access-token-contract.md)):
  - The realm defines its own client scopes, instead of the default ones: `basic` (`sub`, `auth_time`), `acr`, `roles` (the realm roles as a flat `roles` claim) and one scope per microservice, named after it, that adds it to `aud`.
  - Access tokens are lightweight and have the header type `at+jwt`, and every client adds its `client_id` with a hardcoded claim mapper.
  - Clients do not have full scope (`fullScopeAllowed: false`): their tokens only carry the roles mapped to them.
- There is one client per kind of caller, each with only the flow it needs:

  | Client              | Flow                                | Caller                                  |
  |---------------------|-------------------------------------|-----------------------------------------|
  | `portfolio-web`     | Authorization code with PKCE (S256) | Browser applications (public client)    |
  | `portfolio-cli`     | Device authorization grant          | Command line tools (public client)      |
  | `portfolio-service` | Client credentials                  | Other services (confidential client)    |
  | `<microservice>`    | None                                | Only an audience of the tokens          |

- No client uses the password grant or the implicit flow.
- Users and service accounts have fixed UUID v4 ids, so tests and examples can refer to them: `admin` (role `ADMIN`), `alice` and `bob` (role `USER`).

## Consequences

- The realm is reviewed in pull requests like code, and every environment and test runs the same one.
- A change of the realm is not applied to a running Keycloak: its volumes must be recreated, losing users created at runtime.
- Tokens are small and leak nothing that the services do not read.
- The file is long: Keycloak exports every setting, also the ones left at their default.
- The hardcoded `client_id` mapper repeats each client name, because Keycloak has no mapper that adds it.

## Examples

### Good: A change made in the file and imported again

```bash
# edit keycloak/portfolio-realm.json
docker compose down -v && docker compose up -d
```

### Bad: A change made in the administration console

```text
Clients > portfolio-cli > Settings > Direct access grants: On   # lost on the next import, not reviewed
```

### Good: A secret read from the environment

```json
{ "clientId": "portfolio-service", "secret": "${KEYCLOAK_PORTFOLIO_SERVICE_CLIENT_SECRET}" }
```

### Bad: A client with every flow enabled

```json
{ "clientId": "portfolio-web", "standardFlowEnabled": true, "directAccessGrantsEnabled": true, "implicitFlowEnabled": true }
```

## Real world examples

- [keycloak/portfolio-realm.json](../../../../../keycloak/portfolio-realm.json): the realm.
- [compose.yaml](../../../../../compose.yaml): Keycloak, its database and the import of the realm.

## Related ADRs

- [ADR-0072: Authentication with access tokens](../oauth2/0072-authentication-with-access-tokens.md)
- [ADR-0073: Access token contract](../oauth2/0073-access-token-contract.md)
- [ADR-0007: Database per microservice](../../../architecture/0007-database-per-microservice.md)
- [ADR-0009: Root Compose development environment](../../docker/0009-root-compose-development-environment.md)
- [ADR-0010: Pinned container image versions](../../docker/0010-pinned-container-image-versions.md)
- [ADR-0011: Credentials in environment files](../../docker/0011-credentials-in-environment-files.md)
