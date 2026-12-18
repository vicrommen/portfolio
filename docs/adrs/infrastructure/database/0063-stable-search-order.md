# ADR-0063: Stable search order

## Status

Accepted

## Context

A database returns rows with equal sort values in any order, and that order can change between two queries. A client that reads a search page by page can then get an item twice, or never.

## Decision

- The adapter always adds the id, ascending, as the last sort criterion of a search, after the sorts requested ([ADR-0039](../../architecture/0039-search-criteria.md)).

## Consequences

- Items with equal sort values keep the same order, and pages do not repeat or skip items.
- Clients cannot change or remove this last criterion.

## Examples

### Good: The id breaks the ties

```sql
order by o.createdAt desc, o.id asc
```

### Bad: Only the sorts requested

```sql
order by o.createdAt desc
```

## Real world examples

- [shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslator.java](../../../../shared-kernel/src/main/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslator.java): adds the id as the last sort.
- [shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslatorTest.java](../../../../shared-kernel/src/test/java/com/vromero/portfolio/shared_kernel/infrastructure/persistence/hql/HqlCriteriaTranslatorTest.java): checks it.

## Related ADRs

- [ADR-0039: Search criteria](../../architecture/0039-search-criteria.md)
- [ADR-0062: Search field white lists](../../architecture/application/0062-search-field-white-lists.md)
- [ADR-0077: HQL criteria translators](0077-hql-criteria-translators.md)
