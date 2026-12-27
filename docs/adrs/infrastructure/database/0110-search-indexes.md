# ADR-0110: Search indexes

## Status

Accepted

## Context

Searches filter and sort by the fields of their white list ([ADR-0062](../../architecture/application/0062-search-field-white-lists.md)). Without an index, PostgreSQL reads the whole table for each search. But an index has a cost too: it takes space, and every insert, and every update that changes an indexed column, has to write in all the indexes of the table. Not every index serves every search: a B-tree finds a value or a range, but not a text in the middle of another.

## Decision

- A column is indexed when it is expected to be searched often, not because it is in the white list.
- A column filtered by value or range, or sorted by, has a B-tree index that ends with the id, the last sort criterion of every search ([ADR-0063](0063-stable-search-order.md)): `(price_amount, id)`.
- A text searched with `CONTAINS` has a trigram index: GIN with `gin_trgm_ops`, of the `pg_trgm` extension, which its migration creates with `CREATE EXTENSION IF NOT EXISTS`.
- The index is on the same expression that the search compares. A field that ignores case is compared with `lower()` ([ADR-0077](0077-hql-criteria-translators.md)), so its trigram index is on `lower(name)`. Sorts do not apply `lower()`, so the B-tree that serves them is on the column.
- Long texts (`LONG`, [ADR-0025](../../architecture/0025-text-sizes.md)) never have a B-tree: an entry holds about 2700 bytes at most, and storing a larger value fails.
- Indexes are named `<table>_<columns>_idx`, without the final id, and trigram indexes `<table>_<expression>_trgm_idx`.

## Consequences

- The frequent searches read only the rows they need, also when they look for a text inside another.
- Trigram indexes do not help with texts of one or two characters, which have no complete trigram.
- The trigram index of a long text is the most expensive to write and can be almost as large as its table. It is also written when another indexed column of the row changes.
- A text that is both searched with `CONTAINS` and sorted by needs two indexes.
- A search by a field that is not indexed works, but reads the whole table.

## Examples

### Good: Each index serves a kind of search

```sql
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- lower(name) like '%text%'
CREATE INDEX products_lower_name_trgm_idx ON products USING gin (lower(name) gin_trgm_ops);

-- order by name, id
CREATE INDEX products_name_idx ON products (name, id);
```

### Bad: A B-tree for a search inside a text

```sql
CREATE INDEX products_lower_name_idx ON products (lower(name));   -- not used by like '%text%'
```

### Bad: A B-tree on a long text

```sql
CREATE INDEX products_description_idx ON products (description, id);   -- a long description cannot be stored
```

## Real world examples

- [catalog-service/src/main/resources/db/migration/V20261227_0953__create_products.sql](../../../../catalog-service/src/main/resources/db/migration/V20261227_0953__create_products.sql): trigram indexes for the name and the description, and B-trees to filter and sort.
- [order-service/src/main/resources/db/migration/V20261206_1340__create_orders.sql](../../../../order-service/src/main/resources/db/migration/V20261206_1340__create_orders.sql): the orders of a customer by creation date, with the id at the end.

## Related ADRs

- [ADR-0025: Text sizes](../../architecture/0025-text-sizes.md)
- [ADR-0033: Schema migrations with Flyway](0033-schema-migrations-with-flyway.md)
- [ADR-0062: Search field white lists](../../architecture/application/0062-search-field-white-lists.md)
- [ADR-0063: Stable search order](0063-stable-search-order.md)
- [ADR-0077: HQL criteria translators](0077-hql-criteria-translators.md)
