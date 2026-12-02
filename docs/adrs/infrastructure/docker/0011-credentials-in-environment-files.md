# ADR-0011: Credentials in environment files

## Status

Accepted

## Context

The development environment needs credentials, such as database users and passwords. Writing them in `compose.yaml` commits them to the Git history, exposes them to anyone with repository access and encourages reusing them in other environments.

## Decision

- Credentials are never written in `compose.yaml` or any other versioned file.
- `compose.yaml` references credentials through variables that are required, using the `${VARIABLE:?message}` syntax so that Compose fails with a clear message if one is missing.
- Values are defined in a `.env` file in the repository root, which is ignored by Git.
- A versioned `.env.example` file lists every variable with placeholder values. Developers copy it to `.env` and set their own values.
- Variables are named `<MICROSERVICE>_<RESOURCE>_<FIELD>` in uppercase snake_case (for example, `ORDER_SERVICE_DB_PASSWORD`).
- In production, credentials are provided by the platform's secret management (for example, Kubernetes Secrets), never by Compose files.

## Consequences

- No credentials are stored in the repository or its history.
- Missing configuration is detected at startup with an explicit message.
- `.env.example` documents which variables are needed.
- Developers must create `.env` before the first run.

## Examples

### Good: Required variables defined in an ignored .env file

```yaml
    environment:
      - 'POSTGRES_PASSWORD=${ORDER_SERVICE_DB_PASSWORD:?ORDER_SERVICE_DB_PASSWORD is not set, copy .env.example to .env}'
```

```properties
# .env.example
ORDER_SERVICE_DB_PASSWORD=change-me
```

### Bad: Hardcoded credentials

```yaml
    environment:
      - 'POSTGRES_PASSWORD=secret'
```

## Real world examples

- [compose.yaml](../../../../compose.yaml)
- [.env.example](../../../../.env.example)
- [.gitignore](../../../../.gitignore)

## Related ADRs

- [ADR-0009: Root Compose development environment](0009-root-compose-development-environment.md)
