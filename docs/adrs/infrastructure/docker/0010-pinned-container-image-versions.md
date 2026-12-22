# ADR-0010: Pinned container image versions

## Status

Accepted

## Context

Container images referenced with the `latest` tag change without notice when a new version is published. This makes environments non-reproducible and can introduce incompatibilities; for example, `postgres:latest` moved to a PostgreSQL version that Flyway had not been verified with.

The opposite extreme, an exact patch version, never receives security fixes unless someone upgrades it by hand. Not every image publishes a tag per major version: Keycloak only publishes `26.8`, not `26`. Some images publish no floating tag at all, only exact versions and `latest`: Apache Kafka publishes `4.4.0`, but neither `4` nor `4.4`.

## Decision

- Images use the newest stable version through the widest floating tag that does not cross a major version (`postgres:18`; `keycloak:26.8` when the image publishes no major tag), so security patches are received with `docker compose pull`. Never `latest`, never an exact patch version.
- Exception: an image that publishes no floating tag at all uses its newest stable exact version (`apache/kafka:4.4.0`). It receives no security patches on its own, so it is upgraded by hand, like any other version change.
- The same image version is used in the Compose development environment and in Testcontainers, so tests run against the same version as the local environment. In tests, image versions are defined once in a `ContainerImages` class.
- Upgrading an image version is a deliberate change applied to both places at once.

## Consequences

- Environments and tests are reproducible over time.
- Upgrades are explicit and can be tested before being adopted.
- Security patches are received without changing any file: minor and patch updates within the major version (or within the minor version, when the image has no major tag).
- Versions must be reviewed and upgraded manually.
- Images pinned to an exact version by the exception must also be upgraded manually to receive patches.

## Examples

### Good: Same pinned version in Compose and Testcontainers

```yaml
  order-service-db:
    image: 'postgres:18'
```

```java
static final DockerImageName POSTGRES = DockerImageName.parse("postgres:18");
```

### Good: The widest tag that an image publishes within its major version

```yaml
  keycloak:
    image: 'quay.io/keycloak/keycloak:26.8'   # no 26 tag exists
```

### Good: The newest exact version of an image that publishes no floating tag

```yaml
  kafka-1:
    image: 'apache/kafka:4.4.0'   # neither 4 nor 4.4 exists

  otel-collector:
    image: 'otel/opentelemetry-collector-contrib:0.167.0'   # neither 0 nor 0.167 exists
```

### Bad: A tag that crosses major versions

```yaml
  order-service-db:
    image: 'postgres:latest'
```

### Bad: An exact patch version

```yaml
  order-service-db:
    image: 'postgres:18.1'   # never receives security fixes, although postgres:18 exists
```

## Real world examples

- [compose.yaml](../../../../compose.yaml)
- [order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/containers/ContainerImages.java](../../../../order-service/src/testFixtures/java/com/vromero/portfolio/order_service/utils/containers/ContainerImages.java)

## Related ADRs

- [ADR-0009: Root Compose development environment](0009-root-compose-development-environment.md)
- [ADR-0013: Shared containers for integration tests](../../testing/0013-shared-containers-for-integration-tests.md)
