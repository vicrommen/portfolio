# ADR-0010: Pinned container image versions

## Status

Accepted

## Context

Container images referenced with the `latest` tag change without notice when a new version is published. This makes environments non-reproducible and can introduce incompatibilities; for example, `postgres:latest` moved to a PostgreSQL version that Flyway had not been verified with.

## Decision

- Infrastructure images are referenced with an explicit major version tag (for example, `postgres:18`), never with `latest`.
- The same image version is used in the Compose development environment and in Testcontainers, so tests run against the same version as the local environment. In tests, image versions are defined once in a `ContainerImages` class.
- Upgrading an image version is a deliberate change applied to both places at once.

## Consequences

- Environments and tests are reproducible over time.
- Upgrades are explicit and can be tested before being adopted.
- Minor and patch updates within the pinned major version are still received.
- Versions must be reviewed and upgraded manually.

## Examples

### Good: Same pinned version in Compose and Testcontainers

```yaml
  order-service-db:
    image: 'postgres:18'
```

```java
static final DockerImageName POSTGRES = DockerImageName.parse("postgres:18");
```

### Bad: Floating tag

```yaml
  order-service-db:
    image: 'postgres:latest'
```

## Real world examples

- [compose.yaml](../../../../compose.yaml)
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/containers/ContainerImages.java](../../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/containers/ContainerImages.java)

## Related ADRs

- [ADR-0009: Root Compose development environment](0009-root-compose-development-environment.md)
- [ADR-0013: Shared containers for integration tests](../../testing/0013-shared-containers-for-integration-tests.md)
