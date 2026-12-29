# ADR-0061: Adapter tests against real infrastructure

## Status

Accepted

## Context

Adapters translate between the domain and a technology: SQL, mappings, constraints, queries. In-memory databases (such as H2) speak another dialect and enforce other constraints, and mocks only check that the adapter calls what the test expects, so neither proves that the adapter works against the real technology.

## Decision

- Adapters of the infrastructure of the service (for example, its database) are tested with integration tests against the real one, started with Testcontainers ([ADR-0013](0013-shared-containers-for-integration-tests.md)).
- In-memory substitutes (such as H2) and mocked databases are not used.
- Adapters that call another microservice are not covered by this decision: it is not infrastructure of the service, and they are tested as [ADR-0123](0123-tests-of-the-requests-to-other-microservices.md) defines.

## Consequences

- The real SQL, mapping and constraints are tested.
- Adapter tests need Docker and are slower than unit tests.

## Examples

### Good: The repository against the real database

```java
class PostgreSqlOrderRepositoryIntegrationTest extends AbstractIntegrationTest {
    @Autowired OrderRepository orderRepository;
}
```

### Bad: An in-memory database

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:orders
```

## Real world examples

- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepositoryIntegrationTest.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderRepositoryIntegrationTest.java): the write adapter against PostgreSQL.
- [order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepositoryIntegrationTest.java](../../../order-service/src/integrationTest/java/com/vromero/portfolio/order_service/order/infrastructure/persistence/postgresql/PostgreSqlOrderQueryRepositoryIntegrationTest.java): the read adapter and its searches against PostgreSQL.

## Related ADRs

- [ADR-0013: Shared containers for integration tests](0013-shared-containers-for-integration-tests.md)
- [ADR-0022: Separate test suites](0022-separate-test-suites.md)
- [ADR-0035: Repositories](../architecture/0035-repositories.md)
- [ADR-0038: Native queries](../infrastructure/database/0038-native-queries.md)
- [ADR-0123: Tests of the requests to other microservices](0123-tests-of-the-requests-to-other-microservices.md)
