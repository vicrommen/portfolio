# ADR-0038: Native queries

## Status

Accepted

## Context

HQL works on the mapped entities and Hibernate validates it, but it only covers what most databases have in common. Each microservice owns its database and its technology ([ADR-0007](../../architecture/0007-database-per-microservice.md)), and PostgreSQL offers features that HQL cannot express, or expresses in a way that cannot use an index (for example, `jsonb` operators or full-text search). Forbidding native SQL would waste them; allowing it without rules risks SQL injection, raw rows leaking out of the adapters and queries that break unnoticed.

## Decision

- Queries are written in HQL by default: Spring Data derived methods, `@Query`, or HQL built by the adapter.
- Native SQL is allowed when it uses a feature of the database that HQL cannot express, or cannot express in a way that uses an index: for example, `jsonb` operators (`@>`), full-text search, recursive CTEs, window functions or `ON CONFLICT`. A comment next to the query explains why it is native.
- Values are always bound as parameters, never concatenated. Dynamic parts of the query (columns, sort order) only come from a search accepted by the white list of its use case ([ADR-0062](../../architecture/application/0062-search-field-white-lists.md)), translated as [ADR-0077](0077-hql-criteria-translators.md) defines for HQL.
- Native queries only live in the adapters. Their result is mapped to the entity, and then to the aggregate with its mapper ([ADR-0037](0037-persistence-mappers.md)), or to a projection of the adapter. Raw rows never leave the adapter.
- Every native query is covered by an integration test against the real database ([ADR-0061](../../testing/0061-adapter-tests-against-real-infrastructure.md)), since nothing validates it at startup.

## Consequences

- The adapters can use the full power of PostgreSQL.
- Errors in a native query only appear when it runs, which is why the integration tests are mandatory.
- An adapter with native queries is bound to its database. This is accepted, since each microservice owns its database and the technology is part of the adapter name.
- A schema change can break a native query without Hibernate noticing it at startup.

## Examples

### Good: Native query that uses a PostgreSQL operator, with bound parameters

```java
// Native: the jsonb containment operator (@>) uses the GIN index on lines, which HQL JSON functions do not.
@Query(value = """
        select * from orders
        where lines @> cast(:line as jsonb)
        """, nativeQuery = true)
List<OrderEntity> findContainingLine(@Param("line") String line);
```

### Bad: Value concatenated into the query

```java
entityManager.createNativeQuery("select * from orders where status = '" + status + "'", OrderEntity.class);
```

### Bad: Native query for something HQL does as well

```java
@Query(value = "select * from orders where customer_id = :customerId", nativeQuery = true)
List<OrderEntity> findByCustomerId(@Param("customerId") UUID customerId);
```

### Bad: Sort order taken from the request

```java
String sql = "select * from orders order by " + request.sortField(); // not from a white list
```

## Real world examples

None yet.

## Related ADRs

- [ADR-0007: Database per microservice](../../architecture/0007-database-per-microservice.md)
- [ADR-0035: Repositories](../../architecture/0035-repositories.md)
- [ADR-0037: Persistence mappers](0037-persistence-mappers.md)
- [ADR-0039: Search criteria](../../architecture/0039-search-criteria.md)
- [ADR-0062: Search field white lists](../../architecture/application/0062-search-field-white-lists.md)
- [ADR-0077: HQL criteria translators](0077-hql-criteria-translators.md)
